package com.javafest.ecommerce.workshop;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

abstract class MeasuredScenario implements IncidentScenario {

    protected interface NodeBody {
        void run(int node, CyclicBarrier barrier) throws Exception;
    }

    private final ThreadLocal<Map<String, Object>> measured = new ThreadLocal<>();

    protected final void remember(Map<String, Object> values) {
        measured.set(values);
    }

    protected final Map<String, Object> recall() {
        Map<String, Object> values = measured.get();
        measured.remove();
        return values == null ? Map.of() : values;
    }

    protected static void runNodes(int parties, NodeBody body) throws InterruptedException {
        CyclicBarrier barrier = new CyclicBarrier(parties);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Void>> futures = new ArrayList<>();
            for (int node = 0; node < parties; node++) {
                final int current = node;
                futures.add(executor.submit(MdcContext.callable(() -> {
                    body.run(current, barrier);
                    return null;
                })));
            }
            for (Future<Void> future : futures) {
                try {
                    future.get(10, TimeUnit.SECONDS);
                } catch (ExecutionException | TimeoutException e) {
                    throw new IllegalStateException("A workshop node did not complete", e);
                }
            }
        }
    }

    protected static void awaitPeers(CyclicBarrier barrier) throws InterruptedException {
        try {
            barrier.await(3, TimeUnit.SECONDS);
        } catch (BrokenBarrierException | TimeoutException e) {
            barrier.reset();
        }
    }

    protected static Map<String, Object> baseEvidence(LoadResult load) {
        Map<String, Object> evidence = new LinkedHashMap<>();
        evidence.put("elapsedMillis", load.elapsedMillis());
        evidence.put("p95LatencyMillis", load.p95Millis());
        evidence.put("timedOut", load.timedOut());
        return evidence;
    }

    protected static int count(Map<Integer, Integer> statusCodes, int code) {
        return statusCodes.getOrDefault(code, 0);
    }

    protected static int serverErrors(Map<Integer, Integer> statusCodes) {
        return statusCodes.entrySet().stream()
                .filter(entry -> entry.getKey() >= 500)
                .mapToInt(Map.Entry::getValue)
                .sum();
    }

    protected static int intOf(Map<String, Object> values, String key) {
        Object value = values.get(key);
        return value instanceof Number number ? number.intValue() : 0;
    }

    protected static long longOf(Map<String, Object> values, String key) {
        Object value = values.get(key);
        return value instanceof Number number ? number.longValue() : 0L;
    }
}
