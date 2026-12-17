package vn.edu.ut.resto.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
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
    @EntityGraph(attributePaths = {"order", "order.table", "order.orderItems", "order.orderItems.product"})
    Optional<Payment> findByIdAndPaymentStatus(Long id, EPaymentStatus paymentStatus);

    String TRANSACTIONS = """
            FROM Payment p
            WHERE p.paymentStatus IN :statuses
              AND ((:categoryId IS NULL AND :productId IS NULL) OR EXISTS (
                  SELECT 1 FROM OrderItem item
                  WHERE item.order = p.order
                    AND (:categoryId IS NULL OR item.product.category.id = :categoryId)
                    AND (:productId IS NULL OR item.product.id = :productId)
              ))
              AND (cast(:start as LocalDateTime) IS NULL OR coalesce(p.paidAt, p.createdAt) >= :start)
              AND (cast(:endExclusive as LocalDateTime) IS NULL OR coalesce(p.paidAt, p.createdAt) < :endExclusive)
              AND (
                  (:fromMinute <= :toMinute AND hour(coalesce(p.paidAt, p.createdAt))*60 + minute(coalesce(p.paidAt, p.createdAt)) BETWEEN :fromMinute AND :toMinute)
                  OR (:fromMinute > :toMinute AND (
                      hour(coalesce(p.paidAt, p.createdAt))*60 + minute(coalesce(p.paidAt, p.createdAt)) >= :fromMinute
                      OR hour(coalesce(p.paidAt, p.createdAt))*60 + minute(coalesce(p.paidAt, p.createdAt)) <= :toMinute
                  ))
              )
              AND (:method IS NULL OR p.paymentMethod = :method)
              AND (:cashierId IS NULL OR p.cashier.id = :cashierId)
              AND (:paymentId IS NULL OR p.id = :paymentId)
            """;

    @Query("SELECT p " + TRANSACTIONS + " ORDER BY coalesce(p.paidAt, p.createdAt) DESC, p.id DESC")
    List<Payment> findTransactions(
            @Param("start") LocalDateTime start, @Param("endExclusive") LocalDateTime endExclusive,
            @Param("fromMinute") int fromMinute, @Param("toMinute") int toMinute,
            @Param("method") EPaymentMethod method, @Param("cashierId") Long cashierId,
            @Param("categoryId") Long categoryId, @Param("productId") Long productId,
            @Param("statuses") List<EPaymentStatus> statuses, @Param("paymentId") Long paymentId, Pageable pageable);

    interface ReceiptTotals {
        long getQuantity();
        EPaymentMethod getMethod();
        BigDecimal getAmount();
    }

    @Query("SELECT count(p) AS quantity, p.paymentMethod AS method, "
            + "sum(case when p.paymentStatus = vn.edu.ut.resto.model.enums.EPaymentStatus.SUCCESS "
            + "then p.amount else 0 end) AS amount "
            + TRANSACTIONS + " GROUP BY p.paymentMethod")
    List<ReceiptTotals> sumTransactions(
            @Param("start") LocalDateTime start, @Param("endExclusive") LocalDateTime endExclusive,
            @Param("fromMinute") int fromMinute, @Param("toMinute") int toMinute,
            @Param("method") EPaymentMethod method, @Param("cashierId") Long cashierId,
            @Param("categoryId") Long categoryId, @Param("productId") Long productId,
            @Param("statuses") List<EPaymentStatus> statuses, @Param("paymentId") Long paymentId);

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
