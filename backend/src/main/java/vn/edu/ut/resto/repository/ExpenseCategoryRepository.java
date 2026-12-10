package vn.edu.ut.resto.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;
import vn.edu.ut.resto.model.ExpenseCategory;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, Long> {

    List<ExpenseCategory> findByActiveTrueOrderByNameAsc();

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<ExpenseCategory> findForAssignmentById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ExpenseCategory> findForUpdateById(Long id);
}
