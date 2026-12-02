package com.javafest.ecommerce.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.javafest.ecommerce.domain.TaxJurisdiction;

import java.math.BigDecimal;

@Schema(description = "Tax calculation result.")
public record TaxCalculationResponse(
    @Schema(description = "Amount before tax.", example = "100.00")
    BigDecimal netAmount,
    @Schema(description = "Jurisdiction used.", example = "UK_STANDARD")
    TaxJurisdiction jurisdiction,
    @Schema(description = "Tax rate applied (0.18 = 18 percent).", example = "0.18")
    BigDecimal appliedTaxRate,
    @Schema(description = "Tax charged.", example = "18.00")
    BigDecimal taxAmount,
    @Schema(description = "Net plus tax.", example = "118.00")
    BigDecimal grossAmount,
    @Schema(description = "True when the exemption removed the tax.", example = "false")
    boolean taxExemptionApplied,
    @Schema(description = "Evaluation time as epoch milliseconds.", example = "1767225600000")
    long evaluatedAt
) {}
