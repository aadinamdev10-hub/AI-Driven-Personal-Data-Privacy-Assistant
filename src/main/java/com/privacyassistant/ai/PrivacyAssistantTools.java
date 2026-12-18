package com.privacyassistant.ai;

import com.privacyassistant.audit.AuditLog;
import com.privacyassistant.audit.AuditService;
import com.privacyassistant.data.DataGovernanceService;
import com.privacyassistant.data.PrivacyPolicy;
import com.privacyassistant.user.User;
import org.springframework.ai.tool.annotation.Tool;

import java.util.List;

/**
 * Spring AI Tool-Calling surface exposed to the LLM.
 * Never exposes raw unencrypted payloads—only dataset metadata, DP budget stats, policies, and audit summaries.
 */
public class PrivacyAssistantTools {

    private final User currentUser;
    private final DataGovernanceService dataGovernanceService;
    private final AuditService auditService;

    public PrivacyAssistantTools(User currentUser,
                                 DataGovernanceService dataGovernanceService,
                                 AuditService auditService) {
        this.currentUser = currentUser;
        this.dataGovernanceService = dataGovernanceService;
        this.auditService = auditService;
    }

    @Tool(description = "Get privacy-safe metadata summary of personal datasets owned by the current user")
    public String getUserDatasetsSummary() {
        List<DataGovernanceService.DataAssetView> assets = dataGovernanceService.listUserAssets(currentUser);
        if (assets.isEmpty()) {
            return "The user currently owns 0 personal datasets.";
        }
        String list = assets.stream()
                .map(a -> String.format("%s (category=%s, records=%d, sensitivity=%.2f)",
                        a.datasetName(), a.category(), a.recordCount(), a.sensitivityScore()))
                .reduce((a, b) -> a + "; " + b)
                .orElse("");
        return String.format("You currently own %d personal datasets: %s", assets.size(), list);
    }

    @Tool(description = "Get the user's current Differential Privacy epsilon budget and query usage")
    public String getPrivacyBudgetStatus() {
        return String.format("Remaining epsilon budget: %.2f out of %.2f (spent: %.2f). Queries used: %d of %d. Preferred mechanism: %s.",
                currentUser.getRemainingEpsilon(),
                currentUser.getMaxEpsilonBudget(),
                currentUser.getSpentEpsilon(),
                currentUser.getQueryCount(),
                currentUser.getMaxQueries(),
                currentUser.getPreferredMechanism());
    }

    @Tool(description = "Get the user's active consent and access control rules")
    public String getAccessPolicies() {
        List<PrivacyPolicy> policies = dataGovernanceService.listPolicies(currentUser);
        if (policies.isEmpty()) {
            return "No third-party access policies are currently configured.";
        }
        return policies.stream()
                .map(p -> String.format("grantee=%s, resource=%s, status=%s",
                        p.getGranteeIdentifier(), p.getResourceName(), p.getStatus()))
                .reduce((a, b) -> a + "; " + b)
                .orElse("");
    }

    @Tool(description = "Get recent privacy audit log entries for the user")
    public String getRecentAuditEvents() {
        List<AuditLog> logs = auditService.getLogsForUser(currentUser);
        if (logs.isEmpty()) {
            return "No audit log events recorded yet.";
        }
        return logs.stream()
                .limit(5)
                .map(l -> String.format("[%s] %s (mechanism=%s, epsilon=%.2f): %s",
                        l.getCreatedAt(), l.getAction(), l.getMechanism(), l.getEpsilonConsumed(), l.getDetails()))
                .reduce((a, b) -> a + "\n" + b)
                .orElse("");
    }
}
