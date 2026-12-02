package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.ai.CheckoutAgent;
import com.javafest.ecommerce.service.PaymentGatewayClient;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@Component
public class Inc018RetryStormScenario extends MeasuredScenario {

    private static final int CLIENT_REQUESTS = 10;
    private static final int ATTEMPT_BUDGET_PER_REQUEST = 3;
    private static final BigDecimal AMOUNT = new BigDecimal("10.00");

    private final CheckoutAgent checkoutAgent;
    private final PaymentGatewayClient gatewayClient;
    private final WorkshopFixtures fixtures;

    public Inc018RetryStormScenario(CheckoutAgent checkoutAgent,
                                    PaymentGatewayClient gatewayClient,
                                    WorkshopFixtures fixtures) {
        this.checkoutAgent = checkoutAgent;
        this.gatewayClient = gatewayClient;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-018";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String orderReference = "WS-ORD-" + fixtures.newRunId();
        CountDownLatch gate = new CountDownLatch(CLIENT_REQUESTS);
        long attemptsBefore = gatewayClient.attemptCount();
        gatewayClient.resetPeak();
        gatewayClient.setDegraded(true);
        try {
            LoadResult load = loadRunner.run(CLIENT_REQUESTS, CLIENT_REQUESTS, Duration.ofSeconds(15), index -> {
                gate.countDown();
                gate.await(5, TimeUnit.SECONDS);
                try {
                    checkoutAgent.capture(orderReference, AMOUNT);
                    return 200;
                } catch (Exception e) {
                    return 503;
                }
            });
            remember(Map.of(
                    "gatewayAttempts", (int) (gatewayClient.attemptCount() - attemptsBefore),
                    "peak", gatewayClient.peakConcurrentCalls()));
            return load;
        } finally {
            gatewayClient.setDegraded(false);
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        int attempts = intOf(measured, "gatewayAttempts");
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("clientRequests", load.completed());
        evidence.put("gatewayAttempts", attempts);
        evidence.put("attemptBudgetPerRequest", ATTEMPT_BUDGET_PER_REQUEST);
        evidence.put("amplificationFactor", load.completed() == 0 ? 0.0
                : Math.round(attempts * 100.0 / load.completed()) / 100.0);
        evidence.put("peakConcurrentGatewayCalls", intOf(measured, "peak"));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (load.completed() == 0) {
            throw new IllegalStateException("No client request completed during the run");
        }
        return intOf(evidence, "gatewayAttempts") > load.completed() * ATTEMPT_BUDGET_PER_REQUEST
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }
}
