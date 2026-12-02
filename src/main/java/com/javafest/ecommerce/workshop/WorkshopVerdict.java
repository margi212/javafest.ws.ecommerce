package com.javafest.ecommerce.workshop;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Result of a run.", enumAsRef = true)
public enum WorkshopVerdict {
    @Schema(description = "The run showed a problem.")
    INCIDENT_REPRODUCED,
    @Schema(description = "The run completed as expected.")
    RESOLVED
}
