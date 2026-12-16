package vn.edu.ut.resto.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.edu.ut.resto.model.Payment;
import vn.edu.ut.resto.model.enums.EPaymentMethod;
import vn.edu.ut.resto.model.enums.EPaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    boolean existsByOrder_IdAndPaymentStatus(Long orderId, EPaymentStatus paymentStatus);

    @EntityGraph(attributePaths = {"order", "order.table", "order.orderItems", "order.orderItems.product"})
    Optional<Payment> findByOrder_IdAndPaymentStatus(Long orderId, EPaymentStatus paymentStatus);

    @EntityGraph(attributePaths = {"order", "order.table", "promotion"})
    Optional<Payment> findFirstByOrder_IdAndPaymentMethodOrderByIdDesc(
            Long orderId, EPaymentMethod paymentMethod);

    @EntityGraph(attributePaths = {"order", "order.table", "promotion"})
    Optional<Payment> findFirstByOrder_IdAndPaymentMethodAndPaymentStatusOrderByIdDesc(
            Long orderId, EPaymentMethod paymentMethod, EPaymentStatus paymentStatus);

    @EntityGraph(attributePaths = {"order", "order.table", "promotion"})
    Optional<Payment> findByPayosOrderCode(Long payosOrderCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = {"order", "order.table", "promotion"})
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findByIdForUpdate(@Param("id") Long id);

    // ==================================================
    // DASHBOARD & DAILY REPORT QUERIES
    // ==================================================

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.paymentStatus = :status AND p.paidAt IS NOT NULL
            """)
    BigDecimal sumPaidAmount(@Param("status") EPaymentStatus status);

    @Query("""
            SELECT p.paymentMethod,
                   COUNT(p.id),
                   COALESCE(SUM(p.amount), 0),
                   COALESCE(SUM(p.discountAmount), 0),
                   COALESCE(SUM(p.vatAmount), 0)
            FROM Payment p
            WHERE p.paymentStatus = :status
              AND p.paidAt >= :start
              AND p.paidAt < :end
            GROUP BY p.paymentMethod
            """)
    List<Object[]> aggregateByPaymentMethodInPaidRange(
            @Param("status") EPaymentStatus status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );

    @Query("""
            SELECT p.paidAt,
                   p.paymentMethod,
                   p.amount,
                   p.discountAmount,
                   p.vatAmount
            FROM Payment p
            WHERE p.paymentStatus = :status
              AND p.paidAt >= :start
              AND p.paidAt < :end
            ORDER BY p.paidAt ASC
            """)
    List<Object[]> findPaidPaymentMetricsInRange(
            @Param("status") EPaymentStatus status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );
}
