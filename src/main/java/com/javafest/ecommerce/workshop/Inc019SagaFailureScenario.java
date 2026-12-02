package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.OrderRequest;
import com.javafest.ecommerce.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

@Component
@Slf4j
public class Inc019SagaFailureScenario extends MeasuredScenario {

    private static final int ORDERS = 3;
    private static final int STOCK = 10;

    private final OrderService orderService;
    private final WorkshopFixtures fixtures;

    public Inc019SagaFailureScenario(OrderService orderService, WorkshopFixtures fixtures) {
        this.orderService = orderService;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-019";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        Product product = fixtures.createProduct("SAGA", runId, 1, new BigDecimal("250.00"), STOCK);
        Queue<String> placed = new ConcurrentLinkedQueue<>();
        try {
            LoadResult load = loadRunner.run(ORDERS, 1, Duration.ofSeconds(25), index -> {
                String custId = "WS-CUST-SAGA-" + runId + "-" + index;
                var resp = orderService.placeOrder(new OrderRequest(custId,
                    List.of(new OrderRequest.OrderItemRequest(product.getId(), 1))));
                placed.add(resp.orderReference());
                return 201;
            });
            int stockAfterOrders = fixtures.stockOf(product.getId());
            for (String ref : placed) {
                try {
                    fixtures.onFreshThread(() -> {
                        orderService.cancelOrder(ref, "WS-cancel");
                        return null;
                    });
                } catch (Exception e) {
                    log.warn("Workshop 011 cancel failed for {}: {}", ref, e.getMessage());
                }
            }
            int stockAfterCancels = fixtures.onFreshThread(() -> fixtures.stockOf(product.getId()));
            int stockRestored = stockAfterCancels - stockAfterOrders;
            remember(Map.of(
                "ordersPlaced", placed.size(),
                "stockBefore", STOCK,
                "stockAfterOrders", stockAfterOrders,
                "stockAfterCancels", stockAfterCancels,
                "stockRestored", stockRestored
            ));
            return load;
        } finally {
            fixtures.removeOrders(placed);
            fixtures.removeProducts(List.of(product.getId()));
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        int placed = intOf(measured, "ordersPlaced");
        int stockAfterCancels = intOf(measured, "stockAfterCancels");
        int stockRestored = intOf(measured, "stockRestored");
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("ordersPlaced", placed);
        evidence.put("stockBefore", STOCK);
        evidence.put("ordersAttempted", ORDERS);
        evidence.put("stockAfterOrders", intOf(measured, "stockAfterOrders"));
        evidence.put("stockAfterCancels", stockAfterCancels);
        evidence.put("expectedStockAfterCancels", STOCK);
        evidence.put("stockRestored", stockRestored);
        evidence.put("stockNotRestored", Math.max(0, placed - stockRestored));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        int stockAfterCancels = intOf(evidence, "stockAfterCancels");
        int placed = intOf(evidence, "ordersPlaced");
        boolean reproduced = placed > 0 && stockAfterCancels < STOCK;
        return reproduced ? WorkshopVerdict.INCIDENT_REPRODUCED : WorkshopVerdict.RESOLVED;
    }
}
