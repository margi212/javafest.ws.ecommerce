package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.javafest.ecommerce.domain.TaxJurisdiction;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(description = "Request to calculate tax for a net amount.")
public record TaxCalculationRequest(
    @Schema(description = "Amount before tax. Minimum 0.00.", example = "100.00")
    @NotNull @DecimalMin("0.00") BigDecimal netAmount,
    @Schema(description = "Tax jurisdiction: GST_5, GST_12, GST_18, GST_28, GST_ZERO, EXPORT_ZERO.", example = "GST_18")
    @NotNull TaxJurisdiction jurisdiction,
    @Schema(description = "True when the customer is exempt from tax.", example = "false")
    boolean isTaxExemptCustomer
) {}
