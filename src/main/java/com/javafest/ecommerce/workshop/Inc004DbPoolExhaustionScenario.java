package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.ai.CatalogAdvisor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class Inc004DbPoolExhaustionScenario extends MeasuredScenario {

    private static final int REQUESTS = 20;

    private final CatalogAdvisor advisor;

    public Inc004DbPoolExhaustionScenario(CatalogAdvisor advisor) {
        this.advisor = advisor;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-004";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        AtomicInteger poolTimeouts = new AtomicInteger(0);
        LoadResult load = loadRunner.run(REQUESTS, REQUESTS, Duration.ofSeconds(15), index -> {
            try {
                advisor.digest();
                return 200;
            } catch (Exception e) {
                if (e.getMessage() != null && e.getMessage().toLowerCase().contains("connection")) {
                    poolTimeouts.incrementAndGet();
                }
                return 503;
            }
        });
        remember(Map.of("poolTimeouts", poolTimeouts.get()));
        return load;
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("requests", load.submitted());
        evidence.put("completed", load.completed());
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("poolTimeouts", intOf(measured, "poolTimeouts"));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        boolean reproduced = intOf(evidence, "serverErrors") > 0
                || intOf(evidence, "poolTimeouts") > 0
                || load.p95Millis() > 2500;
        return reproduced ? WorkshopVerdict.INCIDENT_REPRODUCED : WorkshopVerdict.RESOLVED;
    }
}
