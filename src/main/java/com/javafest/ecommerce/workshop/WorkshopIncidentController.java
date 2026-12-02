package com.javafest.ecommerce.workshop;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Workshop Incidents", description = "Trigger an incident scenario and read its verdict.")
@RestController
@RequestMapping("/api/workshop/incidents")
@Slf4j
public class WorkshopIncidentController {

    private final WorkshopIncidentService service;

    public WorkshopIncidentController(WorkshopIncidentService service) {
        this.service = service;
    }

    @Operation(summary = "List incidents", description = "Lists the incidents that can be triggered.")
    @ApiResponse(responseCode = "200", description = "Incident list",
        content = @Content(mediaType = "application/json",
            array = @ArraySchema(schema = @Schema(implementation = WorkshopIncidentInfo.class)),
            examples = @ExampleObject(name = "Incident List", value = """
                [
                  {
                    "id": "INC-ECOM-001",
                    "title": "Inventory oversell under concurrent checkout",
                    "swagger": "/api/workshop/incidents/INC-ECOM-001/trigger",
                    "grafana": "Dashboard: Orders & Inventory -> Panel: Available Stock vs Units Sold",
                    "kibana": "ecommerce-logs-* filter by workshop.incident: INC-ECOM-001"
                  },
                  {
                    "id": "INC-ECOM-002",
                    "title": "Latency spike during product catalogue browsing",
                    "swagger": "/api/workshop/incidents/INC-ECOM-002/trigger",
                    "grafana": "Dashboard: System Performance -> Panel: HTTP Request Duration (p95)",
                    "kibana": "ecommerce-logs-* filter by workshop.incident: INC-ECOM-002"
                  }
                ]
                """)))
    @GetMapping
    public ResponseEntity<List<WorkshopIncidentInfo>> list() {
        return ResponseEntity.ok(service.listIncidents());
    }

    @Operation(summary = "Trigger an incident", description = "Runs the incident scenario and returns INCIDENT_REPRODUCED or RESOLVED with evidence.")
    @ApiResponse(responseCode = "200", description = "Scenario finished",
        content = @Content(mediaType = "application/json",
            schema = @Schema(implementation = WorkshopTriggerResult.class),
            examples = {
                @ExampleObject(name = "reproduced", summary = "Incident reproduced (defect present)", value = """
                    {
                      "incident": "INC-ECOM-001",
                      "verdict": "INCIDENT_REPRODUCED",
                      "evidence": {
                        "initialStock": 5,
                        "concurrentOrders": 10,
                        "successfulOrders": 10,
                        "finalStock": -5,
                        "oversoldUnits": 5
                      },
                      "correlationId": "wrk-1a2b3c4d-5e6f-7a8b-9c0d-1e2f3a4b5c6d",
                      "timestamp": "2026-11-09T10:00:00Z"
                    }
                    """),
                @ExampleObject(name = "resolved", summary = "Incident resolved (fix verified)", value = """
                    {
                      "incident": "INC-ECOM-001",
                      "verdict": "RESOLVED",
                      "evidence": {
                        "initialStock": 5,
                        "concurrentOrders": 10,
                        "successfulOrders": 5,
                        "rejectedOrders": 5,
                        "finalStock": 0,
                        "oversoldUnits": 0
                      },
                      "correlationId": "wrk-9f8e7d6c-5b4a-3f2e-1d0c-9b8a7f6e5d4c",
                      "timestamp": "2026-11-09T10:05:00Z"
                    }
                    """)
            }))
    @ApiResponse(responseCode = "404", description = "Unknown incident",
        content = @Content(mediaType = "application/problem+json",
            schema = @Schema(implementation = ProblemDetail.class),
            examples = @ExampleObject(name = "Not Found", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/not-found\",\"title\":\"Resource Not Found\",\"status\":404,\"detail\":\"Incident not found: INC-ECOM-999\",\"timestamp\":\"2026-11-09T10:00:00Z\"}")))
    @ApiResponse(responseCode = "501", description = "Scenario not yet implemented",
        content = @Content(mediaType = "application/problem+json",
            schema = @Schema(implementation = ProblemDetail.class),
            examples = @ExampleObject(name = "Not Implemented", value = "{\"type\":\"https://api.ecommerce.javafest.com/errors/not-implemented\",\"title\":\"Scenario Not Implemented\",\"status\":501,\"detail\":\"Scenario not implemented: INC-ECOM-009\",\"timestamp\":\"2026-11-09T10:00:00Z\"}")))
    @PostMapping("/{id}/trigger")
    public ResponseEntity<WorkshopTriggerResult> trigger(
            @Parameter(description = "Incident id such as INC-ECOM-001, or the short form 1.", example = "INC-ECOM-001") @PathVariable String id) {
        log.info("POST /api/workshop/incidents/{}/trigger", id);
        return ResponseEntity.ok(service.trigger(id));
    }
}
