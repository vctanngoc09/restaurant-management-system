package vn.edu.ut.resto.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.ut.resto.dto.request.AdminReceiptFilter;
import vn.edu.ut.resto.dto.response.AdminReceiptPage;
import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.PaymentReceiptResponse;
import vn.edu.ut.resto.service.AdminReceiptService;

@RestController
@RequestMapping("/api/admin/receipts")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReceiptController {
    private final AdminReceiptService service;

    public AdminReceiptController(AdminReceiptService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<AdminReceiptPage> getReceipts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @ModelAttribute AdminReceiptFilter filter) {
        return new ApiResponse<>(200, "Lấy danh sách hóa đơn thành công!", service.getReceipts(page, size, filter));
    }

    @GetMapping("/{paymentId}")
    public ApiResponse<PaymentReceiptResponse> getReceipt(@PathVariable Long paymentId) {
        return new ApiResponse<>(200, "Lấy hóa đơn thành công!", service.getReceipt(paymentId));
    }
}
