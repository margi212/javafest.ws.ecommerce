package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.ai.FailureRecorder;
import com.javafest.ecommerce.ai.LocalAnalysisModel;
import com.javafest.ecommerce.domain.CheckoutFailure;
import com.javafest.ecommerce.repository.CheckoutFailureRepository;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class Inc025FailureRecorderScenario extends MeasuredScenario {

    private static final int FAILURES = 24;

    private final FailureRecorder analyzer;
    private final CheckoutFailureRepository failures;
    private final LocalAnalysisModel model;
    private final WorkshopFixtures fixtures;

    public Inc025FailureRecorderScenario(FailureRecorder analyzer,
                                         CheckoutFailureRepository failures,
                                         LocalAnalysisModel model,
                                         WorkshopFixtures fixtures) {
        this.analyzer = analyzer;
        this.failures = failures;
        this.model = model;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-025";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String customer = "WS-FAIL-" + fixtures.newRunId();
        AtomicInteger inRequestAnalyses = new AtomicInteger();
        try {
            LoadResult load = loadRunner.run(FAILURES, 12, Duration.ofSeconds(15), i -> {
                CheckoutFailure recorded = analyzer.recordFailure(customer, new IllegalStateException("Payment gateway timeout " + i));
                if (recorded.getAnalysis() != null) {
                    inRequestAnalyses.incrementAndGet();
                }
                return 200;
            });
            boolean drained = awaitDrain();
            List<CheckoutFailure> rows = failures.findByCustomerId(customer);
            int analysed = (int) rows.stream().filter(f -> f.getAnalysis() != null).count();
            int analyzerOriginated = (int) rows.stream().filter(f -> "CHECKOUT_FAILED".equals(f.getErrorType())).count();
            remember(Map.of(
                    "inRequestAnalyses", inRequestAnalyses.get(),
                    "rows", rows.size(),
                    "analysed", analysed,
                    "analyzerOriginated", analyzerOriginated,
                    "drained", drained ? 1 : 0));
            return load;
        } finally {
            failures.deleteAll(failures.findByCustomerId(customer));
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("requests", load.submitted());
        evidence.put("completed", load.completed());
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("modelLatencyMillis", model.latencyMillis());
        evidence.put("failuresRecorded", intOf(measured, "rows"));
        evidence.put("analysesInsideRequest", intOf(measured, "inRequestAnalyses"));
        evidence.put("analysesCompletedAsync", intOf(measured, "analysed"));
        evidence.put("analyzerFailuresFedBack", intOf(measured, "analyzerOriginated"));
        evidence.put("sampledOut", analyzer.sampledOut());
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (intOf(evidence, "failuresRecorded") == 0) {
            throw new IllegalStateException("No failure was recorded during the run");
        }
        boolean reproduced = intOf(evidence, "analysesInsideRequest") > 0
                || intOf(evidence, "analyzerFailuresFedBack") > 0
                || load.p95Millis() >= longOf(evidence, "modelLatencyMillis");
        return reproduced ? WorkshopVerdict.INCIDENT_REPRODUCED : WorkshopVerdict.RESOLVED;
    }

    private boolean awaitDrain() {
        try {
            return analyzer.awaitIdle(Duration.ofSeconds(8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
