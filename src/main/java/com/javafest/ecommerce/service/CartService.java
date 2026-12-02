package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.Cart;
import com.javafest.ecommerce.domain.CartItem;
import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.CartRequest;
import com.javafest.ecommerce.dto.CartResponse;
import com.javafest.ecommerce.exception.ProductNotFoundException;
import com.javafest.ecommerce.repository.CartRepository;
import com.javafest.ecommerce.repository.ProductRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final MeterRegistry meterRegistry;

    public CartService(CartRepository cartRepository,
                       ProductRepository productRepository,
                       MeterRegistry meterRegistry) {
        this.cartRepository = cartRepository;
        this.productRepository = productRepository;
        this.meterRegistry = meterRegistry;
    }

    @Transactional
    public CartResponse createOrUpdateCart(CartRequest request) {
        Cart cart = cartRepository.findBySessionId(request.sessionId())
            .orElseGet(() -> {
                Cart c = new Cart();
                c.setSessionId(request.sessionId());
                c.setCustomerId(request.customerId());
                return c;
            });

        cart.getItems().clear();

        BigDecimal subtotal = BigDecimal.ZERO;
        List<CartItem> newItems = new ArrayList<>();

        for (CartRequest.CartItemRequest itemReq : request.items()) {
            Product product = productRepository.findById(itemReq.productId())
                .orElseThrow(() -> new ProductNotFoundException("Product not found: " + itemReq.productId()));

            CartItem ci = new CartItem();
            ci.setCart(cart);
            ci.setProduct(product);
            ci.setQuantity(itemReq.quantity());
            ci.setReservedPrice(product.getPrice());
            newItems.add(ci);

            subtotal = subtotal.add(product.getPrice().multiply(BigDecimal.valueOf(itemReq.quantity())));
        }

        cart.getItems().addAll(newItems);

        BigDecimal discountRate = BigDecimal.ZERO;
        if (request.couponCode() != null && !request.couponCode().isBlank()) {
            discountRate = resolveCouponRate(request.couponCode().trim().toUpperCase());
            cart.setAppliedCoupon(request.couponCode());
            cart.setAppliedDiscountRate(discountRate);
        }

        BigDecimal discountAmount = subtotal.multiply(discountRate).setScale(2, RoundingMode.HALF_UP);
        cart.setTotalAmount(subtotal.subtract(discountAmount));

        Cart saved = cartRepository.save(cart);
        log.info("Cart saved: sessionId={} items={} total={}", saved.getSessionId(), newItems.size(), saved.getTotalAmount());

        return toResponse(saved);
    }

    @Transactional
    public CartResponse applyFlashSaleCoupon(String sessionId, String couponCode, boolean freshCart) {
        Cart cart = cartRepository.findBySessionId(sessionId)
            .orElseThrow(() -> new ProductNotFoundException("Cart not found for session: " + sessionId));

        if (freshCart) {
            cart.setAppliedDiscountRate(BigDecimal.ZERO);
            cart.setAppliedCoupon(null);
        }

        BigDecimal newRate = resolveCouponRate(couponCode.trim().toUpperCase());

        if (newRate.compareTo(BigDecimal.ZERO) == 0) {
            log.warn("Unknown coupon code={} for session={}", couponCode, sessionId);
            return toResponse(cart);
        }

        BigDecimal additionalDiscount = cart.getTotalAmount().multiply(newRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal newTotal = cart.getTotalAmount().subtract(additionalDiscount);

        if (newTotal.compareTo(BigDecimal.ZERO) < 0) {
            newTotal = BigDecimal.ZERO;
        }

        cart.setAppliedDiscountRate(cart.getAppliedDiscountRate().add(newRate));
        cart.setAppliedCoupon(couponCode);
        cart.setTotalAmount(newTotal);

        Cart saved = cartRepository.save(cart);

        Counter.builder("ecommerce.coupons.applied")
            .tag("coupon", couponCode)
            .description("Total coupon applications")
            .register(meterRegistry)
            .increment();

        log.info("Flash sale coupon applied: session={} coupon={} newTotal={}", sessionId, couponCode, newTotal);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public CartResponse getCart(String sessionId) {
        Cart cart = cartRepository.findBySessionId(sessionId)
            .orElseThrow(() -> new ProductNotFoundException("Cart not found for session: " + sessionId));
        return toResponse(cart);
    }

    @Transactional
    public void deleteCart(String sessionId) {
        cartRepository.findBySessionId(sessionId).ifPresent(cart -> {
            cartRepository.delete(cart);
            log.info("Cart deleted: sessionId={}", sessionId);
        });
    }

    @Transactional
    public void evictExpiredCarts() {
        List<Cart> expired = cartRepository.findExpiredCarts(LocalDateTime.now());
        if (!expired.isEmpty()) {
            cartRepository.deleteAll(expired);
            log.info("Evicted {} expired carts", expired.size());
        }
    }

    private BigDecimal resolveCouponRate(String code) {
        return switch (code) {
            case "BLACKFRIDAY25" -> new BigDecimal("0.25");
            case "SAVE10"        -> new BigDecimal("0.10");
            case "FLASH40"       -> new BigDecimal("0.40");
            case "VIP15"         -> new BigDecimal("0.15");
            default              -> BigDecimal.ZERO;
        };
    }

    private CartResponse toResponse(Cart cart) {
        List<CartResponse.CartItemResponse> items = cart.getItems().stream()
            .map(ci -> new CartResponse.CartItemResponse(
                ci.getProduct().getId(),
                ci.getProduct().getName(),
                ci.getProduct().getSku(),
                ci.getQuantity(),
                ci.getReservedPrice(),
                ci.getReservedPrice().multiply(BigDecimal.valueOf(ci.getQuantity()))
            ))
            .toList();

        return new CartResponse(
            cart.getId(),
            cart.getSessionId(),
            cart.getCustomerId(),
            cart.getTotalAmount(),
            cart.getAppliedDiscountRate(),
            cart.getAppliedCoupon(),
            items,
            cart.getExpiresAt()
        );
    }
}
