package com.privacyassistant.data;

import com.privacyassistant.common.ApiException;
import com.privacyassistant.user.User;
import com.privacyassistant.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class GovernanceController {

    private final DataGovernanceService dataGovernanceService;
    private final UserRepository userRepository;

    public GovernanceController(DataGovernanceService dataGovernanceService, UserRepository userRepository) {
        this.dataGovernanceService = dataGovernanceService;
        this.userRepository = userRepository;
    }

    public record UploadDatasetRequest(
            @NotBlank String datasetName,
            @NotBlank String category,
            @NotEmpty List<Map<String, Object>> records,
            Double sensitivityScore
    ) {}

    public record AccessManageRequest(
            @NotBlank String action,
            @NotBlank String userId,
            @NotBlank String resource,
            String conditions,
            Integer durationDays
    ) {}

    public record SearchRequest(
            @NotBlank String query
    ) {}

    @GetMapping("/data/assets")
    public ResponseEntity<List<DataGovernanceService.DataAssetView>> listDatasets(
            @AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.ok(dataGovernanceService.listUserAssets(getCurrentUser(principal)));
    }

    @PostMapping("/data/assets")
    public ResponseEntity<DataGovernanceService.DataAssetView> uploadDataset(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody UploadDatasetRequest req) {
        double sensitivity = req.sensitivityScore() != null ? req.sensitivityScore() : 0.8;
        return ResponseEntity.ok(dataGovernanceService.uploadDataset(
                getCurrentUser(principal), req.datasetName(), req.category(), req.records(), sensitivity));
    }

    @DeleteMapping("/data/assets/{id}")
    public ResponseEntity<Map<String, String>> deleteDataset(
            @AuthenticationPrincipal UserDetails principal,
            @PathVariable Long id) {
        dataGovernanceService.deleteDataset(getCurrentUser(principal), id);
        return ResponseEntity.ok(Map.of("message", "Dataset erased under GDPR Right to Erasure"));
    }

    @PutMapping("/access-control/manage")
    public ResponseEntity<Map<String, Object>> manageAccess(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody AccessManageRequest req) {
        PrivacyPolicy policy = dataGovernanceService.manageAccess(
                getCurrentUser(principal), req.action(), req.userId(), req.resource(),
                req.conditions(), req.durationDays());
        String verb = "GRANTED".equals(policy.getStatus()) ? "granted" : "revoked";
        return ResponseEntity.ok(Map.of(
                "message", "Access " + verb + " successfully",
                "policy", policy
        ));
    }

    @GetMapping("/access-control/policies")
    public ResponseEntity<List<PrivacyPolicy>> listPolicies(@AuthenticationPrincipal UserDetails principal) {
        return ResponseEntity.ok(dataGovernanceService.listPolicies(getCurrentUser(principal)));
    }

    @PostMapping("/database/search")
    public ResponseEntity<List<DataGovernanceService.DataAssetView>> safeSearch(
            @AuthenticationPrincipal UserDetails principal,
            @Valid @RequestBody SearchRequest req) {
        return ResponseEntity.ok(dataGovernanceService.safeSearch(getCurrentUser(principal), req.query()));
    }

    private User getCurrentUser(UserDetails principal) {
        return userRepository.findByEmailIgnoreCase(principal.getUsername())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
