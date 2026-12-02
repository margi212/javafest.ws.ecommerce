package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "A customer message for the AI Support Agent.")
public record SupportChatRequest(
    @Schema(description = "Customer identifier.", example = "CUST-42")
    @NotBlank String customerId,
    @Schema(description = "Product the customer is asking about; its reviews are given to the agent as context.", example = "1")
    Long productId,
    @Schema(description = "Message in natural language.", example = "My laptop arrived damaged, order ORD-7A3F9C21. Can I get a refund?")
    @NotBlank String message
) {}
