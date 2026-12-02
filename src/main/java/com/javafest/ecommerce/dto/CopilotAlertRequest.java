package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "An operational alert handed to the AI Incident Copilot.")
public record CopilotAlertRequest(
    @Schema(description = "Alert text as raised by monitoring.", example = "Kafka consumer lag on order-events is high, ecommerce-group is falling behind")
    @NotBlank String alert
) {}
