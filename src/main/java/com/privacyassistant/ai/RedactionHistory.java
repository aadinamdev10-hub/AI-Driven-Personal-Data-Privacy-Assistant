package com.privacyassistant.ai;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "redaction_history")
public class RedactionHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "epsilon_used", nullable = false)
    private double epsilonUsed;

    @Column(name = "true_pii_count", nullable = false)
    private int truePiiCount;

    @Column(name = "noisy_risk_score", nullable = false)
    private double noisyRiskScore;

    @Column(name = "detected_entities_json", columnDefinition = "TEXT")
    private String detectedEntitiesJson;

    @Column(name = "redacted_text", nullable = false, columnDefinition = "TEXT")
    private String redactedText;

    @Column(name = "strict_mode", nullable = false)
    private boolean strictMode = false;

    @Column(name = "ai_provider", nullable = false, length = 32)
    private String aiProvider;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public RedactionHistory() {}

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public double getEpsilonUsed() { return epsilonUsed; }
    public void setEpsilonUsed(double epsilonUsed) { this.epsilonUsed = epsilonUsed; }
    public int getTruePiiCount() { return truePiiCount; }
    public void setTruePiiCount(int truePiiCount) { this.truePiiCount = truePiiCount; }
    public double getNoisyRiskScore() { return noisyRiskScore; }
    public void setNoisyRiskScore(double noisyRiskScore) { this.noisyRiskScore = noisyRiskScore; }
    public String getDetectedEntitiesJson() { return detectedEntitiesJson; }
    public void setDetectedEntitiesJson(String detectedEntitiesJson) { this.detectedEntitiesJson = detectedEntitiesJson; }
    public String getRedactedText() { return redactedText; }
    public void setRedactedText(String redactedText) { this.redactedText = redactedText; }
    public boolean isStrictMode() { return strictMode; }
    public void setStrictMode(boolean strictMode) { this.strictMode = strictMode; }
    public String getAiProvider() { return aiProvider; }
    public void setAiProvider(String aiProvider) { this.aiProvider = aiProvider; }
    public Instant getCreatedAt() { return createdAt; }
}
