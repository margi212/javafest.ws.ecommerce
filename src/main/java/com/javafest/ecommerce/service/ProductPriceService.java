package com.javafest.ecommerce.service;

import com.javafest.ecommerce.exception.ProductNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@Slf4j
public class ProductPriceService {

    public record PriceSnapshot(BigDecimal price, long version) {}

    private final JdbcTemplate jdbcTemplate;

    public ProductPriceService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public PriceSnapshot snapshot(Long productId) {
        List<PriceSnapshot> rows = jdbcTemplate.query(
            "SELECT price, version FROM product WHERE id = ?",
            (rs, rowNum) -> new PriceSnapshot(
                rs.getBigDecimal("price").setScale(2, RoundingMode.HALF_UP), rs.getLong("version")),
            productId);
        if (rows.isEmpty()) {
            throw new ProductNotFoundException("Product not found: " + productId);
        }
        return rows.get(0);
    }

    @Transactional
    public PriceSnapshot updatePrice(Long productId, BigDecimal newPrice, long expectedVersion) {
        BigDecimal scaled = newPrice.setScale(2, RoundingMode.HALF_UP);
        int updated = jdbcTemplate.update(
            "UPDATE product SET price = ?, version = version + 1, updated_at = CURRENT_TIMESTAMP WHERE id = ?",
            scaled, productId);
        if (updated == 0) {
            throw new ProductNotFoundException("Product not found: " + productId);
        }
        log.info("Price of product {} set to {}", productId, scaled);
        return snapshot(productId);
    }
}
