package com.javafest.ecommerce.service;

import com.javafest.ecommerce.dto.PromotionEvaluationRequest;
import com.javafest.ecommerce.dto.PromotionEvaluationResponse;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class PromotionEngine {

    private final MeterRegistry meterRegistry;

    public PromotionEngine(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public PromotionEvaluationResponse evaluatePromotions(PromotionEvaluationRequest request) {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (PromotionEvaluationRequest.CartItem item : request.items()) {
            subtotal = subtotal.add(item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }

        List<String> breakdowns = new ArrayList<>();
        BigDecimal discount = BigDecimal.ZERO;
        String promoName = "STANDARD_PRICING";
        boolean couponValid = false;

        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            String code = request.couponCode().trim().toUpperCase();
            if ("BLACKFRIDAY25".equals(code)) {
                BigDecimal couponDisc = subtotal.multiply(new BigDecimal("0.25")).setScale(2, RoundingMode.HALF_UP);
                discount = discount.add(couponDisc);
                breakdowns.add("25% Black Friday Sitewide Discount: -₹" + couponDisc.toPlainString());
                promoName = "BLACK_FRIDAY_25";
                couponValid = true;
            } else if ("SAVE10".equals(code)) {
                BigDecimal couponDisc = subtotal.multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP);
                discount = discount.add(couponDisc);
                breakdowns.add("10% Promotional Discount: -₹" + couponDisc.toPlainString());
                promoName = "PROMO_SAVE_10";
                couponValid = true;
            }
        }

        if ("VIP".equalsIgnoreCase(request.customerTier())) {
            BigDecimal vipDisc = subtotal.multiply(new BigDecimal("0.05")).setScale(2, RoundingMode.HALF_UP);
            discount = discount.add(vipDisc);
            breakdowns.add("VIP Tier 5% Loyalty Discount: -₹" + vipDisc.toPlainString());
        }

        if (subtotal.compareTo(new BigDecimal("5000.00")) >= 0) {
            BigDecimal bulkDisc = new BigDecimal("500.00");
            discount = discount.add(bulkDisc);
            breakdowns.add("High Volume Order Threshold Discount: -₹500.00");
        }

        if (discount.compareTo(subtotal) > 0) {
            discount = subtotal;
        }

        BigDecimal finalTotal = subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP);

        log.debug("Evaluated promotions: subtotal={} discount={} final={}", subtotal, discount, finalTotal);

        return new PromotionEvaluationResponse(
            subtotal,
            discount,
            finalTotal,
            promoName,
            couponValid,
            breakdowns,
            System.currentTimeMillis()
        );
    }
}
