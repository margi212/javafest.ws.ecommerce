package com.javafest.ecommerce.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import com.javafest.ecommerce.dto.ProductResponse;
import com.javafest.ecommerce.service.ProductService;
import lombok.extern.slf4j.Slf4j;
import com.javafest.ecommerce.workshop.business.BusinessScenarioResult;
import com.javafest.ecommerce.workshop.business.BusinessScenarioService;
import org.springframework.beans.factory.ObjectProvider;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Products", description = "Browse the catalogue and adjust stock.")
@RestController
@RequestMapping("/api/products")
@Slf4j
public class ProductController {

    private final ProductService productService;
    private final ObjectProvider<BusinessScenarioService> scenarios;

    public ProductController(ProductService productService, ObjectProvider<BusinessScenarioService> scenarios) {
        this.productService = productService;
        this.scenarios = scenarios;
    }

    @Operation(summary = "List products", description = "Returns the 15 seeded catalogue products.")
    @ApiResponse(responseCode = "200", description = "All products")
    @GetMapping
    public ResponseEntity<List<ProductResponse>> listAll() {
        log.info("GET /api/products");
        return ResponseEntity.ok(productService.findAll());
    }

    @Operation(summary = "Get a product", description = "Returns one product by id.")
    @ApiResponse(responseCode = "200", description = "Product found")
    @ApiResponse(responseCode = "404", description = "Product not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Not Found", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Product not found: 999\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getById(@Parameter(description = "Product identifier.", example = "10") @PathVariable Long id) {
        log.info("GET /api/products/{}", id);
        return ResponseEntity.ok(productService.findById(id));
    }

    @Operation(summary = "Set stock level", description = "Overwrites the stock quantity of a product.")
    @ApiResponse(responseCode = "204", description = "Stock updated")
    @ApiResponse(responseCode = "404", description = "Product not found", content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class), examples = @ExampleObject(name = "Not Found", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/not-found\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"Product not found: 999\",\"timestamp\":\"2025-01-15T09:30:00Z\"}")))
    @PutMapping("/{id}/stock")
    public ResponseEntity<Void> updateStock(@Parameter(description = "Product identifier.", example = "10") @PathVariable Long id,
                                            @Parameter(description = "New stock level in units.", example = "20") @RequestParam int quantity) {
        log.info("PUT /api/products/{}/stock?quantity={}", id, quantity);
        productService.updateStock(id, quantity);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Browse catalogue in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-browse")
    public ResponseEntity<BusinessScenarioResult> bulkBrowse() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-001"));
    }

    @Operation(summary = "Run stock sync check", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/stock-sync-check")
    public ResponseEntity<BusinessScenarioResult> stockSyncCheck() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-005"));
    }

    @Operation(summary = "Look up products in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-lookup")
    public ResponseEntity<BusinessScenarioResult> bulkLookup() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-004"));
    }

    @Operation(summary = "Update product prices in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-price-update")
    public ResponseEntity<BusinessScenarioResult> bulkPriceUpdate() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-008"));
    }

    @Operation(summary = "Check product stock in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-stock-check")
    public ResponseEntity<BusinessScenarioResult> bulkStockCheck() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-011"));
    }

    @Operation(summary = "Answer product questions in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-assist")
    public ResponseEntity<BusinessScenarioResult> bulkAssist() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-021"));
    }
}
