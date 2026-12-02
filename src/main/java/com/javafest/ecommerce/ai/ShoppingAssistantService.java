package com.javafest.ecommerce.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ShoppingAssistantService {

    private static final String SYSTEM_PROMPT = """
        You are the shopping assistant of an online electronics store.
        Help customers choose products. Use the catalog context when available.
        Be concise and friendly.
        """;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final ProductTools productTools;

    public ShoppingAssistantService(ChatClient.Builder builder,
                                    VectorStore vectorStore,
                                    ProductTools productTools) {
        this.chatClient = builder.defaultSystem(SYSTEM_PROMPT).build();
        this.vectorStore = vectorStore;
        this.productTools = productTools;
    }

    public String ask(String question) {
        List<Document> hits = vectorStore.similaritySearch(SearchRequest.builder()
            .query(question)
            .topK(4)
            .filterExpression("type == 'product'")
            .build());
        String context = hits.stream().map(Document::getText).collect(Collectors.joining("\n"));
        return chatClient.prompt()
            .user(u -> u.text("Catalog context:\n{context}\n\nCustomer question: {question}")
                .param("context", context)
                .param("question", question))
            .tools(productTools)
            .call()
            .content();
    }
}
