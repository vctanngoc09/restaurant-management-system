package vn.edu.ut.resto.mapper;

import org.springframework.stereotype.Component;
import vn.edu.ut.resto.dto.request.ExpenseRequest;
import vn.edu.ut.resto.dto.response.ExpenseResponse;
import vn.edu.ut.resto.model.Expense;
import vn.edu.ut.resto.model.ExpenseCategory;
import vn.edu.ut.resto.model.User;

@Component
public class ExpenseMapper {

    public Expense toEntity(
            ExpenseRequest request,
            ExpenseCategory category,
            User spender,
            User createdBy
    ) {
        return new Expense(
                request.getExpenseDate(),
                category,
                request.getAmount(),
                request.getFundingSource(),
                request.getNote(),
                spender,
                createdBy
        );
    }

    public void updateEntity(ExpenseRequest request, Expense expense) {
        if (request == null || expense == null) {
            return;
        }

        if (request.getExpenseDate() != null) {
            expense.setExpenseDate(request.getExpenseDate());
        }
        expense.setAmount(request.getAmount());
        if (request.getFundingSource() != null) {
            expense.setFundingSource(request.getFundingSource());
        }
        expense.setNote(request.getNote());
    }

    public ExpenseResponse toResponse(Expense expense) {
        if (expense == null) {
            return null;
        }

        ExpenseResponse response = new ExpenseResponse();
        response.setId(expense.getId());
        response.setExpenseDate(expense.getExpenseDate());
        response.setCategoryId(expense.getCategory().getId());
        response.setCategoryName(expense.getCategory().getName());
        response.setAmount(expense.getAmount());
        response.setFundingSource(expense.getFundingSource());
        response.setNote(expense.getNote());
        response.setCreatedBy(expense.getCreatedBy().getId());
        response.setCreatedAt(expense.getCreatedAt());

        if (expense.getSpender() != null) {
            response.setSpenderId(expense.getSpender().getId());
            response.setSpenderName(expense.getSpender().getFullName());
        }

        return response;
    }
}
