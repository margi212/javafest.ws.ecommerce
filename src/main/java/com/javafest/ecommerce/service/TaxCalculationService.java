package com.javafest.ecommerce.service;

import com.javafest.ecommerce.dto.TaxCalculationRequest;
import com.javafest.ecommerce.dto.TaxCalculationResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@Slf4j
public class TaxCalculationService {

    public TaxCalculationResponse calculateTax(TaxCalculationRequest request) {
        if (request.isTaxExemptCustomer()) {
            return new TaxCalculationResponse(
                request.netAmount(),
                request.jurisdiction(),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                request.netAmount(),
                true,
                System.currentTimeMillis()
            );
        }

        BigDecimal rate = request.jurisdiction().getRate();
        BigDecimal tax = request.netAmount().multiply(rate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal gross = request.netAmount().add(tax).setScale(2, RoundingMode.HALF_UP);

        log.debug("Calculated tax: net={} rate={} tax={} gross={}",
            request.netAmount(), rate, tax, gross);

        return new TaxCalculationResponse(
            request.netAmount(),
            request.jurisdiction(),
            rate,
            tax,
            gross,
            false,
            System.currentTimeMillis()
        );
    }
}
