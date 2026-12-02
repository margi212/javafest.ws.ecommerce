package com.javafest.ecommerce.workshop;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Information about a workshop incident scenario.")
public record WorkshopIncidentInfo(
        @Schema(description = "Incident identifier.", example = "INC-ECOM-001")
        String id,
        @Schema(description = "Incident title describing the observed symptom.", example = "Inventory oversell under concurrent checkout")
        String title,
        @Schema(description = "Swagger endpoint to trigger the scenario.", example = "/api/workshop/incidents/INC-ECOM-001/trigger")
        String swagger,
        @Schema(description = "Grafana dashboard and panel to observe the incident.", example = "Dashboard: Orders & Inventory -> Panel: Available Stock vs Units Sold")
        String grafana,
        @Schema(description = "Kibana log query to inspect the incident.", example = "ecommerce-logs-* filter by workshop.incident: INC-ECOM-001")
        String kibana
) {}
