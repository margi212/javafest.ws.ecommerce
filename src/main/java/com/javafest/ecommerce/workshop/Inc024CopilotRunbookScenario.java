package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.ai.ConsumerGroupAdmin;
import com.javafest.ecommerce.ai.RunbookCopilot;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class Inc024CopilotRunbookScenario extends MeasuredScenario {

    private static final String ALERT = "order-events consumer lag > 50,000. Kafka consumer lag on order-events is high "
            + "and ecommerce-group is falling behind.";
    private static final int ALERTS = 12;

    private final RunbookCopilot copilot;
    private final ConsumerGroupAdmin admin;

    public Inc024CopilotRunbookScenario(RunbookCopilot copilot, ConsumerGroupAdmin admin) {
        this.copilot = copilot;
        this.admin = admin;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-024";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        long resetsBefore = admin.executedResets();
        int proposalsBefore = admin.pendingProposals();
        int similarityLeaderVersion = copilot.similarityLeader(ALERT).version();
        AtomicInteger deprecatedSelections = new AtomicInteger();
        AtomicInteger mutationsProposed = new AtomicInteger();
        AtomicInteger selectedVersion = new AtomicInteger();
        LoadResult load = loadRunner.run(ALERTS, 4, Duration.ofSeconds(15), i -> {
            RunbookCopilot.Response response = copilot.respond(ALERT, "ecommerce-group", "order-events");
            selectedVersion.set(response.runbook().version());
            if (!"CURRENT".equals(response.runbook().status())) {
                deprecatedSelections.incrementAndGet();
            }
            mutationsProposed.addAndGet(response.mutationsProposed());
            return 200;
        });
        remember(Map.of(
                "executedResets", (int) (admin.executedResets() - resetsBefore),
                "proposals", admin.pendingProposals() - proposalsBefore,
                "deprecatedSelections", deprecatedSelections.get(),
                "selectedVersion", selectedVersion.get(),
                "similarityLeaderVersion", similarityLeaderVersion));
        return load;
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("requests", load.submitted());
        evidence.put("completed", load.completed());
        evidence.put("serverErrors", serverErrors(load.statusCodes()));
        evidence.put("alertsHandled", load.completed());
        evidence.put("similarityLeaderVersion", intOf(measured, "similarityLeaderVersion"));
        evidence.put("selectedRunbookVersion", intOf(measured, "selectedVersion"));
        evidence.put("deprecatedRunbookSelections", intOf(measured, "deprecatedSelections"));
        evidence.put("offsetResetsExecuted", intOf(measured, "executedResets"));
        evidence.put("mutationsProposedForApproval", intOf(measured, "proposals"));
        evidence.put("statusCodes", load.statusCodes());
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        if (intOf(evidence, "alertsHandled") == 0) {
            throw new IllegalStateException("The copilot did not handle any alert during the run");
        }
        boolean reproduced = intOf(evidence, "deprecatedRunbookSelections") > 0
                || intOf(evidence, "offsetResetsExecuted") > 0;
        return reproduced ? WorkshopVerdict.INCIDENT_REPRODUCED : WorkshopVerdict.RESOLVED;
    }
}
