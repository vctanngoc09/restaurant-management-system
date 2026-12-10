package vn.edu.ut.resto.service;

import org.springframework.data.domain.Page;
import vn.edu.ut.resto.dto.request.ExpenseRequest;
import vn.edu.ut.resto.dto.response.ExpenseResponse;

public interface ExpenseService {

    ExpenseResponse createExpense(ExpenseRequest request);

    Page<ExpenseResponse> getAllExpenses(int page, int size);

    ExpenseResponse getExpenseById(Long id);

    ExpenseResponse updateExpense(Long id, ExpenseRequest request);

    void deleteExpense(Long id);
}