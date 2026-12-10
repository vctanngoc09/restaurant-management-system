package vn.edu.ut.resto.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import vn.edu.ut.resto.dto.request.ExpenseCategoryRequest;
import vn.edu.ut.resto.dto.request.ExpenseCategoryStatusRequest;
import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.ExpenseCategoryResponse;
import vn.edu.ut.resto.service.ExpenseCategoryService;

import java.util.List;

@RestController
@RequestMapping("/api/admin/expense-categories")
@PreAuthorize("hasRole('ADMIN')")
public class ExpenseCategoryController {

    private final ExpenseCategoryService categoryService;

    public ExpenseCategoryController(ExpenseCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ExpenseCategoryResponse>>> getCategories(
            @RequestParam(defaultValue = "true") boolean activeOnly
    ) {
        return ResponseEntity.ok(new ApiResponse<>(200, "Lấy danh sách danh mục chi phí thành công!",
                categoryService.getCategories(activeOnly)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ExpenseCategoryResponse>> createCategory(
            @Valid @RequestBody ExpenseCategoryRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>(201, "Thêm danh mục chi phí thành công!",
                        categoryService.createCategory(request.getName())));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ExpenseCategoryResponse>> renameCategory(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseCategoryRequest request
    ) {
        return ResponseEntity.ok(new ApiResponse<>(200, "Đổi tên danh mục chi phí thành công!",
                categoryService.renameCategory(id, request.getName())));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ExpenseCategoryResponse>> setCategoryActive(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseCategoryStatusRequest request
    ) {
        return ResponseEntity.ok(new ApiResponse<>(200, "Cập nhật trạng thái danh mục chi phí thành công!",
                categoryService.setCategoryActive(id, request.getActive())));
    }
}
