package com.javafest.ecommerce.workshop;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

@Schema(description = "Result of triggering an incident scenario.")
public record WorkshopTriggerResult(
        @Schema(description = "Incident identifier.", example = "INC-ECOM-001")
        String incident,
        @Schema(description = "Verdict indicating whether the incident was reproduced or resolved.", example = "INCIDENT_REPRODUCED")
        WorkshopVerdict verdict,
        @Schema(description = "Evidence metrics and observations collected during the scenario run.")
        Map<String, Object> evidence,
        @Schema(description = "Correlation ID for tracing logs in Kibana.", example = "wrk-1a2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d")
        String correlationId,
        @Schema(description = "Timestamp when the scenario finished.", example = "2026-11-09T10:00:00Z")
        Instant timestamp
) {}
