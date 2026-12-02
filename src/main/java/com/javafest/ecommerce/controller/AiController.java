package com.javafest.ecommerce.controller;

import com.javafest.ecommerce.ai.SemanticSearchService;
import com.javafest.ecommerce.ai.ShoppingAssistantService;
import com.javafest.ecommerce.ai.SupportAgentService;
import com.javafest.ecommerce.dto.ChatRequest;
import com.javafest.ecommerce.dto.ChatResponse;
import com.javafest.ecommerce.dto.ProductResponse;
import com.javafest.ecommerce.dto.SupportChatRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "AI", description = "AI shopping assistant, semantic product search and support agent.")
@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final ShoppingAssistantService shoppingAssistant;
    private final SemanticSearchService semanticSearch;
    private final SupportAgentService supportAgent;

    public AiController(ShoppingAssistantService shoppingAssistant,
                        SemanticSearchService semanticSearch,
                        SupportAgentService supportAgent) {
        this.shoppingAssistant = shoppingAssistant;
        this.semanticSearch = semanticSearch;
        this.supportAgent = supportAgent;
    }

    @Operation(summary = "Ask the shopping assistant", description = "Answers product questions using the catalog and live availability.")
    @PostMapping("/assistant/chat")
    public ResponseEntity<ChatResponse> assistant(@Valid @RequestBody ChatRequest request) {
        return ResponseEntity.ok(new ChatResponse(shoppingAssistant.ask(request.message())));
    }

    @Operation(summary = "Semantic product search", description = "Finds products by meaning rather than by keyword.")
    @GetMapping("/search")
    public ResponseEntity<List<ProductResponse>> search(@RequestParam String query,
                                                        @RequestParam(defaultValue = "5") int limit) {
        return ResponseEntity.ok(semanticSearch.search(query, Math.min(Math.max(limit, 1), 20)));
    }

    @Operation(summary = "Talk to the support agent", description = "Handles order questions, returns and refunds.")
    @PostMapping("/support/chat")
    public ResponseEntity<ChatResponse> support(@Valid @RequestBody SupportChatRequest request) {
        return ResponseEntity.ok(new ChatResponse(
            supportAgent.handle(request.customerId(), request.productId(), request.message())));
    }
}
