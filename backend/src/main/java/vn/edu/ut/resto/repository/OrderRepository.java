package vn.edu.ut.resto.repository;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import org.springframework.data.repository.query.Param;

import vn.edu.ut.resto.model.Order;
import vn.edu.ut.resto.model.Payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import vn.edu.ut.resto.model.enums.EOrderStatus;
import vn.edu.ut.resto.model.enums.EOrderType;

import java.util.Collection;
import java.util.List;
import java.util.Optional;


public interface OrderRepository
        extends JpaRepository<Order, Long> {


    // ==================================================
    // ACTIVE ORDER OF TABLE
    // ==================================================

    boolean existsByTable_IdAndStatusIn(
            Long tableId,
            Collection<EOrderStatus> statuses
    );

    long countByStatusIn(Collection<EOrderStatus> statuses);


    // ==================================================
    // FIND ACTIVE BY TABLE
    // ==================================================

    @EntityGraph(
            attributePaths = {
                    "table",
                    "user",
                    "orderItems",
                    "orderItems.product",
                    "orderItems.kitchenTicket",
                    "shippingDetail"
            }
    )
    Optional<Order>
    findFirstByTable_IdAndStatusInOrderByCreatedAtDesc(
            Long tableId,

            Collection<EOrderStatus> statuses
    );


    // ==================================================
    // ACTIVE ORDER SUMMARY OF MANY TABLES
    //
    // Đơn mới nhất đứng trước, giống
    // findFirstByTable_IdAndStatusInOrderByCreatedAtDesc.
    // ==================================================

    interface TableOrderSummary {
        Long getTableId();
        Long getItemCount();
        Double getTotalPrice();
    }

    @Query("""
            SELECT o.table.id AS tableId,
                   COALESCE(SUM(item.quantity), 0) AS itemCount,
                   o.totalPrice AS totalPrice
            FROM Order o
            LEFT JOIN o.orderItems item
            WHERE o.table.id IN :tableIds
              AND o.status IN :statuses
            GROUP BY o.id, o.table.id, o.totalPrice, o.createdAt
            ORDER BY o.createdAt DESC
            """)
    List<TableOrderSummary> findOrderSummariesByTableIds(
            @Param("tableIds")
            Collection<Long> tableIds,

            @Param("statuses")
            Collection<EOrderStatus> statuses
    );


    // ==================================================
    // ORDER DETAILS
    // ==================================================

    @EntityGraph(
            attributePaths = {
                    "table",
                    "user",
                    "orderItems",
                    "orderItems.product",
                    "orderItems.kitchenTicket",
                    "shippingDetail"
            }
    )
    @Query("""
            SELECT o
            FROM Order o
            WHERE o.id = :orderId
            """)
    Optional<Order>
    findByIdWithDetails(
            @Param("orderId")
            Long orderId
    );


    // ==================================================
    // ORDER DETAILS + DATABASE LOCK
    //
    // Dùng khi gọi thêm món để tránh
    // 2 request đồng thời tạo cùng batchNumber.
    // ==================================================

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(
            attributePaths = {
                    "table",
                    "user",
                    "orderItems",
                    "orderItems.product",
                    "orderItems.kitchenTicket",
                    "shippingDetail"
            }
    )
    @Query("""
            SELECT o
            FROM Order o
            WHERE o.id = :orderId
            """)
    Optional<Order>
    findByIdForUpdate(
            @Param("orderId")
            Long orderId
    );


    // ==================================================
    // ACTIVE BY ORDER TYPE
    // ==================================================

    @EntityGraph(
            attributePaths = {
                    "table",
                    "user",
                    "orderItems",
                    "orderItems.product",
                    "orderItems.kitchenTicket",
                    "shippingDetail"
            }
    )
    List<Order>
    findByOrderTypeAndStatusInOrderByCreatedAtDesc(
            EOrderType orderType,

            Collection<EOrderStatus> statuses
    );

    // ==================================================
// ADMIN - ALL ORDERS + FILTER + PAGINATION
// ==================================================

    interface AdminOrderRow {
        Order getOrderEntity();
        Payment getPayment();
    }

    String ADMIN_ORDER_QUERY = """
        FROM Order o
        LEFT JOIN o.table t
        LEFT JOIN o.user u
        LEFT JOIN o.shippingDetail s
        LEFT JOIN o.payments p ON p.paymentStatus = vn.edu.ut.resto.model.enums.EPaymentStatus.SUCCESS
        WHERE (p.id IS NULL OR p.id = (
            SELECT MAX(p2.id) FROM Payment p2
            WHERE p2.order = o AND p2.paymentStatus = vn.edu.ut.resto.model.enums.EPaymentStatus.SUCCESS
        ))
        AND (:status IS NULL OR o.status = :status)
        AND (:orderType IS NULL OR o.orderType = :orderType)
        AND ((:categoryId IS NULL AND :productId IS NULL) OR EXISTS (
            SELECT 1 FROM OrderItem item
            WHERE item.order = o
              AND (:categoryId IS NULL OR item.product.category.id = :categoryId)
              AND (:productId IS NULL OR item.product.id = :productId)
        ))
        AND (:staffId IS NULL OR u.id = :staffId)
        AND (:cashierId IS NULL OR p.cashier.id = :cashierId)
        AND (cast(:start as LocalDateTime) IS NULL OR o.createdAt >= :start)
        AND (cast(:endExclusive as LocalDateTime) IS NULL OR o.createdAt < :endExclusive)
        AND (
            (:fromMinute <= :toMinute AND hour(o.createdAt)*60 + minute(o.createdAt) BETWEEN :fromMinute AND :toMinute)
            OR (:fromMinute > :toMinute AND (
                hour(o.createdAt)*60 + minute(o.createdAt) >= :fromMinute
                OR hour(o.createdAt)*60 + minute(o.createdAt) <= :toMinute
            ))
        )
        AND (:minAmount IS NULL OR coalesce(p.amount, cast(o.totalPrice as BigDecimal)) >= :minAmount)
        AND (:maxAmount IS NULL OR coalesce(p.amount, cast(o.totalPrice as BigDecimal)) <= :maxAmount)
        AND (
            :keyword = '' OR o.id = :orderId
            OR lower(t.tableNumber) LIKE lower(concat('%', :keyword, '%'))
            OR lower(u.fullName) LIKE lower(concat('%', :keyword, '%'))
            OR lower(s.customerName) LIKE lower(concat('%', :keyword, '%'))
            OR s.customerPhone LIKE concat('%', :keyword, '%')
            OR lower(p.cashierName) LIKE lower(concat('%', :keyword, '%'))
        )
        """;

    @Query(value = "SELECT o AS orderEntity, p AS payment, t AS diningTable, u AS staff, s AS delivery "
            + ADMIN_ORDER_QUERY + " ORDER BY o.createdAt DESC, o.id DESC",
            countQuery = "SELECT count(o) " + ADMIN_ORDER_QUERY)
    Page<AdminOrderRow> findAdminOrders(
            @Param("keyword") String keyword,
            @Param("orderId") Long orderId,
            @Param("status") EOrderStatus status,
            @Param("orderType") EOrderType orderType,
            @Param("categoryId") Long categoryId,
            @Param("productId") Long productId,
            @Param("staffId") Long staffId,
            @Param("cashierId") Long cashierId,
            @Param("start") LocalDateTime start,
            @Param("endExclusive") LocalDateTime endExclusive,
            @Param("fromMinute") int fromMinute,
            @Param("toMinute") int toMinute,
            @Param("minAmount") BigDecimal minAmount,
            @Param("maxAmount") BigDecimal maxAmount,
            Pageable pageable
    );
}
