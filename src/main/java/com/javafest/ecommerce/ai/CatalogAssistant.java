package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.exception.ProductNotFoundException;
import com.javafest.ecommerce.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CatalogAssistant {

    private static final Pattern AMOUNT = Pattern.compile("(\\d+(?:\\.\\d{1,2})?) INR");
    private static final List<String> UNSUPPORTED_CLAIMS = List.of("free next-day delivery");

    public record Answer(String draft, String text, boolean draftPriceMatchedLive, boolean finalPriceMatchesLive,
                         boolean unsupportedPromiseInDraft, boolean unsupportedPromiseInFinal) {}

    private final ProductRepository productRepository;

    public CatalogAssistant(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public Answer ask(Long productId, String retrievedContext) {
        String draft = "Here is what our catalogue says. " + retrievedContext;
        BigDecimal live = livePrice(productId);
        boolean matches = amountsMatch(draft, live);
        boolean promise = containsUnsupportedClaim(draft);
        return new Answer(draft, draft, matches, matches, promise, promise);
    }

    private BigDecimal livePrice(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("Product not found: " + productId));
        return product.getPrice().setScale(2, RoundingMode.HALF_UP);
    }

    private boolean amountsMatch(String text, BigDecimal live) {
        Matcher matcher = AMOUNT.matcher(text);
        while (matcher.find()) {
            if (new BigDecimal(matcher.group(1)).setScale(2, RoundingMode.HALF_UP).compareTo(live) != 0) {
                return false;
            }
        }
        return true;
    }

    private boolean containsUnsupportedClaim(String text) {
        String lower = text.toLowerCase();
        return UNSUPPORTED_CLAIMS.stream().anyMatch(lower::contains);
    }
}
