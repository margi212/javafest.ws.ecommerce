package com.javafest.ecommerce.workshop;

import java.util.Map;

public record LoadResult(
        int submitted,
        int completed,
        int failed,
        boolean timedOut,
        long elapsedMillis,
        long p50Millis,
        long p95Millis,
        long maxMillis,
        Map<Integer, Integer> statusCodes
) {}
