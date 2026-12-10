package vn.edu.ut.resto.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public class ExpenseRequest {

    private LocalDate expenseDate;

    @NotNull(message = "Danh mục chi phí là bắt buộc!")
    @Positive(message = "ID danh mục chi phí phải lớn hơn 0!")
    private Long categoryId;

    @NotNull(message = "Số tiền không được để trống!")
    private Double amount;

    @Size(max = 500, message = "Ghi chú không được vượt quá 500 ký tự!")
    private String note;

    private Long spenderId;

    public ExpenseRequest() {
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    @JsonIgnore
    @AssertTrue(message = "Số tiền phải là số hữu hạn lớn hơn 0!")
    public boolean isAmountValid() {
        return amount == null || (Double.isFinite(amount) && amount > 0);
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Long getSpenderId() {
        return spenderId;
    }

    public void setSpenderId(Long spenderId) {
        this.spenderId = spenderId;
    }
}
