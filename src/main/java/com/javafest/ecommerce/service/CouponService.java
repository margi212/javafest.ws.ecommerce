package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.Coupon;
import com.javafest.ecommerce.dto.CouponRequest;
import com.javafest.ecommerce.dto.CouponResponse;
import com.javafest.ecommerce.repository.CouponRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class CouponService {

    private final CouponRepository couponRepository;

    public CouponService(CouponRepository couponRepository) {
        this.couponRepository = couponRepository;
    }

    @Transactional(readOnly = true)
    public CouponResponse validateCoupon(String code, BigDecimal orderAmount) {
        Coupon coupon = couponRepository.findByCodeAndActiveTrue(code)
            .orElseThrow(() -> new IllegalArgumentException("Invalid or expired coupon: " + code));

        LocalDateTime now = LocalDateTime.now();
        if (coupon.getValidUntil() != null && now.isAfter(coupon.getValidUntil())) {
            throw new IllegalArgumentException("Coupon has expired");
        }
        if (now.isBefore(coupon.getValidFrom())) {
            throw new IllegalArgumentException("Coupon is not yet valid");
        }
        if (coupon.getMaxUses() != null && coupon.getCurrentUses() >= coupon.getMaxUses()) {
            throw new IllegalArgumentException("Coupon usage limit reached");
        }
        if (orderAmount.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new IllegalArgumentException("Order amount below minimum for this coupon");
        }
        return toResponse(coupon);
    }

    @Transactional
    public BigDecimal applyCoupon(String code, BigDecimal orderAmount) {
        Coupon coupon = couponRepository.findByCodeAndActiveTrue(code)
            .orElseThrow(() -> new IllegalArgumentException("Invalid coupon: " + code));
        coupon.setCurrentUses(coupon.getCurrentUses() + 1);
        couponRepository.save(coupon);

        if ("PERCENTAGE".equals(coupon.getDiscountType())) {
            return orderAmount.multiply(coupon.getDiscountValue()
                .divide(BigDecimal.valueOf(100)));
        } else {
            return coupon.getDiscountValue().min(orderAmount);
        }
    }

    @Transactional
    public CouponResponse createCoupon(CouponRequest req) {
        Coupon coupon = new Coupon();
        coupon.setCode(req.code());
        coupon.setDescription(req.description());
        coupon.setDiscountType(req.discountType() != null ? req.discountType() : "PERCENTAGE");
        coupon.setDiscountValue(req.discountValue());
        coupon.setMinOrderAmount(req.minOrderAmount() != null ? req.minOrderAmount() : BigDecimal.ZERO);
        coupon.setMaxUses(req.maxUses());
        coupon.setValidFrom(req.validFrom() != null ? req.validFrom() : LocalDateTime.now());
        coupon.setValidUntil(req.validUntil());
        return toResponse(couponRepository.save(coupon));
    }

    @Transactional(readOnly = true)
    public List<CouponResponse> findAll() {
        return couponRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public void deactivateCoupon(Long id) {
        Coupon coupon = couponRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Coupon not found: " + id));
        coupon.setActive(false);
        couponRepository.save(coupon);
    }

    private CouponResponse toResponse(Coupon c) {
        return new CouponResponse(c.getId(), c.getCode(), c.getDescription(), c.getDiscountType(),
            c.getDiscountValue(), c.getMinOrderAmount(), c.getMaxUses(), c.getCurrentUses(),
            c.getValidFrom(), c.getValidUntil(), c.getActive());
    }
}
