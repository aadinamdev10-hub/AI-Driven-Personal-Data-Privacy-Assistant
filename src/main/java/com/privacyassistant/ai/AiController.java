package com.privacyassistant.ai;

import com.privacyassistant.common.ApiException;
import com.privacyassistant.user.User;
import com.privacyassistant.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AiController {

    private final AiPrivacyService aiPrivacyService;
    private final RedactionHistoryRepository redactionHistoryRepository;
    private final UserRepository userRepository;

    public AiController(AiPrivacyService aiPrivacyService,
                        RedactionHistoryRepository redactionHistoryRepository,
                        UserRepository userRepository) {
        this.aiPrivacyService = aiPrivacyService;
        this.redactionHistoryRepository = redactionHistoryRepository;
        this.userRepository = userRepository;
    }

    public record RedactionRequest(
            @NotBlank String rawText,
            Double epsilon,
            Boolean strictMode
    ) {}

    public record AiQueryRequest(
            @NotBlank String prompt
    ) {}

    @PostMapping("/redaction/analyze")
    public ResponseEntity<AiPrivacyService.RedactionResult> analyzeRedaction(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody RedactionRequest request) {
        User user = getCurrentUser(principal);
        double eps = request.epsilon() != null ? request.epsilon() : user.getDefaultEpsilon();
        boolean strict = Boolean.TRUE.equals(request.strictMode());
        return ResponseEntity.ok(aiPrivacyService.analyzeAndRedact(user, request.rawText(), eps, strict));
    }

    @GetMapping("/redaction/history")
    public ResponseEntity<List<RedactionHistory>> getRedactionHistory(
            @AuthenticationPrincipal UserDetails principal) {
        User user = getCurrentUser(principal);
        return ResponseEntity.ok(redactionHistoryRepository.findTop20ByUserIdOrderByCreatedAtDesc(user.getId()));
    }

    @PostMapping("/ai/query")
    public ResponseEntity<AiPrivacyService.ChatQueryResult> queryAiAssistant(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody AiQueryRequest request) {
        User user = getCurrentUser(principal);
        return ResponseEntity.ok(aiPrivacyService.answerNaturalLanguageQuery(user, request.prompt()));
    }

    private User getCurrentUser(UserDetails principal) {
        return userRepository.findByEmailIgnoreCase(principal.getUsername())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
