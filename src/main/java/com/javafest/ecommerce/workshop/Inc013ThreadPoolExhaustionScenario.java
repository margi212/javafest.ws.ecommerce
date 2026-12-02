package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.service.PaymentGatewayClient;
import com.javafest.ecommerce.service.PaymentGatewayService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@Component
public class Inc013ThreadPoolExhaustionScenario extends MeasuredScenario {

    private static final int REQUESTS = 24;
    private static final BigDecimal AMOUNT = new BigDecimal("10.00");

    private final PaymentGatewayService gatewayService;
    private final PaymentGatewayClient gatewayClient;
    private final WorkshopFixtures fixtures;

    public Inc013ThreadPoolExhaustionScenario(PaymentGatewayService gatewayService,
                                              PaymentGatewayClient gatewayClient,
                                              WorkshopFixtures fixtures) {
        this.gatewayService = gatewayService;
        this.gatewayClient = gatewayClient;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-013";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String orderReference = "WS-ORD-" + fixtures.newRunId();
        CountDownLatch gate = new CountDownLatch(REQUESTS);
        gatewayClient.resetPeak();
        try {
            LoadResult load = loadRunner.run(REQUESTS, REQUESTS, Duration.ofSeconds(15), index -> {
                gate.countDown();
                gate.await(5, TimeUnit.SECONDS);
                gatewayService.settle(orderReference, AMOUNT);
                return 200;
            });
            BigDecimal expected = AMOUNT.multiply(BigDecimal.valueOf(load.completed() - load.failed()));
            boolean ledgerCorrect = gatewayService.settledAmount(orderReference).compareTo(expected) == 0;
            remember(Map.of(
                    "peak", gatewayClient.peakConcurrentCalls(),
                    "ledgerCorrect", ledgerCorrect ? 1 : 0));
            return load;
        } finally {
            gatewayService.clearSettlement(orderReference);
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("requestsSubmitted", load.submitted());
        evidence.put("requestsCompleted", load.completed());
        evidence.put("peakConcurrentGatewayCalls", intOf(measured, "peak"));
        evidence.put("ledgerCorrect", intOf(measured, "ledgerCorrect"));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (load.completed() == 0) {
            throw new IllegalStateException("No settlement request completed during the run");
        }
        return intOf(evidence, "peakConcurrentGatewayCalls") <= 1
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }
}
