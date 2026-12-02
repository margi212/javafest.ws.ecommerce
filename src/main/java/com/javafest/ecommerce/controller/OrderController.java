package com.javafest.ecommerce.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import com.javafest.ecommerce.ai.CheckoutFailureAnalyzer;
import com.javafest.ecommerce.config.RateLimitingService;
import com.javafest.ecommerce.dto.OrderActionRequest;
import com.javafest.ecommerce.dto.OrderRequest;
import com.javafest.ecommerce.dto.OrderResponse;
import com.javafest.ecommerce.service.OrderService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import com.javafest.ecommerce.workshop.business.BusinessScenarioResult;
import com.javafest.ecommerce.workshop.business.BusinessScenarioService;
import org.springframework.beans.factory.ObjectProvider;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Orders", description = "Place and read orders.")
@RestController
@RequestMapping("/api/orders")
@Slf4j
public class OrderController {

    private final OrderService orderService;
    private final RateLimitingService rateLimitingService;
    private final ObjectProvider<BusinessScenarioService> scenarios;
    private final CheckoutFailureAnalyzer failureAnalyzer;

    public OrderController(OrderService orderService,
                           RateLimitingService rateLimitingService,
                           CheckoutFailureAnalyzer failureAnalyzer,
                           ObjectProvider<BusinessScenarioService> scenarios) {
        this.orderService = orderService;
        this.rateLimitingService = rateLimitingService;
        this.scenarios = scenarios;
        this.failureAnalyzer = failureAnalyzer;
    }

    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", examples = {@ExampleObject(name = "singleLine", summary = "3 x USB4 cable (total 5099.97 after 15% discount)", value = "{\"customerId\":\"CUST-42\",\"items\":[{\"productId\":6,\"quantity\":3}]}"), @ExampleObject(name = "multiLine", summary = "Laptop plus case", value = "{\"customerId\":\"CUST-42\",\"items\":[{\"productId\":1,\"quantity\":1},{\"productId\":7,\"quantity\":1}]}"), @ExampleObject(name = "outOfStock", summary = "More units than are in stock - returns 409", value = "{\"customerId\":\"CUST-42\",\"items\":[{\"productId\":10,\"quantity\":99}]}")}))
    @Operation(summary = "Place an order", description = "Reserves stock and creates a CONFIRMED order with a 15 percent checkout discount. Each customer is limited to 100 orders per minute.")
    @ApiResponse(responseCode = "201", description = "Order placed")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Validation Failed", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/validation\",\"title\":\"Validation Failed\",\"status\":400,\"detail\":\"must not be blank\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @ApiResponse(responseCode = "404", description = "Product not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Not Found", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Product not found: 999\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @ApiResponse(responseCode = "409", description = "Not enough stock", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Insufficient Stock", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/insufficient-stock\",\"title\":\"Insufficient Stock\",\"status\":409,\"detail\":\"Insufficient stock for product LAPTOP-GAMER: requested=2 available=1\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @ApiResponse(responseCode = "429", description = "Rate limit exceeded for this customer")
    @PostMapping
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody OrderRequest request) {
        log.info("POST /api/orders for customer={}", request.customerId());

        if (!rateLimitingService.tryConsume(request.customerId())) {
            log.warn("Rate limit exceeded for customer={}", request.customerId());
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
        }

        try {
            OrderResponse response = orderService.placeOrder(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException e) {
            failureAnalyzer.recordFailure(request.customerId(), e);
            throw e;
        }
    }

    @Operation(summary = "Get an order", description = "Returns one order by reference.")
    @ApiResponse(responseCode = "200", description = "Order found")
    @ApiResponse(responseCode = "404", description = "Order not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Not Found", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Order not found: ORD-00000000\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @GetMapping("/{reference}")
    public ResponseEntity<OrderResponse> getOrder(@Parameter(description = "Order reference returned when the order was placed.", example = "ORD-7A3F9C21") @PathVariable String reference) {
        log.info("GET /api/orders/{}", reference);
        return ResponseEntity.ok(orderService.findByReference(reference));
    }

    @Operation(summary = "List a customer's orders", description = "Returns every order placed by the customer.")
    @ApiResponse(responseCode = "200", description = "Orders for the customer")
    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<OrderResponse>> getCustomerOrders(@Parameter(description = "Customer identifier.", example = "CUST-42") @PathVariable String customerId) {
        log.info("GET /api/orders/customer/{}", customerId);
        return ResponseEntity.ok(orderService.findByCustomer(customerId));
    }
    @Operation(summary = "Cancel an order")
    @PatchMapping("/{reference}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(
            @PathVariable String reference,
            @RequestBody(required = false) OrderActionRequest req) {
        String reason = req != null ? req.reason() : null;
        return ResponseEntity.ok(orderService.cancelOrder(reference, reason));
    }

    @Operation(summary = "Request a return")
    @PatchMapping("/{reference}/return")
    public ResponseEntity<OrderResponse> requestReturn(
            @PathVariable String reference,
            @RequestBody(required = false) OrderActionRequest req) {
        String reason = req != null ? req.reason() : null;
        return ResponseEntity.ok(orderService.requestReturn(reference, reason));
    }

    @Operation(summary = "Request an exchange")
    @PatchMapping("/{reference}/exchange")
    public ResponseEntity<OrderResponse> requestExchange(
            @PathVariable String reference,
            @RequestBody(required = false) OrderActionRequest req) {
        String reason = req != null ? req.reason() : null;
        return ResponseEntity.ok(orderService.requestExchange(reference, reason));
    }

    @Operation(summary = "Update tracking number and mark as shipped")
    @PatchMapping("/{reference}/tracking")
    public ResponseEntity<OrderResponse> updateTracking(
            @PathVariable String reference,
            @RequestParam String trackingNumber) {
        return ResponseEntity.ok(orderService.updateTrackingNumber(reference, trackingNumber));
    }

    @Operation(summary = "Create multiple orders", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk")
    public ResponseEntity<BusinessScenarioResult> bulk() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-009"));
    }

    @Operation(summary = "Checkout multiple orders", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-checkout")
    public ResponseEntity<BusinessScenarioResult> bulkCheckout() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-007"));
    }

    @Operation(summary = "Confirm multiple orders", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-confirm")
    public ResponseEntity<BusinessScenarioResult> bulkConfirm() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-016"));
    }

    @Operation(summary = "Create multi-item orders", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-multi-item")
    public ResponseEntity<BusinessScenarioResult> bulkMultiItem() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-010"));
    }

    @Operation(summary = "Cancel multiple orders", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-cancel")
    public ResponseEntity<BusinessScenarioResult> bulkCancel() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-019"));
    }

    @Operation(summary = "Process order events in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-events")
    public ResponseEntity<BusinessScenarioResult> bulkEvents() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-020"));
    }

    @Operation(summary = "Sync orders in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-sync")
    public ResponseEntity<BusinessScenarioResult> bulkSync() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-015"));
    }

    @Operation(summary = "Process refund requests in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-refund")
    public ResponseEntity<BusinessScenarioResult> bulkRefund() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-023"));
    }

    @Operation(summary = "Respond to operations alerts in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-alert-response")
    public ResponseEntity<BusinessScenarioResult> bulkAlertResponse() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-024"));
    }
}
