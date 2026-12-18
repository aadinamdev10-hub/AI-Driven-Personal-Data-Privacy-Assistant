package com.privacyassistant.ai;

import com.privacyassistant.audit.AuditService;
import com.privacyassistant.data.DataGovernanceService;
import com.privacyassistant.data.PrivacyPolicy;
import com.privacyassistant.privacy.DifferentialPrivacyEngine;
import com.privacyassistant.privacy.PrivacyBudgetService;
import com.privacyassistant.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Locale;

@Service
public class AiPrivacyService {

    private static final Logger log = LoggerFactory.getLogger(AiPrivacyService.class);

    private final ObjectProvider<ChatModel> chatModelProvider;
    private final LocalPiiSanitizer localSanitizer;
    private final DifferentialPrivacyEngine dpEngine;
    private final PrivacyBudgetService budgetService;
    private final DataGovernanceService dataGovernanceService;
    private final AuditService auditService;
    private final RedactionHistoryRepository redactionHistoryRepository;
    private final ObjectMapper objectMapper;
    private final String aiProvider;

    public AiPrivacyService(ObjectProvider<ChatModel> chatModelProvider,
                            LocalPiiSanitizer localSanitizer,
                            DifferentialPrivacyEngine dpEngine,
                            PrivacyBudgetService budgetService,
                            DataGovernanceService dataGovernanceService,
                            AuditService auditService,
                            RedactionHistoryRepository redactionHistoryRepository,
                            ObjectMapper objectMapper,
                            @Value("${app.ai.provider:local}") String aiProvider) {
        this.chatModelProvider = chatModelProvider;
        this.localSanitizer = localSanitizer;
        this.dpEngine = dpEngine;
        this.budgetService = budgetService;
        this.dataGovernanceService = dataGovernanceService;
        this.auditService = auditService;
        this.redactionHistoryRepository = redactionHistoryRepository;
        this.objectMapper = objectMapper;
        this.aiProvider = aiProvider;
    }

    public record LlmSpan(String type, String text, String reason, String placeholder) {}
    public record LlmRedactionPayload(String privatizedText, List<LlmSpan> spans) {}

    public record RedactionEntityDto(String type, String text, String reason, String placeholder) {}

    public record RedactionResult(
            String originalText,
            String redactedContent,
            List<RedactionEntityDto> piiMetadata,
            Integer truePiiCount,
            double riskMetric,
            double privacyBudget,
            double epsilonCost,
            double remainingEpsilon,
            boolean strictMode,
            String aiProviderUsed
    ) {}

    public record ChatQueryResult(
            String summary,
            String aiProviderUsed,
            double epsilonConsumed,
            double remainingEpsilon,
            boolean leakFilterApplied
    ) {}

    public RedactionResult analyzeAndRedact(User user, String rawText, double epsilon, boolean strictMode) {
        dpEngine.validateEpsilon(epsilon);
        double budgetCost = Math.min(0.25, epsilon);
        User updatedUser = budgetService.consumeBudget(user, budgetCost);

        List<LocalPiiSanitizer.DetectedEntity> localEntities = localSanitizer.detect(rawText);
        String usedProvider = aiProvider;
        List<RedactionEntityDto> finalEntities;
        String safeText;

        ChatModel chatModel = chatModelProvider.getIfAvailable();
        if (strictMode || chatModel == null || "local".equalsIgnoreCase(aiProvider)) {
            // Strict DP Mode masks locally so raw PII never leaves the server; Local profile uses built-in NER.
            safeText = localSanitizer.redact(rawText, localEntities);
            finalEntities = localEntities.stream()
                    .map(e -> new RedactionEntityDto(e.type(), strictMode ? "[MASKED]" : e.text(), e.reason(), e.placeholder()))
                    .toList();
            if (strictMode && chatModel != null && !"local".equalsIgnoreCase(aiProvider)) {
                safeText = tryPolishWithLlm(ChatClient.create(chatModel), safeText);
                usedProvider = aiProvider + " (pre-masked)";
            } else {
                usedProvider = strictMode ? "local-strict" : "local-nlp";
            }
        } else {
            try {
                LlmRedactionPayload payload = callLlmForRedaction(ChatClient.create(chatModel), rawText);
                if (payload != null && payload.privatizedText() != null && !payload.privatizedText().isBlank()) {
                    safeText = localSanitizer.filterOutputLeaks(payload.privatizedText());
                    finalEntities = payload.spans() != null
                            ? payload.spans().stream()
                                    .map(s -> new RedactionEntityDto(s.type(), s.text(), s.reason(), s.placeholder()))
                                    .toList()
                            : List.of();
                } else {
                    safeText = localSanitizer.redact(rawText, localEntities);
                    finalEntities = toEntityDtos(localEntities);
                    usedProvider = aiProvider + " (fallback)";
                }
            } catch (Exception ex) {
                log.warn("Spring AI redaction failed ({}), falling back to local NER: {}", aiProvider, ex.getMessage());
                safeText = localSanitizer.redact(rawText, localEntities);
                finalEntities = toEntityDtos(localEntities);
                usedProvider = "local-fallback";
            }
        }

        int trueCount = Math.max(finalEntities.size(), localEntities.size());
        double riskScore = dpEngine.computeRiskScore(trueCount, epsilon);
        String finalPolishedText = localSanitizer.polishText(safeText);

        saveRedactionHistory(updatedUser, epsilon, trueCount, riskScore, finalEntities, finalPolishedText, strictMode, usedProvider);
        auditService.log(updatedUser.getId(), "PII_REDACTION_ANALYSIS", "TEXT_REDACTION", "LAPLACE",
                budgetCost, 0.0, trueCount, riskScore,
                "Redacted " + (strictMode ? "PII (strict mode)" : trueCount + " entities") + " via " + usedProvider);

        return new RedactionResult(
                strictMode ? "[HIDDEN IN STRICT DP MODE]" : rawText,
                finalPolishedText,
                finalEntities,
                strictMode ? null : trueCount,
                riskScore,
                epsilon,
                budgetCost,
                updatedUser.getRemainingEpsilon(),
                strictMode,
                usedProvider
        );
    }

    public ChatQueryResult answerNaturalLanguageQuery(User user, String prompt) {
        double budgetCost = 0.25;
        User updatedUser = budgetService.consumeBudget(user, budgetCost);

        String responseText;
        String usedProvider = aiProvider;
        ChatModel chatModel = chatModelProvider.getIfAvailable();

        if (chatModel != null && !"local".equalsIgnoreCase(aiProvider)) {
            try {
                PrivacyAssistantTools tools = new PrivacyAssistantTools(updatedUser, dataGovernanceService, auditService);
                String llmAnswer = ChatClient.create(chatModel)
                        .prompt()
                        .system("""
                                You are an AI-Driven Personal Data Privacy Assistant backed by Differential Privacy.
                                Answer the user's question clearly, concisely, and helpfully using the provided privacy tools.
                                Never reveal raw unencrypted personal records or sensitive identifiers.
                                Explain differential privacy guarantees (epsilon, Laplace/Gaussian noise) in plain language when relevant.
                                """)
                        .user(prompt)
                        .tools(tools)
                        .call()
                        .content();
                responseText = llmAnswer != null && !llmAnswer.isBlank()
                        ? llmAnswer
                        : buildDeterministicReply(updatedUser, prompt);
            } catch (Exception ex) {
                log.warn("Spring AI chat failed ({}), using built-in privacy assistant reply: {}", aiProvider, ex.getMessage());
                responseText = buildDeterministicReply(updatedUser, prompt);
                usedProvider = "local-nlp";
            }
        } else {
            responseText = buildDeterministicReply(updatedUser, prompt);
            usedProvider = "local-nlp";
        }

        String safeResponse = localSanitizer.filterOutputLeaks(responseText);
        auditService.log(updatedUser.getId(), "AI_NATURAL_LANGUAGE_QUERY", "NL_QUERY", updatedUser.getPreferredMechanism(),
                budgetCost, 0.0, 1.0, null, "Answered user prompt via " + usedProvider);

        return new ChatQueryResult(
                safeResponse,
                usedProvider,
                budgetCost,
                updatedUser.getRemainingEpsilon(),
                true
        );
    }

    private LlmRedactionPayload callLlmForRedaction(ChatClient client, String rawText) {
        return client.prompt()
                .system("""
                        You are a PII detection and redaction engine.
                        Identify all personally identifiable information (names, educational institutes/colleges,
                        cities/addresses/locations, emails, phone numbers, IDs) in the user text.
                        Replace each detected entity in privatizedText with tokens like [REDACTED_NAME],
                        [REDACTED_INSTITUTE], [REDACTED_LOCATION], [REDACTED_EMAIL], [REDACTED_PHONE], or [REDACTED_ID].
                        Return structured JSON matching the schema with privatizedText and spans (type, text, reason, placeholder).
                        """)
                .user(rawText)
                .call()
                .entity(LlmRedactionPayload.class);
    }

    private String tryPolishWithLlm(ChatClient client, String preMaskedText) {
        try {
            String polished = client.prompt()
                    .system("Improve grammar slightly if needed without altering or inventing any [REDACTED_*] tokens.")
                    .user(preMaskedText)
                    .call()
                    .content();
            return polished != null && !polished.isBlank() ? polished : preMaskedText;
        } catch (Exception ex) {
            return preMaskedText;
        }
    }

    private String buildDeterministicReply(User user, String prompt) {
        String lower = prompt.toLowerCase(Locale.ROOT);
        List<DataGovernanceService.DataAssetView> assets = dataGovernanceService.listUserAssets(user);

        if (lower.contains("what data") || lower.contains("dataset") || lower.contains("my data")) {
            if (assets.isEmpty()) {
                return "You currently own 0 personal datasets.";
            }
            String names = assets.stream()
                    .map(a -> a.datasetName() + " (" + a.recordCount() + " records)")
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");
            return String.format("You currently own %d personal datasets: %s. All records are encrypted at rest with AES-256-GCM and protected by Differential Privacy (default ε=%.2f).",
                    assets.size(), names, user.getDefaultEpsilon());
        }
        if (lower.contains("budget") || lower.contains("epsilon")) {
            return String.format("Your remaining privacy budget is %.2f out of %.2f ε (spent %.2f ε across %d/%d queries).",
                    user.getRemainingEpsilon(), user.getMaxEpsilonBudget(), user.getSpentEpsilon(),
                    user.getQueryCount(), user.getMaxQueries());
        }
        if (lower.contains("who") || lower.contains("access") || lower.contains("consent") || lower.contains("policy")) {
            List<PrivacyPolicy> policies = dataGovernanceService.listPolicies(user);
            if (policies.isEmpty()) {
                return "No external services currently have active access permissions to your datasets.";
            }
            String policySummary = policies.stream()
                    .map(p -> p.getGranteeIdentifier() + " → " + p.getResourceName() + " (" + p.getStatus() + ")")
                    .reduce((a, b) -> a + "; " + b)
                    .orElse("");
            return "Active consent and access policies: " + policySummary + ".";
        }
        if (lower.contains("audit") || lower.contains("log") || lower.contains("activity")) {
            int count = auditService.getLogsForUser(user).size();
            return String.format("Your immutable audit ledger currently contains %d recorded privacy events. You can download a full GDPR compliance PDF from the Audit Reports tab.", count);
        }
        return String.format("Your privacy assistant is active (%s mode). You own %d AES-256 encrypted datasets, have %.2f/%.2f ε budget remaining, and all analytical queries are protected with %s noise.",
                aiProvider, assets.size(), user.getRemainingEpsilon(), user.getMaxEpsilonBudget(), user.getPreferredMechanism());
    }

    private void saveRedactionHistory(User user, double epsilon, int trueCount, double riskScore,
                                      List<RedactionEntityDto> entities, String redactedText,
                                      boolean strictMode, String provider) {
        try {
            RedactionHistory entry = new RedactionHistory();
            entry.setUserId(user.getId());
            entry.setEpsilonUsed(epsilon);
            entry.setTruePiiCount(trueCount);
            entry.setNoisyRiskScore(riskScore);
            entry.setDetectedEntitiesJson(objectMapper.writeValueAsString(entities));
            entry.setRedactedText(redactedText);
            entry.setStrictMode(strictMode);
            entry.setAiProvider(provider);
            redactionHistoryRepository.save(entry);
        } catch (Exception ex) {
            log.warn("Could not persist redaction history: {}", ex.getMessage());
        }
    }

    private List<RedactionEntityDto> toEntityDtos(List<LocalPiiSanitizer.DetectedEntity> entities) {
        return entities.stream()
                .map(e -> new RedactionEntityDto(e.type(), e.text(), e.reason(), e.placeholder()))
                .toList();
    }
}
