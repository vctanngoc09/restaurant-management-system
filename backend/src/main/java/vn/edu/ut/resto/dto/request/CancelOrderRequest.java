package vn.edu.ut.resto.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CancelOrderRequest {

    @NotBlank(
            message = "Lý do hủy đơn không được để trống."
    )
    @Size(
            max = 200,
            message = "Lý do hủy đơn không được vượt quá 200 ký tự."
    )
    private String reason;


    public CancelOrderRequest() {
    }


    public String getReason() {
        return reason;
    }


    public void setReason(
            String reason
    ) {
        this.reason = reason;
    }
}