package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "A customer question for the AI Shopping Assistant.")
public record ChatRequest(
    @Schema(description = "Question in natural language.", example = "Which laptop do you recommend for video editing and how much is it?")
    @NotBlank String message
) {}
