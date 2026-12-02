package com.javafest.ecommerce.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import com.javafest.ecommerce.dto.TaxCalculationRequest;
import com.javafest.ecommerce.dto.TaxCalculationResponse;
import com.javafest.ecommerce.service.TaxCalculationService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Tax", description = "Tax calculation by jurisdiction.")
@RestController
@RequestMapping("/api/taxes")
@Slf4j
public class TaxController {

    private final TaxCalculationService taxCalculationService;

    public TaxController(TaxCalculationService taxCalculationService) {
        this.taxCalculationService = taxCalculationService;
    }

    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(mediaType = "application/json", examples = {@ExampleObject(name = "gst18", summary = "GST 18 percent on 100.00", value = "{\"netAmount\":100.00,\"jurisdiction\":\"GST_18\",\"isTaxExemptCustomer\":false}"), @ExampleObject(name = "gst5", summary = "GST 5 percent on 100.00", value = "{\"netAmount\":100.00,\"jurisdiction\":\"GST_5\",\"isTaxExemptCustomer\":false}"), @ExampleObject(name = "exempt", summary = "Tax-exempt customer", value = "{\"netAmount\":100.00,\"jurisdiction\":\"GST_28\",\"isTaxExemptCustomer\":true}")}))
    @Operation(summary = "Calculate tax", description = "Calculates tax and gross amount for a net amount in a jurisdiction.")
    @ApiResponse(responseCode = "200", description = "Tax calculated")
    @ApiResponse(responseCode = "400", description = "Validation failed", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Validation Failed", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/validation\",\"title\":\"Validation Failed\",\"status\":400,\"detail\":\"must not be null\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @PostMapping("/calculate")
    public ResponseEntity<TaxCalculationResponse> calculateTax(@Valid @RequestBody TaxCalculationRequest request) {
        log.info("POST /api/taxes/calculate amount={} jurisdiction={}",
            request.netAmount(), request.jurisdiction());
        return ResponseEntity.ok(taxCalculationService.calculateTax(request));
    }
}
