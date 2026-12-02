package com.javafest.ecommerce.service;

import com.javafest.ecommerce.exception.ProductNotFoundException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class InventoryQueryService {

    public static final long REPLICA_LAG_MILLIS = 1500;

    private record Snapshot(int stock, long capturedAtMillis) {}

    private final JdbcTemplate jdbcTemplate;
    private final Map<Long, Snapshot> replica = new ConcurrentHashMap<>();

    public InventoryQueryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public int stockFor(Long productId) {
        long now = System.currentTimeMillis();
        Snapshot snapshot = replica.get(productId);
        if (snapshot != null && now - snapshot.capturedAtMillis() < REPLICA_LAG_MILLIS) {
            return snapshot.stock();
        }
        int stock = readPrimary(productId);
        replica.put(productId, new Snapshot(stock, now));
        return stock;
    }

    public void updateStock(Long productId, int quantity) {
        int updated = jdbcTemplate.update(
            "UPDATE product SET stock_quantity = ?, version = version + 1 WHERE id = ?", quantity, productId);
        if (updated == 0) {
            throw new ProductNotFoundException("Product not found: " + productId);
        }
    }

    public void forget(Long productId) {
        replica.remove(productId);
    }

    private int readPrimary(Long productId) {
        List<Integer> rows = jdbcTemplate.query(
            "SELECT stock_quantity FROM product WHERE id = ?", (rs, rowNum) -> rs.getInt(1), productId);
        if (rows.isEmpty()) {
            throw new ProductNotFoundException("Product not found: " + productId);
        }
        return rows.get(0);
    }
}
