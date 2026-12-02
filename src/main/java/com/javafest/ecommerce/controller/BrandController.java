package com.javafest.ecommerce.controller;

import com.javafest.ecommerce.dto.BrandResponse;
import com.javafest.ecommerce.service.SellerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/brands")
public class BrandController {

    private final SellerService sellerService;

    public BrandController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @GetMapping
    public ResponseEntity<List<BrandResponse>> getAllBrands() {
        return ResponseEntity.ok(sellerService.findAllBrands());
    }
}
