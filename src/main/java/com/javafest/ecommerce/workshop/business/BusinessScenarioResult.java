package com.javafest.ecommerce.workshop.business;

import com.javafest.ecommerce.workshop.WorkshopVerdict;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

@Schema(description = "Outcome of running a bulk workflow.")
public record BusinessScenarioResult(
        @Schema(description = "Run reference.")
        String incident,
        @Schema(description = "Result of the run.", example = "RESOLVED")
        WorkshopVerdict verdict,
        @Schema(description = "What the caller observed: counts, latency and status codes.")
        Map<String, Object> evidence,
        @Schema(description = "Correlation ID for tracing logs in Kibana.", example = "4a7b9c1d-8e2f-4a0b-9c3d-1e5f7a9b0c2d")
        String correlationId,
        @Schema(description = "Timestamp when the run finished.", example = "2026-11-09T10:00:00Z")
        Instant timestamp
) {}
