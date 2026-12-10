package vn.edu.ut.resto.dto.request;

import jakarta.validation.constraints.NotNull;

public class ExpenseCategoryStatusRequest {

    @NotNull(message = "Trạng thái danh mục chi phí là bắt buộc!")
    private Boolean active;

    public ExpenseCategoryStatusRequest() {
    }

    public ExpenseCategoryStatusRequest(Boolean active) {
        this.active = active;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }
}
