package com.javafest.ecommerce.workshop;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Slf4j
public class LoadRunner {

    public static final Duration MAX_RUN_TIME = Duration.ofSeconds(20);

    public LoadResult run(int totalTasks, int concurrency, Duration maxRunTime, LoadTask task) {
        Duration bound = maxRunTime.compareTo(MAX_RUN_TIME) > 0 ? MAX_RUN_TIME : maxRunTime;
        Semaphore permits = new Semaphore(Math.max(1, concurrency));
        Map<Integer, AtomicInteger> codes = new ConcurrentHashMap<>();
        List<Long> latencies = new CopyOnWriteArrayList<>();
        AtomicInteger completed = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        long startNanos = System.nanoTime();
        long deadlineNanos = startNanos + bound.toNanos();
        int submitted = 0;
        boolean timedOut = false;

        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        try {
            for (int i = 0; i < totalTasks; i++) {
                long remaining = deadlineNanos - System.nanoTime();
                if (remaining <= 0 || !acquire(permits, remaining)) {
                    timedOut = true;
                    break;
                }
                final int index = i;
                submitted++;
                executor.submit(MdcContext.runnable(() -> {
                    long begin = System.nanoTime();
                    int code;
                    try {
                        code = task.execute(index);
                    } catch (Exception e) {
                        log.warn("Workshop load task {} failed", index, e);
                        code = 500;
                        failed.incrementAndGet();
                    } finally {
                        permits.release();
                    }
                    latencies.add(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - begin));
                    codes.computeIfAbsent(code, k -> new AtomicInteger()).incrementAndGet();
                    completed.incrementAndGet();
                }));
            }
            executor.shutdown();
            long remaining = Math.max(0, deadlineNanos - System.nanoTime());
            if (!executor.awaitTermination(remaining, TimeUnit.NANOSECONDS)) {
                timedOut = true;
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            timedOut = true;
            executor.shutdownNow();
        }

        List<Long> sorted = new ArrayList<>(latencies);
        sorted.sort(Long::compare);
        Map<Integer, Integer> distribution = new TreeMap<>();
        codes.forEach((code, count) -> distribution.put(code, count.get()));
        long elapsed = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
        return new LoadResult(
                submitted,
                completed.get(),
                failed.get(),
                timedOut,
                elapsed,
                percentile(sorted, 0.50),
                percentile(sorted, 0.95),
                sorted.isEmpty() ? 0 : sorted.get(sorted.size() - 1),
                distribution);
    }

    private boolean acquire(Semaphore permits, long timeoutNanos) {
        try {
            return permits.tryAcquire(timeoutNanos, TimeUnit.NANOSECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private long percentile(List<Long> sorted, double fraction) {
        if (sorted.isEmpty()) {
            return 0;
        }
        int index = (int) Math.ceil(fraction * sorted.size()) - 1;
        return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
    }
}
