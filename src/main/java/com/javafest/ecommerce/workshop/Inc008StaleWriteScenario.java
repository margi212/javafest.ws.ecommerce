package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.service.ProductPriceService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class Inc008StaleWriteScenario extends MeasuredScenario {

    private static final int ROUNDS = 10;
    private static final int NODES = 2;

    private final ProductPriceService priceService;
    private final WorkshopFixtures fixtures;

    public Inc008StaleWriteScenario(ProductPriceService priceService, WorkshopFixtures fixtures) {
        this.priceService = priceService;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-008";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        Product product = fixtures.createProduct("PRC", runId, 1, new BigDecimal("100.00"), 10);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        AtomicInteger lost = new AtomicInteger();
        try {
            LoadResult load = loadRunner.run(ROUNDS, 1, Duration.ofSeconds(15), round -> {
                AtomicInteger acceptedInRound = new AtomicInteger();
                runNodes(NODES, (node, barrier) -> {
                    ProductPriceService.PriceSnapshot seen = priceService.snapshot(product.getId());
                    awaitPeers(barrier);
                    BigDecimal target = BigDecimal.valueOf(200 + round * 10 + node).setScale(2);
                    try {
                        priceService.updatePrice(product.getId(), target, seen.version());
                        acceptedInRound.incrementAndGet();
                        accepted.incrementAndGet();
                    } catch (Exception e) {
                        rejected.incrementAndGet();
                    }
                });
                lost.addAndGet(Math.max(0, acceptedInRound.get() - 1));
                return 200;
            });
            remember(Map.of(
                    "writesAccepted", accepted.get(),
                    "writesRejected", rejected.get(),
                    "lostUpdates", lost.get()));
            return load;
        } finally {
            fixtures.removeProducts(List.of(product.getId()));
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("nodes", NODES);
        evidence.put("rounds", load.completed());
        evidence.put("writeAttempts", load.completed() * NODES);
        evidence.put("writesAccepted", intOf(measured, "writesAccepted"));
        evidence.put("writesRejected", intOf(measured, "writesRejected"));
        evidence.put("lostUpdates", intOf(measured, "lostUpdates"));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (load.completed() == 0 || intOf(evidence, "writesAccepted") == 0) {
            throw new IllegalStateException("No price write was accepted during the run");
        }
        return intOf(evidence, "lostUpdates") > 0
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }
}
