package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.CartRequest;
import com.javafest.ecommerce.dto.CartResponse;
import com.javafest.ecommerce.service.CartService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class Inc006RepeatedCouponTotalScenario extends MeasuredScenario {

    private static final BigDecimal UNIT_PRICE = new BigDecimal("10000.00");
    private static final BigDecimal LARGEST_SINGLE_COUPON_RATE = new BigDecimal("0.40");
    private static final int COUPON_CALLS = 15;

    private final CartService cartService;
    private final WorkshopFixtures fixtures;

    public Inc006RepeatedCouponTotalScenario(CartService cartService, WorkshopFixtures fixtures) {
        this.cartService = cartService;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-006";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        String session = "WS-SESS-" + runId;
        Product product = fixtures.createProduct("COUPON", runId, 1, UNIT_PRICE, 10);
        try {
            CartResponse created = cartService.createOrUpdateCart(new CartRequest(
                    session,
                    "WS-CUST-" + runId,
                    List.of(new CartRequest.CartItemRequest(product.getId(), 1)),
                    null));
            LoadResult load = loadRunner.run(COUPON_CALLS, 1, Duration.ofSeconds(15), index -> {
                cartService.applyFlashSaleCoupon(session, "FLASH40", true);
                return 200;
            });
            CartResponse finalCart = fixtures.onFreshThread(() -> cartService.getCart(session));
            remember(Map.of(
                    "initialTotal", created.totalAmount(),
                    "finalTotal", finalCart.totalAmount(),
                    "recordedDiscountRate", finalCart.appliedDiscountRate()));
            return load;
        } finally {
            cartService.deleteCart(session);
            fixtures.removeProducts(List.of(product.getId()));
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        BigDecimal initial = decimalOf(measured, "initialTotal");
        BigDecimal finalTotal = decimalOf(measured, "finalTotal");
        BigDecimal bestSingle = initial.multiply(BigDecimal.ONE.subtract(LARGEST_SINGLE_COUPON_RATE))
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal percentOfInitial = initial.signum() == 0
                ? BigDecimal.ZERO
                : finalTotal.multiply(BigDecimal.valueOf(100)).divide(initial, 2, RoundingMode.HALF_UP);
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("couponCalls", load.completed());
        evidence.put("initialTotal", initial);
        evidence.put("finalTotal", finalTotal.setScale(2, RoundingMode.HALF_UP));
        evidence.put("finalTotalPercentOfInitial", percentOfInitial);
        evidence.put("bestSingleCouponTotal", bestSingle);
        evidence.put("recordedDiscountRate", decimalOf(measured, "recordedDiscountRate"));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        BigDecimal initial = decimalOf(evidence, "initialTotal");
        if (initial.signum() == 0 || load.completed() == 0) {
            throw new IllegalStateException("No coupon request completed during the run");
        }
        BigDecimal finalTotal = decimalOf(evidence, "finalTotal");
        BigDecimal bestSingle = decimalOf(evidence, "bestSingleCouponTotal");
        return finalTotal.compareTo(bestSingle) < 0
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }

    private static BigDecimal decimalOf(Map<String, Object> values, String key) {
        Object value = values.get(key);
        return value instanceof BigDecimal decimal ? decimal : BigDecimal.ZERO;
    }
}
