package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.OrderRequest;
import com.javafest.ecommerce.service.StockReservationService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class Inc010DeadlockScenario extends MeasuredScenario {

    private static final int ATTEMPTS = 16;
    private static final int CONCURRENCY = 2;

    private final StockReservationService reservationService;
    private final WorkshopFixtures fixtures;

    public Inc010DeadlockScenario(StockReservationService reservationService, WorkshopFixtures fixtures) {
        this.reservationService = reservationService;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-010";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        String runId = fixtures.newRunId();
        Product productA = fixtures.createProduct("DLA", runId, 1, new BigDecimal("100.00"), 100000);
        Product productB = fixtures.createProduct("DLB", runId, 2, new BigDecimal("100.00"), 100000);
        AtomicInteger deadlockErrors = new AtomicInteger(0);
        List<OrderRequest.OrderItemRequest> forward = List.of(
                new OrderRequest.OrderItemRequest(productA.getId(), 1),
                new OrderRequest.OrderItemRequest(productB.getId(), 1));
        List<OrderRequest.OrderItemRequest> backward = List.of(
                new OrderRequest.OrderItemRequest(productB.getId(), 1),
                new OrderRequest.OrderItemRequest(productA.getId(), 1));
        CyclicBarrier gate = new CyclicBarrier(CONCURRENCY);
        try {
            LoadResult load = loadRunner.run(ATTEMPTS, CONCURRENCY, Duration.ofSeconds(18), index -> {
                alignWithPeer(gate);
                try {
                    reservationService.reserve(index % 2 == 0 ? forward : backward);
                    return 200;
                } catch (Exception e) {
                    if (mentionsDeadlock(e)) {
                        deadlockErrors.incrementAndGet();
                    }
                    return 500;
                }
            });
            remember(Map.of("deadlockErrors", deadlockErrors.get()));
            return load;
        } finally {
            fixtures.removeProducts(List.of(productA.getId(), productB.getId()));
        }
    }

    private static void alignWithPeer(CyclicBarrier gate) {
        try {
            gate.await(2, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (BrokenBarrierException | TimeoutException e) {
            gate.reset();
        }
    }

    private static boolean mentionsDeadlock(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            String message = current.getMessage();
            if (message != null && message.toLowerCase().contains("deadlock")) {
                return true;
            }
            if (current.getCause() == current) {
                break;
            }
        }
        return false;
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("attemptsTotal", load.submitted());
        evidence.put("attemptsSucceeded", count(load.statusCodes(), 200));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("deadlockErrors", intOf(measured, "deadlockErrors"));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        return intOf(evidence, "deadlockErrors") > 0
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }
}
