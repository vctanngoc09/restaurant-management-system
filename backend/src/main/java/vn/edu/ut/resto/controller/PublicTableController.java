package vn.edu.ut.resto.controller;


import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.ProductResponse;
import vn.edu.ut.resto.dto.response.PublicTableOrderResponse;

import vn.edu.ut.resto.mapper.ProductMapper;
import vn.edu.ut.resto.service.ProductService;
import vn.edu.ut.resto.service.PublicTableService;

import java.util.List;

@RestController
@RequestMapping("/api/public/tables")
public class PublicTableController {


    @Autowired
    private PublicTableService publicTableService;


    @Autowired
    private ProductService productService;


    @Autowired
    private ProductMapper productMapper;

    @GetMapping("/{qrToken}")
    public ResponseEntity<
            ApiResponse<PublicTableOrderResponse>
            >
    getTableOrderByQrToken(
            @PathVariable
            String qrToken
    ) {

        PublicTableOrderResponse response =
                publicTableService
                        .getTableOrderByQrToken(
                                qrToken
                        );


        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "Lấy thông tin bàn thành công!",
                        response
                )
        );
    }


    // ==================================================
    // PUBLIC MENU
    //
    // GET
    // /api/public/tables/{qrToken}/menu
    //
    // QR phải hợp lệ.
    //
    // READ ONLY:
    // Guest chỉ xem món.
    // Không có API thêm món.
    // ==================================================

    @GetMapping("/{qrToken}/menu")
    public ResponseEntity<ApiResponse<List<ProductResponse>>>
    getPublicMenu(@PathVariable String qrToken) {
        // ==================================================
        // VALIDATE QR
        //
        // Invalid token sẽ throw 404.
        // ==================================================

        publicTableService
                .getTableOrderByQrToken(
                        qrToken
                );


        List<ProductResponse> products =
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

                        "Lấy thực đơn thành công!",

                        products
                )
        );
    }
}