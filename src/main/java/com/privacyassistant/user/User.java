package com.privacyassistant.user;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_code", nullable = false, unique = true, length = 32)
    private String userCode;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, unique = true, length = 180)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 32)
    private String role = "USER";

    @Column(name = "max_epsilon_budget", nullable = false)
    private double maxEpsilonBudget = 10.0;

    @Column(name = "spent_epsilon", nullable = false)
    private double spentEpsilon = 0.0;

    @Column(name = "default_epsilon", nullable = false)
    private double defaultEpsilon = 1.0;

    @Column(name = "query_count", nullable = false)
    private int queryCount = 0;

    @Column(name = "max_queries", nullable = false)
    private int maxQueries = 50;

    @Column(name = "preferred_mechanism", nullable = false, length = 32)
    private String preferredMechanism = "LAPLACE";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public User() {}

    public Long getId() { return id; }
    public String getUserCode() { return userCode; }
    public void setUserCode(String userCode) { this.userCode = userCode; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public double getMaxEpsilonBudget() { return maxEpsilonBudget; }
    public void setMaxEpsilonBudget(double maxEpsilonBudget) { this.maxEpsilonBudget = maxEpsilonBudget; }
    public double getSpentEpsilon() { return spentEpsilon; }
    public void setSpentEpsilon(double spentEpsilon) { this.spentEpsilon = spentEpsilon; }
    public double getDefaultEpsilon() { return defaultEpsilon; }
    public void setDefaultEpsilon(double defaultEpsilon) { this.defaultEpsilon = defaultEpsilon; }
    public int getQueryCount() { return queryCount; }
    public void setQueryCount(int queryCount) { this.queryCount = queryCount; }
    public int getMaxQueries() { return maxQueries; }
    public void setMaxQueries(int maxQueries) { this.maxQueries = maxQueries; }
    public String getPreferredMechanism() { return preferredMechanism; }
    public void setPreferredMechanism(String preferredMechanism) { this.preferredMechanism = preferredMechanism; }
    public Instant getCreatedAt() { return createdAt; }

    public double getRemainingEpsilon() {
        return Math.max(0.0, maxEpsilonBudget - spentEpsilon);
    }
}
