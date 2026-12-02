package com.javafest.ecommerce.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import com.javafest.ecommerce.dto.CartRequest;
import com.javafest.ecommerce.dto.CartResponse;
import com.javafest.ecommerce.dto.FlashSaleCouponRequest;
import com.javafest.ecommerce.service.CartService;
import lombok.extern.slf4j.Slf4j;
import com.javafest.ecommerce.workshop.business.BusinessScenarioResult;
import com.javafest.ecommerce.workshop.business.BusinessScenarioService;
import org.springframework.beans.factory.ObjectProvider;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Cart", description = "Session-based shopping cart with coupons.")
@RestController
@RequestMapping("/api/cart")
@Slf4j
public class CartController {

    private final CartService cartService;
    private final ObjectProvider<BusinessScenarioService> scenarios;

    public CartController(CartService cartService, ObjectProvider<BusinessScenarioService> scenarios) {
        this.cartService = cartService;
        this.scenarios = scenarios;
    }

    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", examples = {@ExampleObject(name = "noCoupon", summary = "One phone, no coupon", value = "{\"sessionId\":\"SESS-1001\",\"customerId\":\"CUST-42\",\"items\":[{\"productId\":3,\"quantity\":1}]}"), @ExampleObject(name = "withCoupon", summary = "One phone with SAVE10 (total 107999.99)", value = "{\"sessionId\":\"SESS-1002\",\"customerId\":\"CUST-42\",\"items\":[{\"productId\":3,\"quantity\":1}],\"couponCode\":\"SAVE10\"}")}))
    @Operation(summary = "Create or replace a cart", description = "Builds the cart for a session from product ids and quantities, optionally applying a coupon.")
    @ApiResponse(responseCode = "201", description = "Cart saved")
    @ApiResponse(responseCode = "404", description = "Product not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Not Found", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Product not found: 999\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @PostMapping
    public ResponseEntity<CartResponse> createOrUpdateCart(@RequestBody CartRequest request) {
        log.info("POST /api/cart sessionId={}", request.sessionId());
        return ResponseEntity.status(HttpStatus.CREATED).body(cartService.createOrUpdateCart(request));
    }

    @Operation(summary = "Get a cart", description = "Returns the cart for a session.")
    @ApiResponse(responseCode = "200", description = "Cart found")
    @ApiResponse(responseCode = "404", description = "Cart not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Not Found", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Cart not found for session: SESS-9999\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @GetMapping("/{sessionId}")
    public ResponseEntity<CartResponse> getCart(@Parameter(description = "Client session identifier.", example = "SESS-1001") @PathVariable String sessionId) {
        log.info("GET /api/cart/{}", sessionId);
        return ResponseEntity.ok(cartService.getCart(sessionId));
    }

    @Operation(summary = "Delete a cart", description = "Removes the cart for a session.")
    @ApiResponse(responseCode = "204", description = "Cart deleted")
    @DeleteMapping("/{sessionId}")
    public ResponseEntity<Void> deleteCart(@Parameter(description = "Client session identifier.", example = "SESS-1001") @PathVariable String sessionId) {
        log.info("DELETE /api/cart/{}", sessionId);
        cartService.deleteCart(sessionId);
        return ResponseEntity.noContent().build();
    }

    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", examples = {@ExampleObject(name = "flash40", summary = "Apply FLASH40", value = "{\"couponCode\":\"FLASH40\",\"freshCart\":false}"), @ExampleObject(name = "save10", summary = "Apply SAVE10", value = "{\"couponCode\":\"SAVE10\",\"freshCart\":false}")}))
    @Operation(summary = "Apply a coupon to a cart", description = "Applies a coupon to the current cart total. Known codes: SAVE10 (10%), VIP15 (15%), FLASH40 (40%), BLACKFRIDAY25 (25%).")
    @ApiResponse(responseCode = "200", description = "Coupon applied (or ignored when the code is unknown)")
    @ApiResponse(responseCode = "404", description = "Cart not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Not Found", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Cart not found for session: SESS-9999\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @PostMapping("/{sessionId}/coupon")
    public ResponseEntity<CartResponse> applyFlashSaleCoupon(
            @Parameter(description = "Client session identifier.", example = "SESS-1001") @PathVariable String sessionId,
            @RequestBody FlashSaleCouponRequest request) {
        log.info("POST /api/cart/{}/coupon code={}", sessionId, request.couponCode());
        return ResponseEntity.ok(cartService.applyFlashSaleCoupon(sessionId, request.couponCode(), request.freshCart()));
    }

    @Operation(summary = "Apply coupon to multiple carts", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-coupon")
    public ResponseEntity<BusinessScenarioResult> bulkCoupon() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-012"));
    }

    @Operation(summary = "Run coupon batch on a cart", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/coupon-batch")
    public ResponseEntity<BusinessScenarioResult> couponBatch() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-006"));
    }
}
