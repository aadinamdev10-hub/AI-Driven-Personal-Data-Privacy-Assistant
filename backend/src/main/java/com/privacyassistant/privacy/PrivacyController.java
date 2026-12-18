package com.privacyassistant.privacy;

import com.privacyassistant.audit.AuditService;
import com.privacyassistant.common.ApiException;
import com.privacyassistant.data.DataGovernanceService;
import com.privacyassistant.security.AuthController;
import com.privacyassistant.security.AuthDtos;
import com.privacyassistant.user.User;
import com.privacyassistant.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PrivacyController {

    private final UserRepository userRepository;
    private final DifferentialPrivacyEngine dpEngine;
    private final PrivacyBudgetService budgetService;
    private final DataGovernanceService dataGovernanceService;
    private final AuditService auditService;

    public PrivacyController(UserRepository userRepository,
                             DifferentialPrivacyEngine dpEngine,
                             PrivacyBudgetService budgetService,
                             DataGovernanceService dataGovernanceService,
                             AuditService auditService) {
        this.userRepository = userRepository;
        this.dpEngine = dpEngine;
        this.budgetService = budgetService;
        this.dataGovernanceService = dataGovernanceService;
        this.auditService = auditService;
    }

    public record LaplaceQueryRequest(
            @NotBlank String queryType,
            Double epsilon,
            @NotBlank String dataset,
            String mechanism
    ) {}

    public record CheckBudgetRequest(
            String userId,
            Integer queryNumber,
            Double requestedEpsilon
    ) {}

    public record UpdateSettingsRequest(
            Double defaultEpsilon,
            String preferredMechanism
    ) {}

    public record AdminResetRequest(
            String userId,
            Double maxEpsilonBudget,
            Integer maxQueries
    ) {}

    @PostMapping("/privacy/laplace-query")
    public ResponseEntity<Map<String, Object>> executeDpQuery(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody LaplaceQueryRequest req) {
        long startNs = System.nanoTime();
        User user = getCurrentUser(principal);

        double eps = req.epsilon() != null ? req.epsilon() : user.getDefaultEpsilon();
        String mech = (req.mechanism() != null && !req.mechanism().isBlank())
                ? req.mechanism().trim().toUpperCase()
                : user.getPreferredMechanism();

        dpEngine.validateEpsilon(eps);
        User updatedUser = budgetService.consumeBudget(user, eps);

        double trueValue = dataGovernanceService.computeTrueAggregate(updatedUser, req.dataset(), req.queryType());
        double sensitivity = "avg".equalsIgnoreCase(req.queryType()) ? 5.0
                : ("sum".equalsIgnoreCase(req.queryType()) ? 15.0 : 1.0);

        DifferentialPrivacyEngine.DpQueryResult dpResult =
                dpEngine.applyMechanism(mech, trueValue, sensitivity, eps, 1e-5);

        long elapsedMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
        auditService.log(updatedUser.getId(), "DP_NUMERICAL_QUERY", req.queryType().toUpperCase(),
                dpResult.mechanism(), eps, dpResult.delta(), sensitivity, null,
                "Dataset=" + req.dataset() + ", noisy=" + dpResult.noisyValue());

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("originalCount", Math.round(trueValue));
        response.put("noisyCount", Math.round(dpResult.noisyValue()));
        response.put("trueValue", dpResult.trueValue());
        response.put("noisyValue", dpResult.noisyValue());
        response.put("noiseAdded", dpResult.noiseAdded());
        response.put("epsilon", eps);
        response.put("mechanism", dpResult.mechanism());
        response.put("dataset", req.dataset());
        response.put("remainingEpsilon", updatedUser.getRemainingEpsilon());
        response.put("queryCount", updatedUser.getQueryCount());
        response.put("executionTimeMs", elapsedMs);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/privacy/check-budget")
    public ResponseEntity<Map<String, Object>> checkBudget(
            @AuthenticationPrincipal UserDetails principal,
            @RequestBody CheckBudgetRequest req) {
        User currentUser = getCurrentUser(principal);
        User targetUser = currentUser;
        if (req.userId() != null && !req.userId().isBlank() && "ADMIN".equalsIgnoreCase(currentUser.getRole())) {
            targetUser = userRepository.findByUserCodeIgnoreCase(req.userId().trim()).orElse(currentUser);
        }

        double reqEps = req.requestedEpsilon() != null ? req.requestedEpsilon() : targetUser.getDefaultEpsilon();
        PrivacyBudgetService.BudgetCheckResult res = budgetService.checkBudget(targetUser, reqEps, req.queryNumber());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("message", res.message());
        body.put("allowed", res.allowed());
        body.put("remainingEpsilon", res.remainingEpsilon());
        body.put("queryCount", res.queryCount());
        body.put("maxQueries", res.maxQueries());
        return ResponseEntity.ok(body);
    }

    @GetMapping("/privacy/budget")
    public ResponseEntity<AuthDtos.UserSummary> getBudget(@AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.ok(AuthController.toSummary(getCurrentUser(principal)));
    }

    @PutMapping("/privacy/settings")
    public ResponseEntity<AuthDtos.UserSummary> updateSettings(
            @AuthenticationPrincipal UserDetails principal,
            @RequestBody UpdateSettingsRequest req) {
        User user = getCurrentUser(principal);
        User updated = budgetService.updateSettings(user, req.defaultEpsilon(), req.preferredMechanism());
        auditService.log(updated.getId(), "PRIVACY_SETTINGS_UPDATED", "CONFIG",
                updated.getPreferredMechanism(), 0.0, 0.0, 0.0, null,
                "Default epsilon=" + updated.getDefaultEpsilon() + ", mechanism=" + updated.getPreferredMechanism());
        return ResponseEntity.ok(AuthController.toSummary(updated));
    }

    @PostMapping("/admin/reset-budget")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AuthDtos.UserSummary> adminResetBudget(@RequestBody AdminResetRequest req) {
        User target = userRepository.findByUserCodeIgnoreCase(req.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Target user not found"));
        User updated = budgetService.resetUserBudget(target, req.maxEpsilonBudget(), req.maxQueries());
        auditService.log(updated.getId(), "ADMIN_BUDGET_RESET", "ADMIN", "NONE",
                0.0, 0.0, 0.0, null, "Administrator reset privacy budget for " + updated.getUserCode());
        return ResponseEntity.ok(AuthController.toSummary(updated));
    }

    private User getCurrentUser(UserDetails principal) {
        return userRepository.findByEmailIgnoreCase(principal.getUsername())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
