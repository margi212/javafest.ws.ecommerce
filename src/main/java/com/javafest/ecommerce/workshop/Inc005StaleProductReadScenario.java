package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.service.ProductService;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class Inc005StaleProductReadScenario extends MeasuredScenario {

    private static final int PRODUCTS = 6;
    private static final String LAG_METRIC = "kafka.consumer.fetch.manager.records.lag";

    private final ProductService productService;
    private final WorkshopFixtures fixtures;
    private final CacheManager cacheManager;
    private final MeterRegistry meterRegistry;

    public Inc005StaleProductReadScenario(ProductService productService,
                                          WorkshopFixtures fixtures,
                                          CacheManager cacheManager,
                                          MeterRegistry meterRegistry) {
        this.productService = productService;
        this.fixtures = fixtures;
        this.cacheManager = cacheManager;
        this.meterRegistry = meterRegistry;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-005";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        List<Product> products = new ArrayList<>();
        for (int i = 0; i < PRODUCTS; i++) {
            products.add(fixtures.createProduct("CACHE", runId, i, new BigDecimal("250.00"), 100));
        }
        AtomicInteger fresh = new AtomicInteger();
        AtomicInteger stale = new AtomicInteger();
        try {
            LoadResult load = loadRunner.run(PRODUCTS, 3, Duration.ofSeconds(15), index -> {
                Long id = products.get(index).getId();
                int updated = 900 + index;
                productService.findById(id);
                productService.updateStock(id, updated);
                int observed = productService.findById(id).stockQuantity();
                if (observed == updated) {
                    fresh.incrementAndGet();
                } else {
                    stale.incrementAndGet();
                }
                return 200;
            });
            remember(Map.of("freshReads", fresh.get(), "staleReads", stale.get()));
            return load;
        } finally {
            release(products);
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Gauge lag = meterRegistry.find(LAG_METRIC).tag("topic", "order-events").gauge();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("readsChecked", intOf(measured, "freshReads") + intOf(measured, "staleReads"));
        evidence.put("freshReads", intOf(measured, "freshReads"));
        evidence.put("staleReads", intOf(measured, "staleReads"));
        evidence.put("consumerLagGauge", lag == null ? 0L : (long) lag.value());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        return intOf(evidence, "staleReads") > 0
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }

    private void release(List<Product> products) {
        Cache cache = cacheManager.getCache("products");
        for (Product product : products) {
            if (cache != null) {
                cache.evict(product.getId());
            }
            meterRegistry.find("ecommerce.inventory.level").tag("sku", product.getSku()).gauges()
                    .forEach(meterRegistry::remove);
        }
        fixtures.removeProducts(products.stream().map(Product::getId).toList());
    }
}
