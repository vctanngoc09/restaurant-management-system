package vn.edu.ut.resto.model;

import jakarta.persistence.*;
import org.hibernate.annotations.GeneratedColumn;

@Entity
@Table(name = "expense_categories", uniqueConstraints = @UniqueConstraint(
        name = ExpenseCategory.UNIQUE_NAME_CONSTRAINT, columnNames = "normalized_name"))
public class ExpenseCategory {

    public static final String UNIQUE_NAME_CONSTRAINT = "uk_expense_categories_normalized_name";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @GeneratedColumn("lower(name)")
    @Column(name = "normalized_name", columnDefinition = "text")
    private String normalizedName;

    @Column(nullable = false)
    private boolean active = true;

    public ExpenseCategory() {
    }

    public ExpenseCategory(String name) {
        this.name = name;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
