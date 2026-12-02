package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.service.InventoryQueryService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class Inc011StaleReadScenario extends MeasuredScenario {

    private static final int PROBES = 8;
    private static final int INITIAL_STOCK = 100;
    private static final long LAG_PROBE_LIMIT_MILLIS = 4000;

    private final InventoryQueryService inventoryService;
    private final WorkshopFixtures fixtures;

    public Inc011StaleReadScenario(InventoryQueryService inventoryService, WorkshopFixtures fixtures) {
        this.inventoryService = inventoryService;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-011";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        List<Product> products = new ArrayList<>();
        for (int i = 0; i < PROBES + 1; i++) {
            products.add(fixtures.createProduct("INV", runId, i + 1, new BigDecimal("10.00"), INITIAL_STOCK));
        }
        AtomicInteger stale = new AtomicInteger();
        AtomicInteger fresh = new AtomicInteger();
        try {
            LoadResult load = loadRunner.run(PROBES, 2, Duration.ofSeconds(10), index -> {
                Long id = products.get(index).getId();
                inventoryService.stockFor(id);
                int written = INITIAL_STOCK + 1 + index;
                inventoryService.updateStock(id, written);
                if (inventoryService.stockFor(id) == written) {
                    fresh.incrementAndGet();
                } else {
                    stale.incrementAndGet();
                }
                return 200;
            });
            remember(Map.of(
                    "freshReads", fresh.get(),
                    "staleReads", stale.get(),
                    "replicaLagMillis", observedLag(products.get(PROBES).getId())));
            return load;
        } finally {
            products.forEach(product -> inventoryService.forget(product.getId()));
            fixtures.removeProducts(products.stream().map(Product::getId).toList());
        }
    }

    private long observedLag(Long productId) {
        int written = INITIAL_STOCK + 500;
        inventoryService.stockFor(productId);
        inventoryService.updateStock(productId, written);
        long begin = System.nanoTime();
        while (inventoryService.stockFor(productId) != written) {
            long waited = (System.nanoTime() - begin) / 1_000_000;
            if (waited >= LAG_PROBE_LIMIT_MILLIS) {
                return waited;
            }
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return waited;
            }
        }
        return (System.nanoTime() - begin) / 1_000_000;
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("readsChecked", load.completed());
        evidence.put("freshReads", intOf(measured, "freshReads"));
        evidence.put("staleReads", intOf(measured, "staleReads"));
        evidence.put("replicaLagMillis", longOf(measured, "replicaLagMillis"));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (intOf(evidence, "readsChecked") == 0) {
            throw new IllegalStateException("No read was checked during the run");
        }
        return intOf(evidence, "staleReads") > 0
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }
}
