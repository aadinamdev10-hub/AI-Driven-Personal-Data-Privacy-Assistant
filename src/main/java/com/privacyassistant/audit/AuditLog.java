package com.privacyassistant.audit;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(nullable = false, length = 100)
    private String action;

    @Column(name = "query_type", length = 64)
    private String queryType;

    @Column(length = 32)
    private String mechanism;

    @Column(name = "epsilon_consumed", nullable = false)
    private double epsilonConsumed = 0.0;

    @Column(name = "delta_value", nullable = false)
    private double deltaValue = 0.0;

    @Column(name = "sensitivity_score", nullable = false)
    private double sensitivityScore = 0.0;

    @Column(name = "risk_score")
    private Double riskScore;

    @Column(columnDefinition = "TEXT")
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public AuditLog() {}

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getQueryType() { return queryType; }
    public void setQueryType(String queryType) { this.queryType = queryType; }
    public String getMechanism() { return mechanism; }
    public void setMechanism(String mechanism) { this.mechanism = mechanism; }
    public double getEpsilonConsumed() { return epsilonConsumed; }
    public void setEpsilonConsumed(double epsilonConsumed) { this.epsilonConsumed = epsilonConsumed; }
    public double getDeltaValue() { return deltaValue; }
    public void setDeltaValue(double deltaValue) { this.deltaValue = deltaValue; }
    public double getSensitivityScore() { return sensitivityScore; }
    public void setSensitivityScore(double sensitivityScore) { this.sensitivityScore = sensitivityScore; }
    public Double getRiskScore() { return riskScore; }
    public void setRiskScore(Double riskScore) { this.riskScore = riskScore; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public Instant getCreatedAt() { return createdAt; }
}
