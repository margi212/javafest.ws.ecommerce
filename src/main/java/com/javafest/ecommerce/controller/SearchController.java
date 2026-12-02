package com.javafest.ecommerce.controller;

import com.javafest.ecommerce.dto.ProductDetailResponse;
import com.javafest.ecommerce.dto.ProductSearchRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.javafest.ecommerce.workshop.business.BusinessScenarioResult;
import com.javafest.ecommerce.workshop.business.BusinessScenarioService;
import org.springframework.beans.factory.ObjectProvider;

import com.javafest.ecommerce.service.SearchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "Search", description = "Search the catalogue and get type-ahead suggestions.")
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final SearchService searchService;
    private final ObjectProvider<BusinessScenarioService> scenarios;

    public SearchController(SearchService searchService, ObjectProvider<BusinessScenarioService> scenarios) {
        this.searchService = searchService;
        this.scenarios = scenarios;
    }

    @GetMapping
    public ResponseEntity<List<ProductDetailResponse>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) BigDecimal minRating,
            @RequestParam(required = false) String sortBy) {
        ProductSearchRequest req = new ProductSearchRequest(keyword, categoryId, brandId,
            minPrice, maxPrice, minRating, sortBy);
        return ResponseEntity.ok(searchService.search(req));
    }

    @GetMapping("/suggest")
    public ResponseEntity<List<String>> suggest(@RequestParam String prefix) {
        return ResponseEntity.ok(searchService.autoSuggest(prefix));
    }

    @Operation(summary = "Search in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-search")
    public ResponseEntity<BusinessScenarioResult> bulkSearch() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-003"));
    }

    @Operation(summary = "Request suggestions in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-suggest")
    public ResponseEntity<BusinessScenarioResult> bulkSuggest() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-002"));
    }

    @Operation(summary = "Search by meaning in bulk", description = "Runs this workflow and reports the outcome.")
    @PostMapping("/bulk-semantic")
    public ResponseEntity<BusinessScenarioResult> bulkSemantic() {
        return ResponseEntity.ok(scenarios.getObject().run("INC-ECOM-022"));
    }
}
