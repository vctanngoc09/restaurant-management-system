package vn.edu.ut.resto.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import vn.edu.ut.resto.model.OrderItem;

import vn.edu.ut.resto.model.enums.EOrderItemStatus;
import vn.edu.ut.resto.model.enums.EPaymentStatus;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;


public interface OrderItemRepository
        extends JpaRepository<OrderItem, Long> {


    // ==================================================
    // FIND ITEM DETAILS
    // ==================================================

    @EntityGraph(
            attributePaths = {
                    "order",
                    "order.table",
                    "order.user",
                    "product",
                    "kitchenTicket"
            }
    )
    Optional<OrderItem>
    findWithDetailsById(
            Long id
    );


    // ==================================================
    // UNFIRED ITEMS
    //
    // Dùng sau này cho:
    // TAKE_AWAY / DELIVERY
    // payment SUCCESS.
    // ==================================================

    List<OrderItem>
    findByOrder_IdAndKitchenTicketIsNull(
            Long orderId
    );


    // ==================================================
    // TICKET:
    // còn món chưa hoàn thành bếp?
    //
    // allowedFinishedStatuses:
    // READY / SERVED
    // ==================================================

    boolean
    existsByKitchenTicket_IdAndStatusNotIn(
            Long kitchenTicketId,

            Collection<EOrderItemStatus>
                    finishedStatuses
    );


    // ==================================================
    // TICKET:
    // còn món chưa SERVED?
    // ==================================================

    boolean
    existsByKitchenTicket_IdAndStatusNot(
            Long kitchenTicketId,

            EOrderItemStatus status
    );


    // ==================================================
    // ORDER:
    // còn món chưa SERVED?
    // ==================================================

    boolean existsByOrder_IdAndStatusNot(
            Long orderId,

            EOrderItemStatus status
    );

    // ==================================================
    // DASHBOARD & DAILY REPORT QUERIES
    // ==================================================

    @Query("""
            SELECT COALESCE(SUM(oi.quantity), 0)
            FROM OrderItem oi
            WHERE oi.order.id IN (
                SELECT p.order.id
                FROM Payment p
                WHERE p.paymentStatus = :paymentStatus
                  AND p.paidAt >= :start
                  AND p.paidAt < :end
            )
            """)
    Long sumSoldQuantityByPaidRange(
            @Param("paymentStatus") EPaymentStatus paymentStatus,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    @Query("""
            SELECT p.paidAt, oi.quantity
            FROM OrderItem oi
            JOIN oi.order o
            JOIN o.payments p
            WHERE p.paymentStatus = :paymentStatus
              AND p.paidAt >= :start
              AND p.paidAt < :end
            """)
    List<Object[]> findSoldItemQuantitiesWithPaidAtInRange(
            @Param("paymentStatus") EPaymentStatus paymentStatus,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    @Query("""
            SELECT oi.product.id,
                   oi.product.name,
                   oi.product.urlImg,
                   COALESCE(SUM(oi.quantity), 0),
                   COALESCE(SUM(oi.price * oi.quantity), 0)
            FROM OrderItem oi
            WHERE oi.order.id IN (
                SELECT p.order.id
                FROM Payment p
                WHERE p.paymentStatus = :paymentStatus
                  AND p.paidAt >= :start
                  AND p.paidAt < :end
            )
            GROUP BY oi.product.id, oi.product.name, oi.product.urlImg
            ORDER BY SUM(oi.quantity) DESC, SUM(oi.price * oi.quantity) DESC
            """)
    List<Object[]> findTopSellingProductsByPaidRange(
            @Param("paymentStatus") EPaymentStatus paymentStatus,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            Pageable pageable
    );

    @Query("""
            SELECT oi.product.id,
                   oi.product.name,
                   oi.product.urlImg,
                   COALESCE(SUM(oi.quantity), 0),
                   COALESCE(SUM(oi.price * oi.quantity), 0)
            FROM OrderItem oi
            WHERE oi.order.id IN (
                SELECT p.order.id
                FROM Payment p
                WHERE p.paymentStatus = :paymentStatus
                  AND p.paidAt >= :start
                  AND p.paidAt < :end
            )
            GROUP BY oi.product.id, oi.product.name, oi.product.urlImg
            ORDER BY SUM(oi.price * oi.quantity) DESC, SUM(oi.quantity) DESC
            """)
    List<Object[]> findTopRevenueProductsByPaidRange(
            @Param("paymentStatus") EPaymentStatus paymentStatus,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end,
            Pageable pageable
    );
}