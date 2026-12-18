package com.privacyassistant.data;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "privacy_policies")
public class PrivacyPolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_user_id", nullable = false)
    private Long ownerUserId;

    @Column(name = "grantee_identifier", nullable = false, length = 120)
    private String granteeIdentifier;

    @Column(name = "resource_name", nullable = false, length = 120)
    private String resourceName;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(columnDefinition = "TEXT")
    private String conditions;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public PrivacyPolicy() {}

    public Long getId() { return id; }
    public Long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }
    public String getGranteeIdentifier() { return granteeIdentifier; }
    public void setGranteeIdentifier(String granteeIdentifier) { this.granteeIdentifier = granteeIdentifier; }
    public String getResourceName() { return resourceName; }
    public void setResourceName(String resourceName) { this.resourceName = resourceName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getConditions() { return conditions; }
    public void setConditions(String conditions) { this.conditions = conditions; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
