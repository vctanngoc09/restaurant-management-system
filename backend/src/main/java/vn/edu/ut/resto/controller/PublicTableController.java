package vn.edu.ut.resto.controller;


import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.ProductResponse;
import vn.edu.ut.resto.dto.response.PublicTableOrderResponse;
import vn.edu.ut.resto.dto.response.ServiceRequestResponse;

import vn.edu.ut.resto.mapper.ProductMapper;

import vn.edu.ut.resto.service.ProductService;
import vn.edu.ut.resto.service.PublicTableService;
import vn.edu.ut.resto.service.ServiceRequestService;

import java.util.List;

@RestController
@RequestMapping("/api/public/tables")
public class PublicTableController {


    @Autowired
    private PublicTableService
            publicTableService;


    @Autowired
    private ProductService
            productService;


    @Autowired
    private ProductMapper
            productMapper;


    @Autowired
    private ServiceRequestService
            serviceRequestService;


    // ==================================================
    // TABLE + CURRENT ORDER
    // ==================================================

    @GetMapping(
            "/{qrToken}"
    )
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
    // ==================================================

    @GetMapping(
            "/{qrToken}/menu"
    )
    public ResponseEntity<
            ApiResponse<List<ProductResponse>>
            >
    getPublicMenu(

            @PathVariable
            String qrToken
    ) {


        // Validate QR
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

    @GetMapping("/{qrToken}/service-requests/pending")
    public ResponseEntity<ApiResponse<ServiceRequestResponse>> getPendingServiceRequest(
            @PathVariable
            String qrToken
    ) {


        ServiceRequestResponse response =
                serviceRequestService
                        .getPendingOrderAssistance(
                                qrToken
                        );


        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "Lấy trạng thái yêu cầu phục vụ thành công!",
                        response
                )
        );
    }

    @PostMapping("/{qrToken}/service-requests")
    public ResponseEntity<ApiResponse<ServiceRequestResponse>> requestOrderAssistance(
            @PathVariable
            String qrToken
    ) {


        ServiceRequestResponse response =
                serviceRequestService
                        .requestOrderAssistance(
                                qrToken
                        );


        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "Đã gửi yêu cầu đến nhân viên phục vụ!",
                        response
                )
        );
    }
}