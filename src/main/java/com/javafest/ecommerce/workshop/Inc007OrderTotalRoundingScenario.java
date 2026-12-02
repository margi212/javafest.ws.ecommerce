package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.OrderRequest;
import com.javafest.ecommerce.dto.OrderResponse;
import com.javafest.ecommerce.service.OrderService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

@Component
public class Inc007OrderTotalRoundingScenario extends MeasuredScenario {

    private static final BigDecimal UNIT_PRICE = new BigDecimal("1234.57");
    private static final int QUANTITY = 3;
    private static final BigDecimal CHECKOUT_FACTOR = new BigDecimal("0.85");
    private static final int ORDERS = 40;

    private final OrderService orderService;
    private final WorkshopFixtures fixtures;

    public Inc007OrderTotalRoundingScenario(OrderService orderService, WorkshopFixtures fixtures) {
        this.orderService = orderService;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-007";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        Product product = fixtures.createProduct("TOTAL", runId, 1, UNIT_PRICE, ORDERS * QUANTITY + 10);
        Queue<OrderResponse> placed = new ConcurrentLinkedQueue<>();
        try {
            LoadResult load = loadRunner.run(ORDERS, 1, Duration.ofSeconds(15), index -> {
                OrderResponse response = orderService.placeOrder(new OrderRequest(
                        "WS-CUST-" + runId + "-" + index,
                        List.of(new OrderRequest.OrderItemRequest(product.getId(), QUANTITY))));
                placed.add(response);
                return 201;
            });
            BigDecimal expected = expectedTotal();
            int mismatched = 0;
            BigDecimal drift = BigDecimal.ZERO;
            BigDecimal sample = expected;
            for (OrderResponse response : placed) {
                BigDecimal actual = response.totalAmount();
                if (actual.compareTo(expected) != 0) {
                    mismatched++;
                    sample = actual;
                }
                drift = drift.add(actual.subtract(expected));
            }
            remember(Map.of(
                    "ordersChecked", placed.size(),
                    "ordersMismatched", mismatched,
                    "totalDrift", drift,
                    "sampleObservedTotal", sample));
            return load;
        } finally {
            fixtures.removeOrders(placed.stream().map(OrderResponse::orderReference).toList());
            fixtures.removeProducts(List.of(product.getId()));
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("ordersChecked", intOf(measured, "ordersChecked"));
        evidence.put("ordersMismatched", intOf(measured, "ordersMismatched"));
        evidence.put("expectedOrderTotal", expectedTotal());
        evidence.put("sampleObservedTotal", measured.getOrDefault("sampleObservedTotal", BigDecimal.ZERO));
        evidence.put("totalDrift", measured.getOrDefault("totalDrift", BigDecimal.ZERO));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (intOf(evidence, "ordersChecked") == 0) {
            throw new IllegalStateException("No order completed during the run");
        }
        return intOf(evidence, "ordersMismatched") > 0
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }

    private static BigDecimal expectedTotal() {
        return UNIT_PRICE.multiply(BigDecimal.valueOf(QUANTITY))
                .multiply(CHECKOUT_FACTOR)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
