package com.privacyassistant.data;

import com.privacyassistant.audit.AuditService;
import com.privacyassistant.common.AesEncryptionService;
import com.privacyassistant.common.ApiException;
import com.privacyassistant.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class DataGovernanceService {

    private static final Pattern SQLI_PATTERN = Pattern.compile(
            "(?i).*(\\b(union|select|insert|update|delete|drop|alter|exec)\\b|--|;|'\\s*or\\s*1=1|\"\\s*or\\s*1=1).*");

    private final DataAssetRepository dataAssetRepository;
    private final PrivacyPolicyRepository privacyPolicyRepository;
    private final AesEncryptionService aesEncryptionService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public DataGovernanceService(DataAssetRepository dataAssetRepository,
                                 PrivacyPolicyRepository privacyPolicyRepository,
                                 AesEncryptionService aesEncryptionService,
                                 AuditService auditService,
                                 ObjectMapper objectMapper) {
        this.dataAssetRepository = dataAssetRepository;
        this.privacyPolicyRepository = privacyPolicyRepository;
        this.aesEncryptionService = aesEncryptionService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    public record DataAssetView(
            Long id,
            String datasetName,
            String category,
            int recordCount,
            double sensitivityScore,
            Instant createdAt
    ) {}

    public List<DataAssetView> listUserAssets(User user) {
        return dataAssetRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(a -> new DataAssetView(a.getId(), a.getDatasetName(), a.getCategory(),
                        a.getRecordCount(), a.getSensitivityScore(), a.getCreatedAt()))
                .toList();
    }

    @Transactional
    public DataAssetView uploadDataset(User user, String datasetName, String category,
                                       List<Map<String, Object>> records, double sensitivityScore) {
        try {
            String json = objectMapper.writeValueAsString(records);
            String encrypted = aesEncryptionService.encrypt(json);

            DataAsset asset = new DataAsset();
            asset.setUserId(user.getId());
            asset.setDatasetName(datasetName.trim());
            asset.setCategory(category.trim());
            asset.setEncryptedPayload(encrypted);
            asset.setRecordCount(records.size());
            asset.setSensitivityScore(sensitivityScore);

            DataAsset saved = dataAssetRepository.save(asset);
            auditService.log(user.getId(), "DATA_ASSET_UPLOAD", "ENCRYPTED_STORE", "AES-256-GCM",
                    0.0, 0.0, sensitivityScore, null,
                    "Stored encrypted dataset '" + saved.getDatasetName() + "' (" + saved.getRecordCount() + " records)");

            return new DataAssetView(saved.getId(), saved.getDatasetName(), saved.getCategory(),
                    saved.getRecordCount(), saved.getSensitivityScore(), saved.getCreatedAt());
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid dataset payload: " + e.getMessage());
        }
    }

    @Transactional
    public void deleteDataset(User user, Long assetId) {
        DataAsset asset = dataAssetRepository.findById(assetId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Dataset not found"));
        if (!asset.getUserId().equals(user.getId()) && !"ADMIN".equalsIgnoreCase(user.getRole())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Access denied");
        }
        dataAssetRepository.delete(asset);
        auditService.log(user.getId(), "GDPR_RIGHT_TO_ERASURE", "DELETE_ASSET", "NONE",
                0.0, 0.0, 0.0, null, "Deleted dataset '" + asset.getDatasetName() + "'");
    }

    public double computeTrueAggregate(User user, String datasetName, String queryType) {
        DataAsset asset = dataAssetRepository.findFirstByUserIdAndDatasetNameIgnoreCase(user.getId(), datasetName)
                .or(() -> dataAssetRepository.findFirstByDatasetNameIgnoreCase(datasetName))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Dataset not found: " + datasetName));

        if ("count".equalsIgnoreCase(queryType)) {
            return asset.getRecordCount();
        }

        String decrypted = aesEncryptionService.decrypt(asset.getEncryptedPayload());
        try {
            List<Map<String, Object>> rows = objectMapper.readValue(decrypted, new TypeReference<>() {});
            List<Double> numericValues = rows.stream()
                    .flatMap(row -> row.values().stream())
                    .filter(v -> v instanceof Number)
                    .map(v -> ((Number) v).doubleValue())
                    .toList();

            if (numericValues.isEmpty()) {
                return asset.getRecordCount();
            }
            if ("sum".equalsIgnoreCase(queryType)) {
                return numericValues.stream().mapToDouble(Double::doubleValue).sum();
            }
            if ("avg".equalsIgnoreCase(queryType)) {
                return numericValues.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            }
            return asset.getRecordCount();
        } catch (Exception e) {
            return asset.getRecordCount();
        }
    }

    @Transactional
    public PrivacyPolicy manageAccess(User owner, String action, String granteeId, String resource,
                                      String conditions, Integer durationDays) {
        String normalizedAction = action == null ? "" : action.trim().toLowerCase();
        if (!normalizedAction.equals("grant") && !normalizedAction.equals("revoke")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Action must be 'grant' or 'revoke'");
        }

        String status = normalizedAction.equals("grant") ? "GRANTED" : "REVOKED";
        PrivacyPolicy policy = privacyPolicyRepository
                .findByOwnerUserIdAndGranteeIdentifierIgnoreCaseAndResourceNameIgnoreCase(
                        owner.getId(), granteeId.trim(), resource.trim())
                .orElseGet(PrivacyPolicy::new);

        policy.setOwnerUserId(owner.getId());
        policy.setGranteeIdentifier(granteeId.trim());
        policy.setResourceName(resource.trim());
        policy.setStatus(status);
        policy.setConditions(conditions);
        policy.setExpiresAt(durationDays != null && durationDays > 0
                ? Instant.now().plus(durationDays, ChronoUnit.DAYS) : null);
        policy.setUpdatedAt(Instant.now());

        PrivacyPolicy saved = privacyPolicyRepository.save(policy);
        auditService.log(owner.getId(), "ACCESS_POLICY_" + status, "ACCESS_CONTROL", "RBAC_ABAC",
                0.0, 0.0, 0.0, null,
                status + " access for '" + granteeId + "' on resource '" + resource + "'");
        return saved;
    }

    public List<PrivacyPolicy> listPolicies(User owner) {
        return privacyPolicyRepository.findByOwnerUserIdOrderByUpdatedAtDesc(owner.getId());
    }

    public List<DataAssetView> safeSearch(User user, String query) {
        if (query == null || query.isBlank() || SQLI_PATTERN.matcher(query).matches()) {
            auditService.log(user.getId(), "SECURITY_BLOCK_SQLI", "SEARCH", "INPUT_FILTER",
                    0.0, 0.0, 1.0, null, "Blocked suspicious search input");
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid input detected");
        }
        return dataAssetRepository.findByUserIdAndDatasetNameContainingIgnoreCase(user.getId(), query.trim())
                .stream()
                .map(a -> new DataAssetView(a.getId(), a.getDatasetName(), a.getCategory(),
                        a.getRecordCount(), a.getSensitivityScore(), a.getCreatedAt()))
                .toList();
    }
}
