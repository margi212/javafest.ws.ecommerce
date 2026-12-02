package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.CartRequest;
import com.javafest.ecommerce.service.CartService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

@Component
@Slf4j
public class Inc012CartCouponFailureScenario extends MeasuredScenario {

    private static final int CARTS = 4;
    private static final ReentrantLock FIXTURE_LOCK = new ReentrantLock();

    private final CartService cartService;
    private final WorkshopFixtures fixtures;
    private final JdbcTemplate jdbcTemplate;

    public Inc012CartCouponFailureScenario(CartService cartService,
                                           WorkshopFixtures fixtures,
                                           JdbcTemplate jdbcTemplate) {
        this.cartService = cartService;
        this.fixtures = fixtures;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-012";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        String prefix = "WS-SESS-" + runId + "-";
        List<String> sessions = new ArrayList<>();
        Product product = null;
        FIXTURE_LOCK.lock();
        try {
            product = fixtures.createProduct("CART", runId, 1, new BigDecimal("100.00"), 10);
            for (int i = 0; i < CARTS; i++) {
                String session = prefix + i;
                sessions.add(session);
                cartService.createOrUpdateCart(new CartRequest(
                        session,
                        "WS-CUST-" + runId,
                        List.of(new CartRequest.CartItemRequest(product.getId(), 1)),
                        null));
            }
            jdbcTemplate.execute("ALTER TABLE cart ALTER COLUMN applied_discount_rate DROP NOT NULL");
            int prepared = jdbcTemplate.update(
                    "UPDATE cart SET applied_discount_rate = NULL WHERE session_id LIKE ?", prefix + "%");
            LoadResult load = loadRunner.run(CARTS, 1, Duration.ofSeconds(15), index -> {
                cartService.applyFlashSaleCoupon(sessions.get(index), "SAVE10", false);
                return 200;
            });
            remember(Map.of("cartsWithMissingRate", prepared));
            return load;
        } finally {
            try {
                sessions.forEach(cartService::deleteCart);
                jdbcTemplate.execute("ALTER TABLE cart ALTER COLUMN applied_discount_rate SET NOT NULL");
            } catch (DataAccessException e) {
                log.warn("Workshop cart fixture cleanup incomplete: {}", e.getMessage());
            } finally {
                if (product != null) {
                    fixtures.removeProducts(List.of(product.getId()));
                }
                FIXTURE_LOCK.unlock();
            }
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("cartsWithMissingRate", intOf(measured, "cartsWithMissingRate"));
        evidence.put("couponRequests", load.completed());
        evidence.put("requestsFailed", serverErrors(load.statusCodes()));
        evidence.put("requestsSucceeded", count(load.statusCodes(), 200));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (intOf(evidence, "cartsWithMissingRate") == 0) {
            throw new IllegalStateException("No cart fixture was prepared for the run");
        }
        return intOf(evidence, "requestsFailed") > 0
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }
}
