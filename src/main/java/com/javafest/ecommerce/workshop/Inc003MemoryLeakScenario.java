package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.dto.ProductSearchRequest;
import com.javafest.ecommerce.service.SearchService;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;

@Component
public class Inc003MemoryLeakScenario extends MeasuredScenario {

    private static final int REQUESTS = 300;

    private final SearchService searchService;

    public Inc003MemoryLeakScenario(SearchService searchService) {
        this.searchService = searchService;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-003";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        int entriesBefore = searchService.recentSearchCacheSize();
        LoadResult load = loadRunner.run(REQUESTS, 1, Duration.ofSeconds(15), index -> {
            searchService.search(new ProductSearchRequest("product", null, null, null, null, null, null));
            return 200;
        });
        int entriesAfter = searchService.recentSearchCacheSize();
        remember(Map.of("entriesBefore", entriesBefore, "entriesAfter", entriesAfter));
        return load;
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        int before = intOf(measured, "entriesBefore");
        int after = intOf(measured, "entriesAfter");
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("requests", load.completed());
        evidence.put("cacheEntriesBefore", before);
        evidence.put("cacheEntriesAfter", after);
        evidence.put("cacheEntriesAdded", after - before);
        evidence.put("entriesRetainedPerRequest", load.completed() == 0 ? 0.0
                : Math.round((after - before) * 100.0 / load.completed()) / 100.0);
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        int added = intOf(evidence, "cacheEntriesAdded");
        int requests = intOf(evidence, "requests");
        boolean reproduced = requests > 0 && added * 2 > requests;
        return reproduced ? WorkshopVerdict.INCIDENT_REPRODUCED : WorkshopVerdict.RESOLVED;
    }
}
