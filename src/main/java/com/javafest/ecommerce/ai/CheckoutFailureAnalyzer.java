package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.domain.CheckoutFailure;
import com.javafest.ecommerce.dto.CheckoutFailureResponse;
import com.javafest.ecommerce.repository.CheckoutFailureRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class CheckoutFailureAnalyzer {

    private static final String SYSTEM_PROMPT = """
        You analyse failed checkouts of an online store.
        In two sentences, explain the likely cause and what the customer or the operations team should do next.
        """;

    private final ChatClient chatClient;
    private final CheckoutFailureRepository repository;

    public CheckoutFailureAnalyzer(ChatClient.Builder builder, CheckoutFailureRepository repository) {
        this.chatClient = builder.defaultSystem(SYSTEM_PROMPT).build();
        this.repository = repository;
    }

    @Transactional
    public void recordFailure(String customerId, Exception error) {
        CheckoutFailure failure = new CheckoutFailure();
        failure.setCustomerId(customerId);
        failure.setErrorType(error.getClass().getSimpleName());
        failure.setMessage(truncate(error.getMessage(), 500));
        repository.save(failure);
        try {
            String recent = repository.findTop10ByOrderByCreatedAtDesc().stream()
                .map(f -> f.getErrorType() + ": " + f.getMessage())
                .collect(Collectors.joining("\n"));
            String analysis = chatClient.prompt()
                .user("Recent checkout failures:\n" + recent
                    + "\n\nAnalyse this failure.\nError type: " + failure.getErrorType()
                    + "\nMessage: " + failure.getMessage())
                .call()
                .content();
            failure.setAnalysis(truncate(analysis, 2000));
        } catch (Exception e) {
            log.error("CHECKOUT_FAILED: failure analyzer error: {}", e.getMessage());
            CheckoutFailure analyzerFailure = new CheckoutFailure();
            analyzerFailure.setCustomerId(customerId);
            analyzerFailure.setErrorType("CHECKOUT_FAILED");
            analyzerFailure.setMessage(truncate("Failure analyzer error: " + e.getMessage(), 500));
            repository.save(analyzerFailure);
        }
        repository.save(failure);
    }

    @Transactional(readOnly = true)
    public List<CheckoutFailureResponse> latest() {
        return repository.findTop10ByOrderByCreatedAtDesc().stream()
            .map(f -> new CheckoutFailureResponse(f.getId(), f.getCustomerId(), f.getErrorType(),
                f.getMessage(), f.getAnalysis(), f.getCreatedAt()))
            .toList();
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
