package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.repository.OrderRepository;
import com.javafest.ecommerce.repository.PaymentRepository;
import com.javafest.ecommerce.repository.ProductRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

@Component
@Slf4j
public class WorkshopFixtures {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final JdbcTemplate jdbcTemplate;

    public WorkshopFixtures(ProductRepository productRepository,
                            OrderRepository orderRepository,
                            PaymentRepository paymentRepository,
                            JdbcTemplate jdbcTemplate) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    public String newRunId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }

    public Product createProduct(String tag, String runId, int ordinal, BigDecimal price, int stock) {
        Product product = new Product();
        product.setSku("WS-" + tag + "-" + runId + "-" + ordinal);
        product.setName("Workshop fixture " + tag);
        product.setPrice(price);
        product.setStockQuantity(stock);
        return productRepository.save(product);
    }

    public <T> T onFreshThread(Supplier<T> reader) {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<T> future = executor.submit(MdcContext.callable(reader::get));
            return future.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while reading workshop fixture state", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Could not read workshop fixture state", e);
        }
    }

    public int stockOf(Long productId) {
        Integer stock = jdbcTemplate.queryForObject(
                "SELECT stock_quantity FROM product WHERE id = ?", Integer.class, productId);
        return stock == null ? 0 : stock;
    }

    public void removeOrders(Collection<String> orderReferences) {
        for (String reference : orderReferences) {
            try {
                orderRepository.findByOrderReference(reference)
                        .ifPresent(order -> orderRepository.deleteById(order.getId()));
            } catch (RuntimeException e) {
                log.warn("Workshop fixture cleanup skipped for order {}: {}", reference, e.getMessage());
            }
        }
    }

    public void removeProducts(Collection<Long> productIds) {
        for (Long productId : productIds) {
            try {
                jdbcTemplate.update("DELETE FROM product WHERE id = ?", productId);
            } catch (RuntimeException e) {
                log.warn("Workshop fixture cleanup skipped for product {}: {}", productId, e.getMessage());
            }
        }
    }

    public void removePayments(String idempotencyKey) {
        try {
            paymentRepository.deleteAll(paymentRepository.findByIdempotencyKey(idempotencyKey));
        } catch (RuntimeException e) {
            log.warn("Workshop fixture cleanup skipped for payments {}: {}", idempotencyKey, e.getMessage());
        }
    }
}
