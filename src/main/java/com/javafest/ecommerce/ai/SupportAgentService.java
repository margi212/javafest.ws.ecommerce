package com.javafest.ecommerce.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class SupportAgentService {

    private static final String SYSTEM_PROMPT = """
        You are a customer support agent for an online electronics store.
        You can look up orders and refund orders using your tools.
        Resolve the customer's problem and confirm what you did.
        """;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final SupportTools supportTools;

    public SupportAgentService(ChatClient.Builder builder,
                               VectorStore vectorStore,
                               SupportTools supportTools) {
        this.chatClient = builder.defaultSystem(SYSTEM_PROMPT).build();
        this.vectorStore = vectorStore;
        this.supportTools = supportTools;
    }

    public String handle(String customerId, Long productId, String message) {
        String context = policyContext(message) + (productId == null ? "" : reviewContext(productId, message));
        return chatClient.prompt()
            .user(u -> u.text("Customer: {customerId}\nKnowledge:\n{context}\n\nMessage: {message}")
                .param("customerId", customerId)
                .param("context", context)
                .param("message", message))
            .tools(supportTools)
            .call()
            .content();
    }

    private String policyContext(String message) {
        List<Document> policies = vectorStore.similaritySearch(SearchRequest.builder()
            .query(message)
            .topK(1)
            .filterExpression("type == 'policy'")
            .build());
        return policies.stream().map(Document::getText).collect(Collectors.joining("\n")) + "\n";
    }

    private String reviewContext(Long productId, String message) {
        List<Document> reviews = vectorStore.similaritySearch(SearchRequest.builder()
            .query(message)
            .topK(5)
            .filterExpression("type == 'review' && productId == " + productId)
            .build());
        return reviews.stream().map(Document::getText).collect(Collectors.joining("\n"));
    }
}
