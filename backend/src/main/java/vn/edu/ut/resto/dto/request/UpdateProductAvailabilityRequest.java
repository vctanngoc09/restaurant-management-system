package vn.edu.ut.resto.dto.request;

import jakarta.validation.constraints.NotNull;

import vn.edu.ut.resto.model.enums.EProductStatus;


public class UpdateProductAvailabilityRequest {


    @NotNull(
            message = "Trạng thái sản phẩm không được để trống."
    )
    private EProductStatus status;


    public UpdateProductAvailabilityRequest() {
    }


    public EProductStatus getStatus() {
        return status;
    }


    public void setStatus(
            EProductStatus status
    ) {
        this.status = status;
    }
}