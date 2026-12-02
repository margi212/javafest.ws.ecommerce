package com.javafest.ecommerce.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import com.javafest.ecommerce.dto.PromotionEvaluationRequest;
import com.javafest.ecommerce.dto.PromotionEvaluationResponse;
import com.javafest.ecommerce.service.PromotionEngine;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Promotions", description = "Evaluate discounts for a basket.")
@RestController
@RequestMapping("/api/promotions")
@Slf4j
public class PromotionController {

    private final PromotionEngine promotionEngine;

    public PromotionController(PromotionEngine promotionEngine) {
        this.promotionEngine = promotionEngine;
    }

    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", examples = {@ExampleObject(name = "vipWithCoupon", summary = "VIP customer, SAVE10, one laptop (discount 20000.00)", value = "{\"couponCode\":\"SAVE10\",\"customerTier\":\"VIP\",\"items\":[{\"productId\":1,\"sku\":\"LAPTOP-X1\",\"category\":\"Laptops\",\"unitPrice\":129999.99,\"quantity\":1}]}"), @ExampleObject(name = "blackFriday", summary = "BLACKFRIDAY25, standard tier", value = "{\"couponCode\":\"BLACKFRIDAY25\",\"customerTier\":\"STANDARD\",\"items\":[{\"productId\":8,\"sku\":\"HEADSET-N70\",\"category\":\"Audio\",\"unitPrice\":24999.99,\"quantity\":2}]}")}))
    @Operation(summary = "Evaluate promotions", description = "Applies coupon, VIP tier and high-volume discounts to a basket without placing an order.")
    @ApiResponse(responseCode = "200", description = "Promotions evaluated")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Validation Failed", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/validation\",\"title\":\"Validation Failed\",\"status\":400,\"detail\":\"must not be blank\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @PostMapping("/evaluate")
    public ResponseEntity<PromotionEvaluationResponse> evaluatePromotions(@Valid @RequestBody PromotionEvaluationRequest request) {
        log.info("POST /api/promotions/evaluate coupon={} tier={}",
            request.couponCode(), request.customerTier());
        return ResponseEntity.ok(promotionEngine.evaluatePromotions(request));
    }
}
