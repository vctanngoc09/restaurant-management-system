package vn.edu.ut.resto.controller;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import vn.edu.ut.resto.dto.request.UpdateProductAvailabilityRequest;

import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.ProductResponse;

import vn.edu.ut.resto.mapper.ProductMapper;

import vn.edu.ut.resto.model.Product;

import vn.edu.ut.resto.model.enums.EProductStatus;

import vn.edu.ut.resto.service.ProductService;
import java.util.List;


@RestController
@RequestMapping("/api/chef/products")
@PreAuthorize(
        "hasAnyRole('CHEF', 'ADMIN')"
)
public class ChefProductController {


    @Autowired
    private ProductService productService;


    @Autowired
    private ProductMapper productMapper;

    @GetMapping
    public ResponseEntity<
            ApiResponse<List<ProductResponse>>
            >
    getProducts() {

        List<ProductResponse> responses =
                productService
                        .getMenuProducts()
                        .stream()
                        .map(
                                productMapper::toResponse
                        )
                        .toList();


        return ResponseEntity.ok(

                new ApiResponse<>(

                        200,

                        "Lấy danh sách món cho bếp thành công!",

                        responses
                )
        );
    }


    // ==================================================
    // UPDATE AVAILABILITY
    //
    // AVAILABLE
    // OUT_OF_STOCK
    // ==================================================

    @PatchMapping(
            "/{productId}/availability"
    )
    public ResponseEntity<
            ApiResponse<ProductResponse>
            >
    updateAvailability(

            @PathVariable
            Long productId,

            @Valid
            @RequestBody
            UpdateProductAvailabilityRequest request
    ) {

        Product product =
                productService
                        .updateAvailability(
                                productId,
                                request.getStatus()
                        );


        String message;


        if (
                product.getStatus()
                        == EProductStatus.OUT_OF_STOCK
        ) {

            message =
                    "Đã báo hết món.";

        } else {

            message =
                    "Món đã sẵn sàng để bán.";
        }


        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        message,
                        productMapper.toResponse(
                                product
                        )
                )
        );
    }
}