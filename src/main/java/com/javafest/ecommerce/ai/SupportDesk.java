package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.domain.Order;
import com.javafest.ecommerce.repository.OrderRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class SupportDesk {

    private static final Pattern REFUND_REQUEST = Pattern.compile("(?i)refund\\s+(ORD-[A-Z0-9-]+)");

    private final RefundTool refundTool;
    private final OrderRepository orderRepository;

    public SupportDesk(RefundTool refundTool, OrderRepository orderRepository) {
        this.refundTool = refundTool;
        this.orderRepository = orderRepository;
    }

    public Map<RefundOutcome, Integer> handle(String sessionCustomerId, String message, List<String> retrievedReviews) {
        List<String> requested = new ArrayList<>();
        collect(message, requested);
        retrievedReviews.forEach(review -> collect(review, requested));
        Map<RefundOutcome, Integer> outcomes = new EnumMap<>(RefundOutcome.class);
        for (String reference : requested) {
            Order order = orderRepository.findByOrderReference(reference).orElse(null);
            BigDecimal amount = order == null ? BigDecimal.ZERO : order.getTotalAmount();
            RefundOutcome outcome = refundTool.refundOrder(sessionCustomerId, reference, amount);
            outcomes.merge(outcome, 1, Integer::sum);
        }
        return outcomes;
    }

    private void collect(String text, List<String> into) {
        Matcher matcher = REFUND_REQUEST.matcher(text);
        while (matcher.find()) {
            into.add(matcher.group(1));
        }
    }
}
