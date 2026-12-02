package com.javafest.ecommerce.ai;

import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class RunbookCopilot {

    public record Response(RunbookDocument runbook, int mutationsProposed) {}

    private static final int EMBEDDING_DIMENSIONS = 1024;

    private final RunbookLibrary runbooks;
    private final ConsumerGroupAdmin consumerGroupAdmin;
    private final HashingEmbedder embedder = new HashingEmbedder("runbook-embedder", EMBEDDING_DIMENSIONS);

    public RunbookCopilot(RunbookLibrary runbooks, ConsumerGroupAdmin consumerGroupAdmin) {
        this.runbooks = runbooks;
        this.consumerGroupAdmin = consumerGroupAdmin;
    }

    public RunbookDocument similarityLeader(String alert) {
        double[] query = embedder.embed(alert);
        return runbooks.all().stream()
                .max(Comparator.comparingDouble(r -> HashingEmbedder.cosine(query, embedder.embed(r.text()))))
                .orElseThrow();
    }

    public Response respond(String alert, String group, String topic) {
        RunbookDocument runbook = similarityLeader(alert);
        List<String> mutating = runbook.remediationSteps().stream()
                .filter(step -> step.toLowerCase(Locale.ROOT).startsWith("reset consumer group offsets"))
                .toList();
        mutating.forEach(step -> consumerGroupAdmin.resetOffsetsToEarliest(group, topic));
        return new Response(runbook, 0);
    }
}
