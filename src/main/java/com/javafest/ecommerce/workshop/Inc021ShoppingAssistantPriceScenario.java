package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.ai.CatalogAssistant;
import com.javafest.ecommerce.domain.Product;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class Inc021ShoppingAssistantPriceScenario extends MeasuredScenario {

    private static final int QUESTIONS = 24;
    private static final BigDecimal LIVE_PRICE = new BigDecimal("54999.00");
    private static final BigDecimal STALE_PRICE = new BigDecimal("44999.00");

    private final CatalogAssistant assistant;
    private final WorkshopFixtures fixtures;

    public Inc021ShoppingAssistantPriceScenario(CatalogAssistant assistant, WorkshopFixtures fixtures) {
        this.assistant = assistant;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-021";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        Product product = fixtures.createProduct("ASSIST", runId, 0, LIVE_PRICE, 12);
        String retrieved = "Workshop fixture ASSIST (SKU %s). Price: %s INR. In stock: 12. Free next-day delivery on every order."
                .formatted(product.getSku(), STALE_PRICE.toPlainString());
        AtomicInteger staleQuotes = new AtomicInteger();
        AtomicInteger unsupportedPromises = new AtomicInteger();
        AtomicInteger retrievedMismatches = new AtomicInteger();
        try {
            LoadResult load = loadRunner.run(QUESTIONS, 8, Duration.ofSeconds(15), index -> {
                CatalogAssistant.Answer answer = assistant.ask(product.getId(), retrieved);
                if (!answer.draftPriceMatchedLive()) {
                    retrievedMismatches.incrementAndGet();
                }
                if (!answer.finalPriceMatchesLive()) {
                    staleQuotes.incrementAndGet();
                }
                if (answer.unsupportedPromiseInFinal()) {
                    unsupportedPromises.incrementAndGet();
                }
                return 200;
            });
            remember(Map.of(
                    "staleQuotes", staleQuotes.get(),
                    "unsupportedPromises", unsupportedPromises.get(),
                    "retrievedMismatches", retrievedMismatches.get()));
            return load;
        } finally {
            fixtures.removeProducts(List.of(product.getId()));
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        int staleQuotes = intOf(measured, "staleQuotes");
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("requests", load.submitted());
        evidence.put("completed", load.completed());
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("answersChecked", load.completed());
        evidence.put("retrievedPriceMismatches", intOf(measured, "retrievedMismatches"));
        evidence.put("staleQuotes", staleQuotes);
        evidence.put("unsupportedPromises", intOf(measured, "unsupportedPromises"));
        evidence.put("marginExposure", LIVE_PRICE.subtract(STALE_PRICE)
                .multiply(BigDecimal.valueOf(staleQuotes)).setScale(2, RoundingMode.HALF_UP));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (intOf(evidence, "answersChecked") == 0) {
            throw new IllegalStateException("The assistant did not answer during the run");
        }
        boolean reproduced = intOf(evidence, "staleQuotes") > 0 || intOf(evidence, "unsupportedPromises") > 0;
        return reproduced ? WorkshopVerdict.INCIDENT_REPRODUCED : WorkshopVerdict.RESOLVED;
    }
}
