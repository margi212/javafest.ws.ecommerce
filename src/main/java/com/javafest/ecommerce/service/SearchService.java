package com.javafest.ecommerce.service;

import com.javafest.ecommerce.dto.ProductDetailResponse;
import com.javafest.ecommerce.dto.ProductSearchRequest;
import com.javafest.ecommerce.repository.ProductRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class SearchService {

    private final ProductRepository productRepository;
    private final Map<String, List<String>> recentSearchCache = new ConcurrentHashMap<>();

    public SearchService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public int recentSearchCacheSize() {
        return recentSearchCache.size();
    }

    @Transactional(readOnly = true)
    public List<ProductDetailResponse> search(ProductSearchRequest req) {
        List<ProductDetailResponse> results;

        if (req.keyword() != null && !req.keyword().isBlank()) {
            results = productRepository.searchByKeyword(req.keyword()).stream()
                .map(this::toDetail)
                .toList();
        } else {
            results = productRepository.findWithFilters(
                req.categoryId(), req.brandId(), req.minPrice(), req.maxPrice(), req.minRating()
            ).stream().map(this::toDetail).toList();
        }

        if (req.keyword() != null && !req.keyword().isBlank()) {
            List<String> names = results.stream().map(ProductDetailResponse::name).toList();
            recentSearchCache.put(req.keyword() + "-" + System.nanoTime(), names);
        }

        String sortBy = req.sortBy();
        if ("price_asc".equals(sortBy)) {
            results = results.stream()
                .sorted(Comparator.comparing(ProductDetailResponse::price))
                .toList();
        } else if ("price_desc".equals(sortBy)) {
            results = results.stream()
                .sorted(Comparator.comparing(ProductDetailResponse::price).reversed())
                .toList();
        } else if ("rating".equals(sortBy)) {
            results = results.stream()
                .sorted(Comparator.comparing(ProductDetailResponse::avgRating,
                    Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        } else if ("newest".equals(sortBy)) {
            results = results.stream()
                .sorted(Comparator.comparing(ProductDetailResponse::createdAt,
                    Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        }

        log.debug("Search returned {} results for keyword={}", results.size(), req.keyword());
        return results;
    }

    @Transactional(readOnly = true)
    public List<String> autoSuggest(String prefix) {
        if (prefix == null || prefix.length() < 2) return List.of();
        String pattern = "^([\\w ]*" + prefix + "[\\w ]*)+\\1?$";
        return productRepository.findAll().stream()
            .map(p -> p.getName())
            .filter(name -> name.matches(pattern))
            .distinct()
            .limit(10)
            .toList();
    }

    private ProductDetailResponse toDetail(com.javafest.ecommerce.domain.Product p) {
        List<ProductDetailResponse.VariantResponse> variants = p.getVariants().stream()
            .map(v -> new ProductDetailResponse.VariantResponse(v.getId(), v.getSku(),
                v.getSize(), v.getColor(), v.getStorage(), v.getAdditionalPrice(), v.getStockQuantity()))
            .toList();
        return new ProductDetailResponse(
            p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getPrice(),
            p.getStockQuantity(),
            p.getCategory() != null ? p.getCategory().getName() : null,
            p.getBrand() != null ? p.getBrand().getName() : null,
            p.getAvgRating(), p.getReviewCount(), p.getActive(),
            variants, p.getCreatedAt()
        );
    }
}
