package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.ai.HashingEmbedder;
import com.javafest.ecommerce.ai.ProductVectorIndex;
import com.javafest.ecommerce.ai.CatalogSearch;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class Inc022SearchEmbeddingDriftScenario extends MeasuredScenario {

    private static final String INDEX_MODEL = "snowflake-arctic-embed-l";
    private static final String QUERY_MODEL = "mxbai-embed-large";
    private static final int DIMENSIONS = 1024;
    private static final int PRODUCTS = 60;
    private static final int TOP_K = 5;

    private final CatalogSearch search;

    public Inc022SearchEmbeddingDriftScenario(CatalogSearch search) {
        this.search = search;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-022";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        List<ProductVectorIndex.Document> documents = new ArrayList<>();
        for (int i = 0; i < PRODUCTS; i++) {
            documents.add(new ProductVectorIndex.Document("P" + i, document(i)));
        }
        ProductVectorIndex index = new ProductVectorIndex(INDEX_MODEL, DIMENSIONS, documents);
        HashingEmbedder wrongModel = new HashingEmbedder(QUERY_MODEL, DIMENSIONS);
        AtomicInteger hits = new AtomicInteger();
        AtomicInteger unguardedHits = new AtomicInteger();
        AtomicInteger mismatches = new AtomicInteger();
        LoadResult load = loadRunner.run(PRODUCTS, 8, Duration.ofSeconds(15), i -> {
            String query = query(i);
            CatalogSearch.SearchOutcome outcome = search.search(index, QUERY_MODEL, query, TOP_K);
            if (outcome.modelMismatchDetected()) {
                mismatches.incrementAndGet();
            }
            if (outcome.ids().contains("P" + i)) {
                hits.incrementAndGet();
            }
            if (index.nearest(wrongModel.embed(query), TOP_K).contains("P" + i)) {
                unguardedHits.incrementAndGet();
            }
            return 200;
        });
        remember(Map.of("hits", hits.get(), "unguardedHits", unguardedHits.get(), "mismatches", mismatches.get()));
        return load;
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        int queries = load.completed();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("requests", load.submitted());
        evidence.put("completed", load.completed());
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("goldenQueries", queries);
        evidence.put("recallAt5", ratio(intOf(measured, "hits"), queries));
        evidence.put("unguardedRecallAt5", ratio(intOf(measured, "unguardedHits"), queries));
        evidence.put("modelMismatchesDetected", intOf(measured, "mismatches"));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (intOf(evidence, "goldenQueries") == 0) {
            throw new IllegalStateException("No golden query completed during the run");
        }
        Object recall = evidence.get("recallAt5");
        double value = recall instanceof Number number ? number.doubleValue() : 0.0;
        return value < 0.8 ? WorkshopVerdict.INCIDENT_REPRODUCED : WorkshopVerdict.RESOLVED;
    }

    private static double ratio(int part, int total) {
        return total == 0 ? 0.0 : Math.round(1000.0 * part / total) / 1000.0;
    }

    private static String document(int i) {
        return "Catalogue item sku%d brand%d model%d series%d finish%d".formatted(i, i * 7, i * 13, i * 17, i * 19);
    }

    private static String query(int i) {
        return "sku%d brand%d model%d".formatted(i, i * 7, i * 13);
    }
}
