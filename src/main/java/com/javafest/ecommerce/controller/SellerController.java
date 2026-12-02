package com.javafest.ecommerce.controller;

import com.javafest.ecommerce.dto.CreateProductRequest;
import com.javafest.ecommerce.dto.ProductDetailResponse;
import com.javafest.ecommerce.dto.SellerRegistrationRequest;
import com.javafest.ecommerce.dto.SellerResponse;
import com.javafest.ecommerce.service.SellerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sellers")
public class SellerController {

    private final SellerService sellerService;

    public SellerController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @PostMapping("/register")
    public ResponseEntity<SellerResponse> registerSeller(@RequestBody SellerRegistrationRequest req) {
        return ResponseEntity.ok(sellerService.registerSeller(req));
    }

    @GetMapping
    public ResponseEntity<List<SellerResponse>> getAllSellers() {
        return ResponseEntity.ok(sellerService.findAll());
    }

    @PostMapping("/{sellerId}/products")
    public ResponseEntity<ProductDetailResponse> createProduct(
            @PathVariable Long sellerId,
            @RequestBody CreateProductRequest req) {
        return ResponseEntity.ok(sellerService.createProduct(req));
    }

    @PutMapping("/{sellerId}/products/{productId}")
    public ResponseEntity<ProductDetailResponse> updateProduct(
            @PathVariable Long sellerId,
            @PathVariable Long productId,
            @RequestBody CreateProductRequest req) {
        return ResponseEntity.ok(sellerService.updateProduct(productId, req));
    }

    @DeleteMapping("/{sellerId}/products/{productId}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long sellerId,
                                              @PathVariable Long productId) {
        sellerService.deleteProduct(productId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{sellerId}/products/{productId}/stock")
    public ResponseEntity<Void> updateStock(@PathVariable Long sellerId,
                                            @PathVariable Long productId,
                                            @RequestParam int quantity) {
        sellerService.updateStock(productId, quantity);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{sellerId}/inventory/low-stock")
    public ResponseEntity<List<ProductDetailResponse>> getLowStock(
            @PathVariable Long sellerId,
            @RequestParam(defaultValue = "10") int threshold) {
        return ResponseEntity.ok(sellerService.getLowStockProducts(threshold));
    }
}
