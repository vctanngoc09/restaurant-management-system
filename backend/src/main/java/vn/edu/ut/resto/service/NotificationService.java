package vn.edu.ut.resto.service;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.ut.resto.model.*;
import vn.edu.ut.resto.model.enums.*;
import vn.edu.ut.resto.realtime.RealtimeEventType;
import vn.edu.ut.resto.realtime.RealtimeMessage;
import vn.edu.ut.resto.realtime.payload.*;
import vn.edu.ut.resto.repository.StaffNotificationRepository;
import vn.edu.ut.resto.security.services.UserDetailsImpl;

import java.text.NumberFormat;
import java.util.*;

import static vn.edu.ut.resto.model.enums.ERole.*;
import static vn.edu.ut.resto.realtime.RealtimeEventType.*;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final StaffNotificationRepository notifications;
    private final EntityManager entities;

    // Recheck access when reading history, including after a change of role.
    private static final Map<RealtimeEventType, Set<ERole>> AUDIENCE = Map.of(
            ORDER_CREATED, Set.of(ROLE_ADMIN),
            KITCHEN_TICKET_CREATED, Set.of(ROLE_CHEF),
            SERVICE_REQUEST_CREATED, Set.of(ROLE_ADMIN, ROLE_WAITER),
            ORDER_ITEM_STATUS_CHANGED, Set.of(ROLE_WAITER),
            PAYMENT_REQUESTED, Set.of(ROLE_ADMIN, ROLE_CASHIER),
            PAYMENT_COMPLETED, Set.of(ROLE_ADMIN, ROLE_CASHIER),
            ORDER_STATUS_CHANGED, EnumSet.allOf(ERole.class),
            PRODUCT_AVAILABILITY_CHANGED, Set.of(ROLE_ADMIN, ROLE_CASHIER, ROLE_WAITER)
    );

    public static Set<RealtimeEventType> visibleTypes(UserDetailsImpl user) {
        var types = EnumSet.noneOf(RealtimeEventType.class);
        for (var authority : user.getAuthorities()) {
            AUDIENCE.forEach((type, roles) -> {
                if (roles.stream().anyMatch(role -> role.name().equals(authority.getAuthority()))) {
                    types.add(type);
                }
            });
        }
        return types;
    }

    private record Notice(String title, String detail, Long orderId, Long tableId, Long requestId) {}

    @EventListener
    @Transactional
    public void recordEvent(RealtimeMessage<?> event) {
        if (event.type() == SERVICE_REQUEST_RESOLVED && event.data() instanceof ServiceRequestRealtimePayload p) {
            notifications.resolve(p.requestId(), event.occurredAt());
            return;
        }
        Notice notice = describe(event);
        if (notice == null) return;
        for (Long recipient : notifications.recipients(AUDIENCE.get(event.type()))) {
            notifications.save(new StaffNotification(recipient, event, notice.title(), notice.detail(),
                    notice.orderId(), notice.tableId(), notice.requestId()));
        }
    }

    private Notice describe(RealtimeMessage<?> event) {
        Object data = event.data();
        return switch (event.type()) {
            case SERVICE_REQUEST_CREATED -> {
                var p = (ServiceRequestRealtimePayload) data;
                String area = p.areaName() == null || p.areaName().isBlank() ? "" : " · " + p.areaName();
                yield new Notice("Khách gọi nhân viên", "Bàn " + p.tableNumber() + area,
                        null, p.tableId(), p.requestId());
            }
            case PRODUCT_AVAILABILITY_CHANGED -> {
                var p = (ProductRealtimePayload) data;
                if (!EProductStatus.OUT_OF_STOCK.name().equals(p.status())) yield null;
                var product = entities.find(Product.class, p.productId());
                yield new Notice("Món đã hết", product == null ? "Món #" + p.productId() : product.getName(),
                        null, null, null);
            }
            case ORDER_CREATED, PAYMENT_REQUESTED, ORDER_STATUS_CHANGED -> {
                var p = (OrderRealtimePayload) data;
                if (event.type() == ORDER_STATUS_CHANGED && p.status() != EOrderStatus.CANCELLED) yield null;
                var order = entities.find(Order.class, p.orderId());
                String title = switch (event.type()) {
                    case ORDER_CREATED -> "Đơn hàng mới";
                    case PAYMENT_REQUESTED -> "Yêu cầu thanh toán";
                    default -> "Đơn hàng đã hủy";
                };
                String extra = "";
                if (event.type() == ORDER_CREATED && order != null && order.getOrderItems() != null) {
                    int count = order.getOrderItems().stream().mapToInt(OrderItem::getQuantity).sum();
                    if (count > 0) extra = " · " + count + " món";
                }
                yield orderNotice(title, order, p.orderId(), extra);
            }
            case KITCHEN_TICKET_CREATED -> {
                var p = (KitchenTicketRealtimePayload) data;
                String title = p.batchNumber() != null && p.batchNumber() > 1 ? "Khách gọi thêm món" : "Phiếu bếp mới";
                yield orderNotice(title, entities.find(Order.class, p.orderId()), p.orderId(), " · Phiếu #" + p.ticketId());
            }
            case ORDER_ITEM_STATUS_CHANGED -> {
                var p = (OrderItemRealtimePayload) data;
                if (!EOrderItemStatus.READY.name().equals(p.status())) yield null;
                var item = entities.find(OrderItem.class, p.orderItemId());
                if (item == null || item.getOrder().getOrderType() != EOrderType.DINE_IN) yield null;
                yield orderNotice("Món đã sẵn sàng", item.getOrder(), p.orderId(),
                        " · " + item.getQuantity() + " × " + item.getProduct().getName());
            }
            case PAYMENT_COMPLETED -> {
                var p = (PaymentRealtimePayload) data;
                if (!EPaymentStatus.SUCCESS.name().equals(p.paymentStatus())) yield null;
                var payment = entities.find(Payment.class, p.paymentId());
                String extra = "";
                if (payment != null && payment.getAmount() != null) {
                    String amount = NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(payment.getAmount());
                    extra = " · " + amount + " đ · " +
                            (payment.getPaymentMethod() == EPaymentMethod.CASH ? "Tiền mặt" : "Chuyển khoản");
                }
                yield orderNotice("Thanh toán thành công", entities.find(Order.class, p.orderId()), p.orderId(), extra);
            }
            default -> null;
        };
    }

    private Notice orderNotice(String title, Order order, Long id, String extra) {
        String detail = "Đơn #" + id;
        Long tableId = null;
        if (order != null && order.getTable() != null) {
            tableId = order.getTable().getId();
            detail = "Bàn " + order.getTable().getTableNumber() + " · " + detail;
        } else if (order != null && order.getOrderType() != EOrderType.DINE_IN) {
            detail += order.getOrderType() == EOrderType.DELIVERY ? " · Giao hàng" : " · Mang về";
        }
        return new Notice(title, detail + extra, id, tableId, null);
    }
}
