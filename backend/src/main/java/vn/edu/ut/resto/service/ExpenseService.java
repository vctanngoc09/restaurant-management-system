package vn.edu.ut.resto.service;

import vn.edu.ut.resto.dto.request.ExpenseFilterRequest;
import vn.edu.ut.resto.dto.request.ExpenseRequest;
import vn.edu.ut.resto.dto.response.ExpensePageResponse;
import vn.edu.ut.resto.dto.response.ExpenseResponse;

public interface ExpenseService {

    ExpenseResponse createExpense(ExpenseRequest request);

    ExpensePageResponse getAllExpenses(ExpenseFilterRequest filter);

    ExpenseResponse getExpenseById(Long id);

    ExpenseResponse updateExpense(Long id, ExpenseRequest request);

    void deleteExpense(Long id);
}
