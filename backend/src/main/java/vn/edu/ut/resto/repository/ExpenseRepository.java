package vn.edu.ut.resto.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import vn.edu.ut.resto.dto.request.ExpenseFilterRequest;
import vn.edu.ut.resto.model.Expense;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    String IN_PERIOD = """
            WHERE e.expenseDate >= COALESCE(:startDate, e.expenseDate)
              AND e.expenseDate <= COALESCE(:endDate, e.expenseDate)
            """;

    String FILTERED = "FROM Expense e LEFT JOIN e.spender s " + IN_PERIOD + """
              AND (:#{#filter.categoryId == null} = true OR e.category.id = :#{#filter.categoryId})
              AND (:#{#filter.fundingSource == null} = true OR e.fundingSource = :#{#filter.fundingSource})
              AND (:#{#filter.spenderId == null} = true OR e.spender.id = :#{#filter.spenderId})
              AND (:#{#filter.createdById == null} = true OR e.createdBy.id = :#{#filter.createdById})
              AND (:#{#filter.minAmount == null} = true OR e.amount >= :#{#filter.minAmount})
              AND (:#{#filter.maxAmount == null} = true OR e.amount <= :#{#filter.maxAmount})
              AND (:#{#filter.keyword.isEmpty()} = true
                OR LOCATE(:#{#filter.keyword}, LOWER(e.category.name)) > 0
                OR LOCATE(:#{#filter.keyword}, LOWER(COALESCE(s.fullName, 'Khoản chi chung'))) > 0
                OR LOCATE(:#{#filter.keyword}, LOWER(e.createdBy.fullName)) > 0
                OR LOCATE(:#{#filter.keyword}, LOWER(e.note)) > 0
                OR LOCATE(:#{#filter.keyword}, CAST(e.id AS String)) > 0
                OR LOCATE(:#{#filter.keyword}, CONCAT('exp', CASE WHEN e.id < 10 THEN '0' ELSE '' END, CAST(e.id AS String))) > 0
                OR LOCATE(:#{#filter.keyword}, CONCAT(SUBSTRING(CAST(e.expenseDate AS String), 9, 2), '/',
                    SUBSTRING(CAST(e.expenseDate AS String), 6, 2), '/', SUBSTRING(CAST(e.expenseDate AS String), 1, 4))) > 0
                OR LOCATE(:#{#filter.keyword}, CAST(e.expenseDate AS String)) > 0)
            """;

    @EntityGraph(attributePaths = {"category", "spender"})
    @Query("SELECT e " + FILTERED)
    Page<Expense> findFiltered(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("filter") ExpenseFilterRequest filter,
            Pageable pageable
    );

    @Query("SELECT COALESCE(SUM(CAST(e.amount AS BigDecimal)), 0) " + FILTERED)
    BigDecimal sumFiltered(@Param("startDate") LocalDate startDate,
                           @Param("endDate") LocalDate endDate,
                           @Param("filter") ExpenseFilterRequest filter);

    interface CategoryTotals {
        String getCategoryName();
        BigDecimal getTotalExpenses();
        long getExpenseCount();
    }

    @Query("""
            SELECT e.category.name AS categoryName, SUM(CAST(e.amount AS BigDecimal)) AS totalExpenses,
                   COUNT(e) AS expenseCount
            FROM Expense e
            """ + IN_PERIOD + " GROUP BY e.category.id, e.category.name ORDER BY totalExpenses DESC, e.category.name")
    List<CategoryTotals> summarizePeriod(@Param("startDate") LocalDate startDate,
                                         @Param("endDate") LocalDate endDate);

    @EntityGraph(attributePaths = {"category", "spender"})
    Optional<Expense> findDetailedById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Expense> findForUpdateById(Long id);
}
