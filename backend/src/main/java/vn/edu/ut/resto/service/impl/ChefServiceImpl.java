package vn.edu.ut.resto.service.impl;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.ut.resto.exception.InvalidOperationException;
import vn.edu.ut.resto.exception.ResourceNotFoundException;

import vn.edu.ut.resto.model.KitchenTicket;
import vn.edu.ut.resto.model.Order;
import vn.edu.ut.resto.model.OrderItem;

import vn.edu.ut.resto.model.enums.EKitchenTicketStatus;
import vn.edu.ut.resto.model.enums.EOrderItemStatus;
import vn.edu.ut.resto.model.enums.EOrderStatus;

import vn.edu.ut.resto.repository.KitchenTicketRepository;
import vn.edu.ut.resto.repository.OrderItemRepository;
import vn.edu.ut.resto.repository.OrderRepository;

import vn.edu.ut.resto.realtime.RealtimeEventType;
import vn.edu.ut.resto.realtime.RealtimePublisher;
import vn.edu.ut.resto.realtime.RealtimeTopics;

import vn.edu.ut.resto.realtime.payload.KitchenTicketRealtimePayload;
import vn.edu.ut.resto.realtime.payload.OrderItemRealtimePayload;
import vn.edu.ut.resto.realtime.payload.OrderRealtimePayload;

import vn.edu.ut.resto.service.ChefService;

import java.time.LocalDateTime;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.ArrayList;


@Service
public class ChefServiceImpl
        implements ChefService {


    /*
     * Với bếp:
     *
     * READY hoặc SERVED
     * đều nghĩa là món đó
     * đã hoàn tất chế biến.
     */
    private static final Set<EOrderItemStatus>
            KITCHEN_FINISHED_STATUSES =
            EnumSet.of(
                    EOrderItemStatus.READY,
                    EOrderItemStatus.SERVED
            );


    @Autowired
    private KitchenTicketRepository
            kitchenTicketRepository;


    @Autowired
    private OrderItemRepository
            orderItemRepository;


    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private RealtimePublisher realtimePublisher;


    // ==================================================
    // WAITING
    // ==================================================

    @Override
    @Transactional(readOnly = true)
    public List<KitchenTicket>
    getWaitingTickets() {

        return kitchenTicketRepository
                .findByStatusAndOrder_StatusNotOrderByFiredAtAscIdAsc(
                        EKitchenTicketStatus.WAITING,
                        EOrderStatus.CANCELLED
                );
    }


    // ==================================================
    // PROCESSING
    // ==================================================

    @Override
    @Transactional(readOnly = true)
    public List<KitchenTicket>
    getProcessingTickets() {

        return kitchenTicketRepository
                .findByStatusAndOrder_StatusNotOrderByStartedAtAscIdAsc(
                        EKitchenTicketStatus.PROCESSING,
                        EOrderStatus.CANCELLED
                );
    }


    // ==================================================
    // READY
    // ==================================================

    @Override
    @Transactional(readOnly = true)
    public List<KitchenTicket>
    getReadyTickets() {

        return kitchenTicketRepository
                .findByStatusAndOrder_StatusNotOrderByReadyAtAscIdAsc(
                        EKitchenTicketStatus.READY,
                        EOrderStatus.CANCELLED
                );
    }


    // ==================================================
    // START TICKET
    //
    // WAITING -> PROCESSING
    // ==================================================

    @Override
    @Transactional
    public KitchenTicket startTicket(
            Long ticketId
    ) {

        KitchenTicket ticket =
                kitchenTicketRepository
                        .findWithDetailsById(
                                ticketId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Không tìm thấy phiếu bếp có ID: "
                                                + ticketId
                                )
                        );


        if (
                ticket.getStatus()
                        == EKitchenTicketStatus.PROCESSING
        ) {

            return ticket;
        }


        if (
                ticket.getStatus()
                        != EKitchenTicketStatus.WAITING
        ) {

            throw new InvalidOperationException(
                    "Chỉ phiếu WAITING mới có thể bắt đầu chế biến."
            );
        }


        Order order =
                ticket.getOrder();


        if (order == null) {

            throw new InvalidOperationException(
                    "Phiếu bếp không thuộc đơn hàng nào."
            );
        }


        // ==================================================
        // PAYMENT GUARD
        // ==================================================

        if (
                order.getStatus()
                        == EOrderStatus.AWAITING_PAYMENT
        ) {

            throw new InvalidOperationException(
                    "Đơn hàng chưa thanh toán, bếp không được phép chế biến."
            );
        }


        if (
                order.getStatus()
                        == EOrderStatus.COMPLETED
                        ||
                        order.getStatus()
                                == EOrderStatus.CANCELLED
        ) {

            throw new InvalidOperationException(
                    "Đơn hàng đã kết thúc."
            );
        }


        // ==================================================
        // TICKET
        // ==================================================

        ticket.setStatus(
                EKitchenTicketStatus.PROCESSING
        );


        ticket.setStartedAt(
                LocalDateTime.now()
        );


        boolean orderStatusChanged = false;


        // ==================================================
        // ORDER
        //
        // First ticket:
        // PENDING -> PROCESSING
        // ==================================================

        if (
                order.getStatus()
                        == EOrderStatus.PENDING
        ) {

            order.setStatus(
                    EOrderStatus.PROCESSING
            );


            orderRepository.save(
                    order
            );


            orderStatusChanged = true;
        }


        // ==================================================
        // SAVE TICKET
        // ==================================================

        KitchenTicket savedTicket =
                kitchenTicketRepository.save(
                        ticket
                );


        // ==================================================
        // REALTIME - TICKET
        //
        // WAITING -> PROCESSING
        // ==================================================

        publishKitchenTicketUpdated(
                savedTicket
        );


        // ==================================================
        // REALTIME - ORDER
        //
        // Chỉ publish nếu status thực sự đổi.
        // Add-on ticket sẽ không phát duplicate.
        // ==================================================

        if (orderStatusChanged) {

            publishOrderStatusChanged(
                    order
            );
        }


        return savedTicket;
    }


    // ==================================================
    // ITEM STATUS
    // ==================================================

    @Override
    @Transactional
    public KitchenTicket updateItemStatus(
            Long orderItemId,
            EOrderItemStatus targetStatus
    ) {

        OrderItem item =
                orderItemRepository
                        .findWithDetailsById(
                                orderItemId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Không tìm thấy món trong đơn có ID: "
                                                + orderItemId
                                )
                        );


        KitchenTicket ticket =
                item.getKitchenTicket();


        if (ticket == null) {

            throw new InvalidOperationException(
                    "Món này chưa được gửi xuống bếp."
            );
        }


        if (
                ticket.getStatus()
                        != EKitchenTicketStatus.PROCESSING
        ) {

            throw new InvalidOperationException(
                    "Phiếu bếp phải PROCESSING trước khi cập nhật món."
            );
        }


        if (
                targetStatus
                        != EOrderItemStatus.COOKING
                        &&
                        targetStatus
                                != EOrderItemStatus.READY
        ) {

            throw new InvalidOperationException(
                    "Bếp chỉ được chuyển món sang COOKING hoặc READY."
            );
        }


        EOrderItemStatus currentStatus =
                item.getStatus();


        // ==================================================
        // PENDING -> COOKING
        // ==================================================

        if (
                currentStatus
                        == EOrderItemStatus.PENDING
        ) {

            if (
                    targetStatus
                            != EOrderItemStatus.COOKING
            ) {

                throw new InvalidOperationException(
                        "Món PENDING chỉ có thể chuyển sang COOKING."
                );
            }


            item.setStatus(
                    EOrderItemStatus.COOKING
            );
        }


        // ==================================================
        // COOKING -> READY
        // ==================================================

        else if (
                currentStatus
                        == EOrderItemStatus.COOKING
        ) {

            if (
                    targetStatus
                            != EOrderItemStatus.READY
            ) {

                throw new InvalidOperationException(
                        "Món COOKING chỉ có thể chuyển sang READY."
                );
            }


            item.setStatus(
                    EOrderItemStatus.READY
            );
        }


        // ==================================================
        // READY
        // ==================================================

        else if (
                currentStatus
                        == EOrderItemStatus.READY
        ) {

            throw new InvalidOperationException(
                    "Món đã READY và đang chờ phục vụ."
            );
        }


        // ==================================================
        // SERVED
        // ==================================================

        else {

            throw new InvalidOperationException(
                    "Món đã được phục vụ, bếp không thể cập nhật."
            );
        }


        orderItemRepository.save(
                item
        );

        // ==================================================
        // REALTIME - ITEM STATUS
        // ==================================================

        publishOrderItemStatusChanged(
                item
        );


        // ==================================================
        // TICKET ALL KITCHEN FINISHED?
        //
        // READY hoặc SERVED
        // ==================================================

        boolean hasUnfinishedItem =
                orderItemRepository
                        .existsByKitchenTicket_IdAndStatusNotIn(
                                ticket.getId(),
                                KITCHEN_FINISHED_STATUSES
                        );


        if (!hasUnfinishedItem) {

            ticket.setStatus(
                    EKitchenTicketStatus.READY
            );


            ticket.setReadyAt(
                    LocalDateTime.now()
            );


            KitchenTicket savedTicket =
                    kitchenTicketRepository.save(
                            ticket
                    );


            // ==============================================
            // REALTIME
            //
            // PROCESSING -> READY
            // ==============================================

            publishKitchenTicketUpdated(
                    savedTicket
            );
        }


        return kitchenTicketRepository
                .findWithDetailsById(
                        ticket.getId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Không tìm thấy phiếu bếp."
                        )
                );
    }


    @Override
    @Transactional
    public KitchenTicket completeTicket(
            Long ticketId
    ) {

        // ==================================================
        // FIND TICKET
        // ==================================================

        KitchenTicket ticket =
                kitchenTicketRepository
                        .findWithDetailsById(
                                ticketId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Không tìm thấy phiếu bếp có ID: "
                                                + ticketId
                                )
                        );

        if (
                ticket.getStatus()
                        == EKitchenTicketStatus.READY
        ) {
            return ticket;
        }


        if (
                ticket.getStatus()
                        != EKitchenTicketStatus.PROCESSING
        ) {

            if (
                    ticket.getStatus()
                            == EKitchenTicketStatus.WAITING
            ) {

                throw new InvalidOperationException(
                        "Phiếu bếp phải được bắt đầu chế biến trước khi hoàn tất."
                );
            }


            if (
                    ticket.getStatus()
                            == EKitchenTicketStatus.DONE
            ) {

                throw new InvalidOperationException(
                        "Phiếu bếp đã hoàn tất và được phục vụ."
                );
            }


            throw new InvalidOperationException(
                    "Phiếu bếp hiện không thể hoàn tất."
            );
        }

        List<OrderItem> items =
                ticket.getItems();


        if (
                items == null
                        ||
                        items.isEmpty()
        ) {

            throw new InvalidOperationException(
                    "Phiếu bếp không có món ăn."
            );
        }

        List<OrderItem> changedItems =
                new ArrayList<>();


        for (
                OrderItem item
                : items
        ) {

            /*
             * SERVED:
             * không đụng nữa.
             */
            if (
                    item.getStatus()
                            == EOrderItemStatus.SERVED
            ) {

                continue;
            }


            /*
             * READY sẵn rồi:
             * không publish duplicate event.
             */
            if (
                    item.getStatus()
                            == EOrderItemStatus.READY
            ) {

                continue;
            }


            item.setStatus(
                    EOrderItemStatus.READY
            );


            changedItems.add(
                    item
            );
        }


        orderItemRepository.saveAll(
                items
        );


        // ==================================================
        // REALTIME - ITEMS READY
        // ==================================================

        for (
                OrderItem changedItem
                : changedItems
        ) {

            publishOrderItemStatusChanged(
                    changedItem
            );
        }


        ticket.setStatus(
                EKitchenTicketStatus.READY
        );


        ticket.setReadyAt(
                LocalDateTime.now()
        );


        KitchenTicket savedTicket =
                kitchenTicketRepository.save(
                        ticket
                );


        // ==================================================
        // REALTIME - TICKET READY
        // ==================================================

        publishKitchenTicketUpdated(
                savedTicket
        );


        return kitchenTicketRepository
                .findWithDetailsById(
                        ticket.getId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Không tìm thấy phiếu bếp sau khi cập nhật."
                        )
                );
    }

    // ==================================================
    // REALTIME
    // ==================================================

    private OrderRealtimePayload toOrderRealtimePayload(
            Order order
    ) {

        Long tableId =
                order.getTable() != null
                        ? order.getTable().getId()
                        : null;

        return new OrderRealtimePayload(
                order.getId(),
                tableId,
                order.getOrderType(),
                order.getStatus()
        );
    }


// ==================================================
// ORDER STATUS CHANGED
// ==================================================

    private void publishOrderStatusChanged(
            Order order
    ) {

        realtimePublisher.publish(
                RealtimeEventType.ORDER_STATUS_CHANGED,

                toOrderRealtimePayload(order),

                RealtimeTopics.WAITER,
                RealtimeTopics.CASHIER,
                RealtimeTopics.ADMIN
        );
    }


// ==================================================
// KITCHEN TICKET UPDATED
// ==================================================

    private void publishKitchenTicketUpdated(
            KitchenTicket ticket
    ) {

        realtimePublisher.publish(
                RealtimeEventType.KITCHEN_TICKET_UPDATED,

                new KitchenTicketRealtimePayload(
                        ticket.getId(),
                        ticket.getOrder().getId(),
                        ticket.getBatchNumber(),
                        ticket.getStatus().name()
                ),

                RealtimeTopics.KITCHEN,
                RealtimeTopics.WAITER,
                RealtimeTopics.CASHIER,
                RealtimeTopics.ADMIN
        );
    }


    // ==================================================
    // ORDER ITEM STATUS CHANGED
    // ==================================================

    private void publishOrderItemStatusChanged(
            OrderItem item
    ) {


        Long ticketId =
                item.getKitchenTicket() != null

                        ? item.getKitchenTicket()
                        .getId()

                        : null;


        Order order =
                item.getOrder();


        String publicTopic =
                getPublicTableTopic(
                        order
                );


        OrderItemRealtimePayload payload =
                new OrderItemRealtimePayload(

                        item.getId(),

                        order.getId(),

                        ticketId,

                        item.getStatus()
                                .name()
                );


        if (publicTopic != null) {

            realtimePublisher.publish(

                    RealtimeEventType.ORDER_ITEM_STATUS_CHANGED,

                    payload,

                    RealtimeTopics.KITCHEN,
                    RealtimeTopics.WAITER,
                    RealtimeTopics.CASHIER,
                    RealtimeTopics.ADMIN,

                    publicTopic
            );


            return;
        }


        realtimePublisher.publish(

                RealtimeEventType.ORDER_ITEM_STATUS_CHANGED,

                payload,

                RealtimeTopics.KITCHEN,
                RealtimeTopics.WAITER,
                RealtimeTopics.CASHIER,
                RealtimeTopics.ADMIN
        );
    }

    private String getPublicTableTopic(
            Order order
    ) {
        if (
                order == null
                        ||
                        order.getTable() == null
                        ||
                        order.getTable()
                                .getQrToken() == null
                        ||
                        order.getTable()
                                .getQrToken()
                                .isBlank()
        ) {
            return null;
        }

        return RealtimeTopics.publicTable(
                        order.getTable()
                                .getQrToken()
                );
    }
}