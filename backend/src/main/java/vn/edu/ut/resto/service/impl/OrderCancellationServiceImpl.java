package vn.edu.ut.resto.service.impl;


import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import vn.edu.ut.resto.exception.InvalidOperationException;
import vn.edu.ut.resto.exception.ResourceNotFoundException;

import vn.edu.ut.resto.model.Order;
import vn.edu.ut.resto.model.RestaurantTable;

import vn.edu.ut.resto.model.enums.EOrderStatus;
import vn.edu.ut.resto.model.enums.EPaymentStatus;
import vn.edu.ut.resto.model.enums.ETableStatus;

import vn.edu.ut.resto.repository.OrderRepository;
import vn.edu.ut.resto.repository.PaymentRepository;
import vn.edu.ut.resto.repository.RestaurantTableRepository;

import vn.edu.ut.resto.realtime.RealtimeEventType;
import vn.edu.ut.resto.realtime.RealtimePublisher;
import vn.edu.ut.resto.realtime.RealtimeTopics;

import vn.edu.ut.resto.realtime.payload.OrderRealtimePayload;
import vn.edu.ut.resto.realtime.payload.TableRealtimePayload;

import vn.edu.ut.resto.service.OrderCancellationService;


@Service
public class OrderCancellationServiceImpl
        implements OrderCancellationService {


    @Autowired
    private OrderRepository
            orderRepository;


    @Autowired
    private PaymentRepository
            paymentRepository;


    @Autowired
    private RestaurantTableRepository
            tableRepository;


    @Autowired
    private PayOSPaymentService
            payOSPaymentService;


    @Autowired
    private RealtimePublisher
            realtimePublisher;


    // ==================================================
    // CANCEL ORDER
    //
    // ADMIN OVERRIDE
    //
    // Cho phép:
    // PENDING
    // PROCESSING
    // AWAITING_PAYMENT
    //
    // Không cho:
    // COMPLETED
    // SUCCESS PAYMENT
    // ==================================================

    @Override
    @Transactional
    public Order cancelOrder(
            Long orderId,
            String reason
    ) {


        // ==================================================
        // LOCK ORDER
        // ==================================================

        Order order =
                orderRepository
                        .findByIdForUpdate(
                                orderId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Không tìm thấy đơn hàng có ID: "
                                                + orderId
                                )
                        );


        // ==================================================
        // IDEMPOTENT
        // ==================================================

        if (
                order.getStatus()
                        == EOrderStatus.CANCELLED
        ) {

            return order;
        }


        // ==================================================
        // COMPLETED
        //
        // Đã hoàn tất -> muốn hủy phải là refund flow.
        // ==================================================

        if (
                order.getStatus()
                        == EOrderStatus.COMPLETED
        ) {

            throw new InvalidOperationException(
                    "Đơn hàng đã hoàn tất. "
                            + "Không thể hủy trực tiếp."
            );
        }


        // ==================================================
        // SUCCESS PAYMENT GUARD
        //
        // Tuyệt đối không đổi đơn đã nhận tiền
        // thành CANCELLED.
        // ==================================================

        boolean alreadyPaid =
                paymentRepository
                        .existsByOrder_IdAndPaymentStatus(
                                orderId,
                                EPaymentStatus.SUCCESS
                        );


        if (alreadyPaid) {

            throw new InvalidOperationException(
                    "Đơn hàng đã được thanh toán thành công. "
                            + "Không thể hủy trực tiếp; "
                            + "cần thực hiện hoàn tiền."
            );
        }


        // ==================================================
        // CANCEL ACTIVE VIETQR
        //
        // Phải xử lý PayOS TRƯỚC khi chuyển Order
        // sang CANCELLED.
        // ==================================================

        payOSPaymentService
                .cancelPendingForOrderCancellation(
                        orderId
                );

        order.setNote(
                buildCancellationNote(
                        order.getNote(),
                        reason
                )
        );


        // ==================================================
        // RECHECK PAYMENT
        //
        // Defensive guard.
        // ==================================================

        boolean paidAfterPayOsCheck =
                paymentRepository
                        .existsByOrder_IdAndPaymentStatus(
                                orderId,
                                EPaymentStatus.SUCCESS
                        );


        if (paidAfterPayOsCheck) {

            throw new InvalidOperationException(
                    "Đơn hàng vừa được ghi nhận thanh toán. "
                            + "Không thể hủy."
            );
        }


        // ==================================================
        // ORDER -> CANCELLED
        // ==================================================

        order.setStatus(
                EOrderStatus.CANCELLED
        );


        orderRepository.save(
                order
        );


        // ==================================================
        // RELEASE TABLE
        //
        // Chỉ DINE_IN mới có table.
        //
        // Không overwrite MAINTENANCE / INACTIVE.
        // ==================================================

        RestaurantTable table =
                order.getTable();


        boolean tableReleased =
                false;


        if (
                table != null
                        &&
                        table.getStatus()
                                == ETableStatus.OCCUPIED
        ) {

            table.setStatus(
                    ETableStatus.AVAILABLE
            );


            tableRepository.save(
                    table
            );


            tableReleased =
                    true;
        }


        // ==================================================
        // FLUSH BEFORE REALTIME
        // ==================================================

        orderRepository.flush();


        // ==================================================
        // REALTIME - ORDER CANCELLED
        //
        // Dùng event type hiện có:
        // ORDER_STATUS_CHANGED
        //
        // KITCHEN cũng phải nhận để bỏ ticket
        // đã bị hủy khỏi KDS.
        // ==================================================

        realtimePublisher.publish(

                RealtimeEventType.ORDER_STATUS_CHANGED,

                new OrderRealtimePayload(

                        order.getId(),

                        table != null
                                ? table.getId()
                                : null,

                        order.getOrderType(),

                        order.getStatus()
                ),

                RealtimeTopics.KITCHEN,
                RealtimeTopics.WAITER,
                RealtimeTopics.CASHIER,
                RealtimeTopics.ADMIN
        );


        // ==================================================
        // REALTIME - TABLE AVAILABLE
        // ==================================================

        if (tableReleased) {

            realtimePublisher.publish(

                    RealtimeEventType.TABLE_STATUS_CHANGED,

                    new TableRealtimePayload(

                            table.getId(),

                            table.getStatus()
                                    .name()
                    ),

                    RealtimeTopics.TABLES,
                    RealtimeTopics.ADMIN
            );
        }


        // ==================================================
        // RETURN FRESH DETAILS
        // ==================================================

        return orderRepository
                .findByIdWithDetails(
                        orderId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Không tìm thấy đơn hàng sau khi hủy."
                        )
                );
    }

    // ==================================================
// CANCEL REASON IN NOTE
// ==================================================

    private static final String CANCEL_REASON_MARKER =
            "[CANCEL_REASON] ";

    private static final int ORDER_NOTE_MAX_LENGTH =
            500;


    private String buildCancellationNote(
            String currentNote,
            String reason
    ) {

        // ==============================================
        // VALIDATE REASON
        // ==============================================

        if (
                reason == null
                        ||
                        reason.isBlank()
        ) {

            throw new InvalidOperationException(
                    "Lý do hủy đơn không được để trống."
            );
        }


        String normalizedReason =
                reason.trim();


        String current =
                currentNote == null
                        ? ""
                        : currentNote.trim();


        String cancellationPart =
                CANCEL_REASON_MARKER
                        + normalizedReason;


        String finalNote;


        if (current.isBlank()) {

            finalNote =
                    cancellationPart;

        } else {

            finalNote =
                    current
                            + "\n"
                            + cancellationPart;
        }


        // ==============================================
        // DB COLUMN note = VARCHAR(500)
        // ==============================================

        if (
                finalNote.length()
                        > ORDER_NOTE_MAX_LENGTH
        ) {

            throw new InvalidOperationException(
                    "Không thể lưu lý do hủy vì ghi chú đơn hàng vượt quá 500 ký tự."
            );
        }


        return finalNote;
    }

    @Override
    @Transactional
    public Order cancelAwaitingPaymentOrder(
            Long orderId,
            String reason
    ) {

        Order order =
                orderRepository
                        .findByIdForUpdate(
                                orderId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Không tìm thấy đơn hàng có ID: "
                                                + orderId
                                )
                        );


        // ==================================================
        // IDEMPOTENT
        // ==================================================

        if (
                order.getStatus()
                        == EOrderStatus.CANCELLED
        ) {

            return order;
        }


        // ==================================================
        // CASHIER CHỈ ĐƯỢC HỦY
        // AWAITING_PAYMENT
        // ==================================================

        if (
                order.getStatus()
                        != EOrderStatus.AWAITING_PAYMENT
        ) {

            throw new InvalidOperationException(
                    "Thu ngân chỉ được hủy đơn đang ở trạng thái chờ thanh toán."
            );
        }

        return cancelOrder(
                orderId,
                reason
        );
    }
}