package com.javafest.ecommerce.workshop.business;

import com.javafest.ecommerce.workshop.WorkshopIncidentService;
import com.javafest.ecommerce.workshop.WorkshopTriggerResult;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

@Service
public class BusinessScenarioService {

    private static final Set<String> CALLER_VISIBLE = Set.of(
            "requests", "completed", "elapsedMillis", "p95LatencyMillis", "timedOut", "serverErrors", "statusCodes");

    private final WorkshopIncidentService incidents;

    public BusinessScenarioService(WorkshopIncidentService incidents) {
        this.incidents = incidents;
    }

    public BusinessScenarioResult run(String incident) {
        WorkshopTriggerResult result = incidents.trigger(incident);
        Map<String, Object> visible = new LinkedHashMap<>();
        result.evidence().forEach((key, value) -> {
            if (CALLER_VISIBLE.contains(key)) {
                visible.put(key, value);
            }
        });
        return new BusinessScenarioResult(
                result.incident(),
                result.verdict(),
                visible,
                result.correlationId(),
                result.timestamp());
    }
}
