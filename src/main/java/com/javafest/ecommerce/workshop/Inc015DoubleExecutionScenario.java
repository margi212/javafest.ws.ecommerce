package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.service.OrderSyncJob;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;

@Component
public class Inc015DoubleExecutionScenario extends MeasuredScenario {

    private static final int CYCLES = 5;
    private static final int INSTANCES = 2;

    private final OrderSyncJob orderSyncJob;

    public Inc015DoubleExecutionScenario(OrderSyncJob orderSyncJob) {
        this.orderSyncJob = orderSyncJob;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-015";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        long before = orderSyncJob.executionCount();
        LoadResult load = loadRunner.run(CYCLES, 1, Duration.ofSeconds(15), cycle -> {
            runNodes(INSTANCES, (instance, barrier) -> {
                awaitPeers(barrier);
                orderSyncJob.run();
            });
            return 200;
        });
        remember(Map.of("executions", (int) (orderSyncJob.executionCount() - before)));
        return load;
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        int executions = intOf(measured, "executions");
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("instances", INSTANCES);
        evidence.put("cycles", load.completed());
        evidence.put("expectedExecutions", load.completed());
        evidence.put("executionsTotal", executions);
        evidence.put("duplicateExecutions", Math.max(0, executions - load.completed()));
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (intOf(evidence, "executionsTotal") == 0) {
            throw new IllegalStateException("The job did not execute during the run");
        }
        return intOf(evidence, "duplicateExecutions") > 0
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }
}
