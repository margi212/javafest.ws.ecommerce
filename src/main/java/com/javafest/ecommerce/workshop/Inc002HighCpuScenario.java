package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.service.SearchService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.search.Search;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;

@Component
public class Inc002HighCpuScenario extends MeasuredScenario {

    private static final int REQUESTS = 200;

    private final SearchService searchService;
    private final MeterRegistry meterRegistry;

    public Inc002HighCpuScenario(SearchService searchService, MeterRegistry meterRegistry) {
        this.searchService = searchService;
        this.meterRegistry = meterRegistry;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-002";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        double cpuBefore = cpuUsage();
        String evilPrefix = "Pro";
        LoadResult load = loadRunner.run(REQUESTS, 1, Duration.ofSeconds(12), index -> {
            try {
                searchService.autoSuggest(evilPrefix);
                return 200;
            } catch (Exception e) {
                return 500;
            }
        });
        double cpuAfter = cpuUsage();
        long elapsedMs = load.elapsedMillis();
        long elapsedPerRequest = load.submitted() > 0 ? elapsedMs / load.submitted() : 0;
        remember(Map.of("cpuBefore", cpuBefore, "cpuAfter", cpuAfter, "msPerRequest", elapsedPerRequest, "elapsedMs", load.elapsedMillis()));
        return load;
    }

    private double cpuUsage() {
        try {
            io.micrometer.core.instrument.Gauge gauge = Search.in(meterRegistry)
                .name("process.cpu.usage")
                .gauge();
            return gauge != null ? gauge.value() : 0.0;
        } catch (Exception e) {
            return 0.0;
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        double cpuBefore = (double) measured.getOrDefault("cpuBefore", 0.0);
        double cpuAfter = (double) measured.getOrDefault("cpuAfter", 0.0);
        long msPerRequest = longOf(measured, "msPerRequest");
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("requests", load.submitted());
        evidence.put("msPerRequest", msPerRequest);
        evidence.put("cpuBeforePercent", (int) (cpuBefore * 100));
        evidence.put("cpuAfterPercent", (int) (cpuAfter * 100));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        long msPerReq = longOf(evidence, "msPerRequest");
        boolean reproduced = msPerReq > 20 || load.p95Millis() > 30;
        return reproduced ? WorkshopVerdict.INCIDENT_REPRODUCED : WorkshopVerdict.RESOLVED;
    }
}
