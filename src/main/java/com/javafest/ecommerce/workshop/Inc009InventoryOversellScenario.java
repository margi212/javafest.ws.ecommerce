package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.ai.OrderAgent;
import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.OrderResponse;
import com.javafest.ecommerce.exception.InsufficientStockException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

@Component
public class Inc009InventoryOversellScenario extends MeasuredScenario {

    private static final int INITIAL_STOCK = 15;
    private static final int ORDERS = 40;

    private final OrderAgent orderAgent;
    private final WorkshopFixtures fixtures;

    public Inc009InventoryOversellScenario(OrderAgent orderAgent, WorkshopFixtures fixtures) {
        this.orderAgent = orderAgent;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-009";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        Product product = fixtures.createProduct("STOCK", runId, 1, new BigDecimal("999.00"), INITIAL_STOCK);
        Queue<String> accepted = new ConcurrentLinkedQueue<>();
        try {
            LoadResult load = loadRunner.run(ORDERS, ORDERS, Duration.ofSeconds(15), index -> {
                try {
                    OrderResponse response = orderAgent.reserve("WS-CUST-" + runId + "-" + index, product.getId(), 1);
                    accepted.add(response.orderReference());
                    return 201;
                } catch (InsufficientStockException e) {
                    return 409;
                }
            });
            remember(Map.of("finalStock", fixtures.stockOf(product.getId()), "ordersAccepted", accepted.size()));
            return load;
        } finally {
            fixtures.removeOrders(accepted);
            fixtures.removeProducts(List.of(product.getId()));
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        int finalStock = intOf(measured, "finalStock");
        int accepted = intOf(measured, "ordersAccepted");
        int unitsSold = INITIAL_STOCK - finalStock;
        int expectedUnitsSold = Math.min(INITIAL_STOCK, load.completed());
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("initialStock", INITIAL_STOCK);
        evidence.put("ordersSubmitted", load.completed());
        evidence.put("ordersAccepted", accepted);
        evidence.put("ordersRejectedSoldOut", count(load.statusCodes(), 409));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("finalStock", finalStock);
        evidence.put("unitsSold", unitsSold);
        evidence.put("expectedUnitsSold", expectedUnitsSold);
        evidence.put("lostSales", expectedUnitsSold - unitsSold);
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        boolean reproduced = intOf(evidence, "serverErrors") > 0
                || intOf(evidence, "lostSales") != 0
                || intOf(evidence, "unitsSold") != intOf(evidence, "ordersAccepted")
                || intOf(evidence, "finalStock") < 0;
        return reproduced ? WorkshopVerdict.INCIDENT_REPRODUCED : WorkshopVerdict.RESOLVED;
    }
}
