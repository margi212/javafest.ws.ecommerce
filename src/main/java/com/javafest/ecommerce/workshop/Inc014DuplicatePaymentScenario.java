package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.ai.PaymentAgent;
import com.javafest.ecommerce.service.PaymentService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

@Component
public class Inc014DuplicatePaymentScenario extends MeasuredScenario {

    private static final int REQUESTS = 40;

    private final PaymentAgent paymentAgent;
    private final PaymentService paymentService;
    private final WorkshopFixtures fixtures;

    public Inc014DuplicatePaymentScenario(PaymentAgent paymentAgent, PaymentService paymentService, WorkshopFixtures fixtures) {
        this.paymentAgent = paymentAgent;
        this.paymentService = paymentService;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-014";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        String orderReference = "WS-ORD-" + runId;
        String idempotencyKey = "WS-IDEM-" + runId;
        CountDownLatch gate = new CountDownLatch(REQUESTS);
        try {
            LoadResult load = loadRunner.run(REQUESTS, REQUESTS, Duration.ofSeconds(15), index -> {
                gate.countDown();
                gate.await(5, TimeUnit.SECONDS);
                paymentAgent.capture(orderReference, new BigDecimal("5999.99"), idempotencyKey);
                return 201;
            });
            remember(Map.of("chargesPersisted", fixtures.onFreshThread(() -> paymentService.findByOrderReference(orderReference).size())));
            return load;
        } finally {
            fixtures.removePayments(idempotencyKey);
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        int persisted = intOf(measured, "chargesPersisted");
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("paymentRequests", load.completed());
        evidence.put("chargesPersisted", persisted);
        evidence.put("expectedCharges", 1);
        evidence.put("extraCharges", Math.max(0, persisted - 1));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (intOf(evidence, "chargesPersisted") == 0) {
            throw new IllegalStateException("No payment was persisted during the run");
        }
        return intOf(evidence, "chargesPersisted") > 1
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }
}
