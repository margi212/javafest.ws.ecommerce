package com.javafest.ecommerce.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.javafest.ecommerce.dto.PaymentRequest;
import com.javafest.ecommerce.dto.PaymentResponse;
import com.javafest.ecommerce.service.PaymentService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import com.javafest.ecommerce.workshop.business.BusinessScenarioResult;
import com.javafest.ecommerce.workshop.business.BusinessScenarioService;
import org.springframework.beans.factory.ObjectProvider;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Payments", description = "Capture payments for orders.")
@RestController
@RequestMapping("/api/payments")
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;
    private final ObjectProvider<BusinessScenarioService> scenarios;

    public PaymentController(PaymentService paymentService, ObjectProvider<BusinessScenarioService> scenarios) {
        this.paymentService = paymentService;
        this.scenarios = scenarios;
    }

    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", examples = {@ExampleObject(name = "capture", summary = "Capture INR 5099.97 for an order", value = "{\"orderReference\":\"ORD-7A3F9C21\",\"amount\":5099.97,\"currency\":\"INR\",\"idempotencyKey\":\"IDEM-ORD-7A3F9C21-1\"}")}))
    @Operation(summary = "Capture a payment", description = "Captures a payment for an order. Reusing an idempotencyKey must return the original payment.")
    @ApiResponse(responseCode = "201", description = "Payment captured")
    @PostMapping
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody PaymentRequest request) {
        log.info("POST /api/payments for order={} key={}", request.orderReference(), request.idempotencyKey());
        PaymentResponse response = paymentService.processPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @Operation(summary = "List payments for an order", description = "Returns every payment recorded for the order.")
    @ApiResponse(responseCode = "200", description = "Payments for the order")
    @GetMapping("/order/{orderReference}")
    public ResponseEntity<List<PaymentResponse>> getByOrderReference(@Parameter(description = "Order whose payments are listed.", example = "ORD-7A3F9C21") @PathVariable String orderReference) {
        log.info("GET /api/payments/order/{}", orderReference);
        return ResponseEntity.ok(paymentService.findByOrderReference(orderReference));
    }

    @Operation(summary = "Capture payments in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-capture")
    public ResponseEntity<BusinessScenarioResult> bulkCapture() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-014"));
    }

    @Operation(summary = "Settle payments in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-settle")
    public ResponseEntity<BusinessScenarioResult> bulkSettle() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-013"));
    }

    @Operation(summary = "Authorise payments in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-authorise")
    public ResponseEntity<BusinessScenarioResult> bulkAuthorise() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-017"));
    }

    @Operation(summary = "Recapture payments in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-recapture")
    public ResponseEntity<BusinessScenarioResult> bulkRecapture() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-018"));
    }

    @Operation(summary = "Review failed checkouts in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-failure-review")
    public ResponseEntity<BusinessScenarioResult> bulkFailureReview() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-025"));
    }
}
