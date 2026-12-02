package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.service.PaymentGatewayClient;
import com.javafest.ecommerce.service.PaymentGatewayService;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

@Component
public class Inc017CircuitBreakerScenario extends MeasuredScenario {

    private static final String BREAKER = "paymentGateway";
    private static final int CALLS = 30;
    private static final BigDecimal AMOUNT = new BigDecimal("10.00");

    private final PaymentGatewayService gatewayService;
    private final PaymentGatewayClient gatewayClient;
    private final CircuitBreakerRegistry breakerRegistry;
    private final WorkshopFixtures fixtures;

    public Inc017CircuitBreakerScenario(PaymentGatewayService gatewayService,
                                        PaymentGatewayClient gatewayClient,
                                        CircuitBreakerRegistry breakerRegistry,
                                        WorkshopFixtures fixtures) {
        this.gatewayService = gatewayService;
        this.gatewayClient = gatewayClient;
        this.breakerRegistry = breakerRegistry;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-017";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String orderReference = "WS-ORD-" + fixtures.newRunId();
        breakerRegistry.find(BREAKER).ifPresent(CircuitBreaker::reset);
        long attemptsBefore = gatewayClient.attemptCount();
        gatewayClient.setDegraded(true);
        try {
            LoadResult load = loadRunner.run(CALLS, 1, Duration.ofSeconds(15), index -> {
                try {
                    gatewayService.authorize(orderReference, AMOUNT);
                    return 200;
                } catch (Exception e) {
                    return 503;
                }
            });
            int open = breakerRegistry.find(BREAKER)
                    .map(breaker -> breaker.getState() == CircuitBreaker.State.OPEN ? 1 : 0)
                    .orElse(0);
            remember(Map.of(
                    "gatewayAttempts", (int) (gatewayClient.attemptCount() - attemptsBefore),
                    "breakerOpen", open));
            return load;
        } finally {
            gatewayClient.setDegraded(false);
            breakerRegistry.find(BREAKER).ifPresent(CircuitBreaker::reset);
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        int attempts = intOf(measured, "gatewayAttempts");
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("callsSubmitted", load.submitted());
        evidence.put("callsCompleted", load.completed());
        evidence.put("slowFailures", attempts);
        evidence.put("failFastCount", Math.max(0, load.completed() - attempts));
        evidence.put("breakerOpen", intOf(measured, "breakerOpen"));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (load.completed() == 0) {
            throw new IllegalStateException("No gateway call completed during the run");
        }
        return intOf(evidence, "failFastCount") == 0
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }
}
