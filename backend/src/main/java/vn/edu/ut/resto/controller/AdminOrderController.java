package vn.edu.ut.resto.controller;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.data.domain.Page;

import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.*;

import vn.edu.ut.resto.dto.request.CancelOrderRequest;
import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.OrderResponse;
import vn.edu.ut.resto.dto.response.PageResponse;

import vn.edu.ut.resto.mapper.OrderMapper;

import vn.edu.ut.resto.model.Order;

import vn.edu.ut.resto.model.enums.EOrderStatus;
import vn.edu.ut.resto.model.enums.EOrderType;

import vn.edu.ut.resto.service.OrderCancellationService;
import vn.edu.ut.resto.service.OrderService;


@RestController
@RequestMapping("/api/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {


    @Autowired
    private OrderService orderService;


    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderCancellationService
            orderCancellationService;


    // ==================================================
    // GET ALL + FILTER + PAGINATION
    // ==================================================

    @GetMapping
    public ResponseEntity<
            ApiResponse<PageResponse<OrderResponse>>
            >
    getAllOrders(

            @RequestParam(
                    defaultValue = "0"
            )
            int page,

            @RequestParam(
                    defaultValue = "8"
            )
            int size,

            @RequestParam(
                    required = false
            )
            String keyword,

            @RequestParam(
                    required = false
            )
            EOrderStatus status,

            @RequestParam(
                    required = false
            )
            EOrderType orderType
    ) {

        Page<OrderResponse> orderPage =
                orderService
                        .getAdminOrders(
                                page,
                                size,
                                keyword,
                                status,
                                orderType
                        )
                        .map(
                                orderMapper::toSummaryResponse
                        );


        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "Lấy danh sách đơn hàng thành công!",
                        PageResponse.from(
                                orderPage
                        )
                )
        );
    }


    // ==================================================
    // GET DETAILS
    // ==================================================

    @GetMapping("/{orderId}")
    public ResponseEntity<
            ApiResponse<OrderResponse>
            >
    getOrderDetails(
            @PathVariable
            Long orderId
    ) {

        Order order =
                orderService
                        .getOrderDetails(
                                orderId
                        );


        return ResponseEntity.ok(
                new ApiResponse<>(
                        200,
                        "Lấy chi tiết đơn hàng thành công!",
                        orderMapper.toResponse(
                                order
                        )
                )
        );
    }

    // ==================================================
// CANCEL ORDER
//
// PATCH
// /api/admin/orders/{orderId}/cancel
// ==================================================

    @PatchMapping(
            "/{orderId}/cancel"
    )
    public ResponseEntity<
            ApiResponse<OrderResponse>
            >
    cancelOrder(

            @PathVariable
            Long orderId,

            @Valid
            @RequestBody
            CancelOrderRequest request
    ) {

        Order order =
                orderCancellationService
                        .cancelOrder(
                                orderId,
                                request.getReason()
                        );


        return ResponseEntity.ok(

                new ApiResponse<>(

                        200,

                        "Hủy đơn hàng thành công!",

                        orderMapper.toResponse(
                                order
                        )
                )
        );
    }
}