package vn.edu.ut.resto.model;

import vn.edu.ut.resto.model.enums.EExpenseFundingSource;

import jakarta.persistence.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@SQLRestriction("deleted_at IS NULL")
@Table(name = "expenses", indexes = @Index(name = "idx_expenses_category_id", columnList = "category_id"))
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate expenseDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private ExpenseCategory category;

    @Column(nullable = false)
    private Double amount;

    @Enumerated(EnumType.STRING)
    @Column(name = "funding_source", length = 32)
    private EExpenseFundingSource fundingSource;

    @Column(length = 500)
    private String note;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spender_id")
    private User spender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false, updatable = false)
    private User createdBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Column(name = "deleted_by")
    private Long deletedBy;

    public void markDeleted(Long userId) {
        deletedAt = LocalDateTime.now();
        deletedBy = userId;
    }

    public Expense() {
    }


    public Expense(
            LocalDate expenseDate,
            ExpenseCategory category,
            Double amount,
            EExpenseFundingSource fundingSource,
            String note,
            User spender,
            User createdBy
    ) {
        this.expenseDate = expenseDate;
        this.category = category;
        this.amount = amount;
        this.fundingSource = fundingSource;
        this.note = note;
        this.spender = spender;
        this.createdBy = createdBy;
    }

    @PrePersist
    protected void onCreate() {

        createdAt = LocalDateTime.now();
        if (expenseDate == null) {
            expenseDate = LocalDate.now();
        }
    }

    public Long getId() {
        return id;
    }


    public void setId(Long id) {
        this.id = id;
    }


    public LocalDate getExpenseDate() {
        return expenseDate;
    }


    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }


    public ExpenseCategory getCategory() {
        return category;
    }


    public void setCategory(ExpenseCategory category) {
        this.category = category;
    }


    public Double getAmount() {
        return amount;
    }


    public void setAmount(Double amount) {
        this.amount = amount;
    }


    public EExpenseFundingSource getFundingSource() {
        return fundingSource;
    }

    public void setFundingSource(EExpenseFundingSource fundingSource) {
        this.fundingSource = fundingSource;
    }

    public String getNote() {
        return note;
    }


    public void setNote(String note) {
        this.note = note;
    }


    public User getSpender() {
        return spender;
    }


    public void setSpender(User spender) {
        this.spender = spender;
    }


    public User getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }


    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
