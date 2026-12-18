package com.privacyassistant.audit;

import com.privacyassistant.common.ApiException;
import com.privacyassistant.privacy.MembershipAttackSimulator;
import com.privacyassistant.user.User;
import com.privacyassistant.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuditAndSecurityController {

    private final AuditService auditService;
    private final MembershipAttackSimulator miaSimulator;
    private final UserRepository userRepository;
    private final String aiProvider;

    public AuditAndSecurityController(AuditService auditService,
                                      MembershipAttackSimulator miaSimulator,
                                      UserRepository userRepository,
                                      @Value("${app.ai.provider:local}") String aiProvider) {
        this.auditService = auditService;
        this.miaSimulator = miaSimulator;
        this.userRepository = userRepository;
        this.aiProvider = aiProvider;
    }

    public record MiaRequest(Integer observations, Double epsilon) {}

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "aiProvider", aiProvider,
                "dpEngine", "Pure-Java Laplace & Gaussian"
        ));
    }

    @GetMapping("/audit/logs")
    public ResponseEntity<List<AuditLog>> listAuditLogs(@AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.ok(auditService.getLogsForUser(getCurrentUser(principal)));
    }

    @GetMapping("/audit/generate-report")
    public ResponseEntity<?> generateReport(
            @AuthenticationPrincipal UserDetails principal,
            @RequestParam(defaultValue = "false") boolean download) {
        User user = getCurrentUser(principal);
        if (download) {
            byte[] pdf = auditService.generatePdfReport(user);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=audit_report.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdf);
        }
        return ResponseEntity.ok(Map.of(
                "report", "audit_report.pdf",
                "status", "Generated",
                "downloadUrl", "/api/audit/generate-report?download=true",
                "totalEvents", auditService.getLogsForUser(user).size()
        ));
    }

    @PostMapping("/security/membership-attack-test")
    public ResponseEntity<MembershipAttackSimulator.SimulationResponse> runMembershipInferenceTest(
            @AuthenticationPrincipal UserDetails principal,
            @RequestBody(required = false) MiaRequest req) {
        User user = getCurrentUser(principal);
        int observations = (req != null && req.observations() != null) ? req.observations() : 1000;
        double epsilon = (req != null && req.epsilon() != null) ? req.epsilon() : 0.5;
        MembershipAttackSimulator.SimulationResponse res = miaSimulator.runSimulation(observations, epsilon);

        auditService.log(user.getId(), "MIA_SECURITY_SIMULATION", "ADVERSARIAL_TEST", "LAPLACE",
                0.0, 0.0, 0.0, res.attackAccuracyValue(),
                "Simulated " + observations + " MIA observations at epsilon=" + epsilon + " -> accuracy=" + res.attackAccuracy());
        return ResponseEntity.ok(res);
    }

    @GetMapping("/system/performance-test")
    public ResponseEntity<Map<String, Object>> systemTelemetry(@AuthenticationPrincipal UserDetails principal) {
        User user = getCurrentUser(principal);
        long t0 = System.nanoTime();
        long eventCount = auditService.getLogsForUser(user).size();
        long dbMs = Math.max(1L, (System.nanoTime() - t0) / 1_000_000L);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "HEALTHY");
        body.put("aiProvider", aiProvider);
        body.put("dbLatencyMs", dbMs);
        body.put("dpOverheadMs", 1);
        body.put("recordedAuditEvents", eventCount);
        body.put("jvmMemoryUsedMb", (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024 * 1024));
        return ResponseEntity.ok(body);
    }

    private User getCurrentUser(UserDetails principal) {
        return userRepository.findByEmailIgnoreCase(principal.getUsername())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
