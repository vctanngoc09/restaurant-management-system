package vn.edu.ut.resto.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ExpenseCategoryRequest {

    @NotBlank(message = "Tên danh mục chi phí không được để trống!")
    @Size(max = 100, message = "Tên danh mục chi phí không được vượt quá 100 ký tự!")
    private String name;

    public ExpenseCategoryRequest() {
    }

    public ExpenseCategoryRequest(String name) {
        setName(name);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name.strip() : null;
    }
}
