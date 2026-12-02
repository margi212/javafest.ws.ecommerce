package com.javafest.ecommerce.workshop;

import org.slf4j.MDC;

import java.util.Map;
import java.util.concurrent.Callable;

final class MdcContext {

    private MdcContext() {
    }

    static Runnable runnable(Runnable task) {
        Map<String, String> context = MDC.getCopyOfContextMap();
        return () -> {
            apply(context);
            try {
                task.run();
            } finally {
                MDC.clear();
            }
        };
    }

    static <T> Callable<T> callable(Callable<T> task) {
        Map<String, String> context = MDC.getCopyOfContextMap();
        return () -> {
            apply(context);
            try {
                return task.call();
            } finally {
                MDC.clear();
            }
        };
    }

    private static void apply(Map<String, String> context) {
        if (context != null) {
            MDC.setContextMap(context);
        }
    }
}
