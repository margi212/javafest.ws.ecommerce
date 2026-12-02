package com.javafest.ecommerce.domain;

import java.math.BigDecimal;

public enum TaxJurisdiction {
    GST_5(new BigDecimal("0.05")),
    GST_12(new BigDecimal("0.12")),
    GST_18(new BigDecimal("0.18")),
    GST_28(new BigDecimal("0.28")),
    GST_ZERO(BigDecimal.ZERO),
    EXPORT_ZERO(BigDecimal.ZERO);

    private final BigDecimal rate;

    TaxJurisdiction(BigDecimal rate) {
        this.rate = rate;
    }

    public BigDecimal getRate() {
        return rate;
    }
}
