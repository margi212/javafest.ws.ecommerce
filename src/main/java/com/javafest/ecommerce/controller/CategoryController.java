package com.javafest.ecommerce.controller;

import com.javafest.ecommerce.dto.CategoryResponse;
import com.javafest.ecommerce.service.SellerService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final SellerService sellerService;

    public CategoryController(SellerService sellerService) {
        this.sellerService = sellerService;
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getAllCategories() {
        return ResponseEntity.ok(sellerService.findAllCategories());
    }
}
