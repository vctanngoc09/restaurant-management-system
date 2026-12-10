package vn.edu.ut.resto.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.ut.resto.dto.request.ExpenseRequest;
import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.ExpenseResponse;
import vn.edu.ut.resto.dto.response.PageResponse;
import vn.edu.ut.resto.service.ExpenseService;


@RestController
@RequestMapping("/api/expenses")
@PreAuthorize("hasRole('ADMIN')")
public class ExpenseController {

    @Autowired
    private ExpenseService expenseService;

    @PostMapping
    public ResponseEntity<ApiResponse<ExpenseResponse>> createExpense(
            @Valid @RequestBody ExpenseRequest request
    ) {
        ExpenseResponse expense = expenseService.createExpense(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ApiResponse<>(201, "Thêm khoản chi thành công!", expense));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ExpenseResponse>>> getAllExpenses(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        PageResponse<ExpenseResponse> expenses = PageResponse.from(expenseService.getAllExpenses(page, size));
        return ResponseEntity.ok(new ApiResponse<>(200, "Lấy danh sách khoản chi thành công!", expenses));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ExpenseResponse>> getExpenseById(
            @PathVariable Long id
    ) {
        ExpenseResponse expense = expenseService.getExpenseById(id);
        return ResponseEntity.ok(new ApiResponse<>(200, "Lấy thông tin khoản chi thành công!", expense));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ExpenseResponse>> updateExpense(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseRequest request
    ) {
        ExpenseResponse expense = expenseService.updateExpense(id, request);
        return ResponseEntity.ok(new ApiResponse<>(200, "Cập nhật khoản chi thành công!", expense));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteExpense(
            @PathVariable Long id
    ) {
        expenseService.deleteExpense(id);
        return ResponseEntity.ok(new ApiResponse<>(200, "Xóa khoản chi thành công!", null));
    }
}
