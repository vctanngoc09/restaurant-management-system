package vn.edu.ut.resto.controller;


import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import vn.edu.ut.resto.dto.response.ApiResponse;
import vn.edu.ut.resto.dto.response.PromotionResponse;

import vn.edu.ut.resto.mapper.PromotionMapper;

import vn.edu.ut.resto.service.PromotionService;

import java.util.List;


@RestController
@RequestMapping("/api/cashier/promotions")
@PreAuthorize("hasRole('CASHIER')")
public class CashierPromotionController {


    private final PromotionService
            promotionService;


    private final PromotionMapper
            promotionMapper;


    public CashierPromotionController(
            PromotionService promotionService,
            PromotionMapper promotionMapper
    ) {

        this.promotionService =
                promotionService;


        this.promotionMapper =
                promotionMapper;
    }


    // ==================================================
    // GET AVAILABLE PROMOTIONS FOR CASHIER
    //
    // GET
    // /api/cashier/promotions
    // ==================================================

    @GetMapping
    public ResponseEntity<
            ApiResponse<List<PromotionResponse>>
            >
    getAvailablePromotions() {


        List<PromotionResponse> responses =
                promotionService
                        .getCurrentlyAvailablePromotions()
                        .stream()
                        .map(
                                promotionMapper::toResponse
                        )
                        .toList();


        return ResponseEntity.ok(

                new ApiResponse<>(

                        200,

                        "Lấy danh sách mã giảm giá khả dụng thành công!",

                        responses
                )
        );
    }
}