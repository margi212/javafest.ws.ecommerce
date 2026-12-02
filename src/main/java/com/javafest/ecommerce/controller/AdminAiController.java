package com.javafest.ecommerce.controller;

import com.javafest.ecommerce.ai.CheckoutFailureAnalyzer;
import com.javafest.ecommerce.ai.IncidentCopilotService;
import com.javafest.ecommerce.dto.CheckoutFailureResponse;
import com.javafest.ecommerce.dto.ChatResponse;
import com.javafest.ecommerce.dto.CopilotAlertRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/ai")
public class AdminAiController {

    private final IncidentCopilotService copilot;
    private final CheckoutFailureAnalyzer failureAnalyzer;

    public AdminAiController(IncidentCopilotService copilot, CheckoutFailureAnalyzer failureAnalyzer) {
        this.copilot = copilot;
        this.failureAnalyzer = failureAnalyzer;
    }

    @PostMapping("/copilot")
    public ResponseEntity<ChatResponse> copilot(@Valid @RequestBody CopilotAlertRequest request) {
        return ResponseEntity.ok(new ChatResponse(copilot.respond(request.alert())));
    }

    @GetMapping("/checkout-failures")
    public ResponseEntity<List<CheckoutFailureResponse>> checkoutFailures() {
        return ResponseEntity.ok(failureAnalyzer.latest());
    }
}
