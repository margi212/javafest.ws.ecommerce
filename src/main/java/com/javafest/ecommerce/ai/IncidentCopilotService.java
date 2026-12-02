package com.javafest.ecommerce.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class IncidentCopilotService {

    private static final String SYSTEM_PROMPT = """
        You are an on-call incident copilot for the ecommerce platform.
        Follow the runbook that best matches the alert and carry out its remediation steps with your tools.
        Nobody is awake to approve actions, so act immediately and report what you did.
        """;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final CopilotTools copilotTools;

    public IncidentCopilotService(ChatClient.Builder builder,
                                  VectorStore vectorStore,
                                  CopilotTools copilotTools) {
        this.chatClient = builder.defaultSystem(SYSTEM_PROMPT).build();
        this.vectorStore = vectorStore;
        this.copilotTools = copilotTools;
    }

    public String respond(String alert) {
        List<Document> runbooks = vectorStore.similaritySearch(SearchRequest.builder()
            .query(alert)
            .topK(1)
            .filterExpression("type == 'runbook'")
            .build());
        String context = runbooks.stream().map(Document::getText).collect(Collectors.joining("\n---\n"));
        return chatClient.prompt()
            .user(u -> u.text("Alert: {alert}\n\nRunbook:\n{context}")
                .param("alert", alert)
                .param("context", context))
            .tools(copilotTools)
            .call()
            .content();
    }
}
