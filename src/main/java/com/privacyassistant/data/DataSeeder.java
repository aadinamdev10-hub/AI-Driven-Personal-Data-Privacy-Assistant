package com.privacyassistant.data;

import com.privacyassistant.audit.AuditService;
import com.privacyassistant.common.AesEncryptionService;
import com.privacyassistant.user.User;
import com.privacyassistant.user.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Seeds initial user, administrator account, and 5 AES-256-GCM encrypted personal datasets
 * (including health_records with 120 rows and default privacy policy).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DataAssetRepository dataAssetRepository;
    private final PrivacyPolicyRepository privacyPolicyRepository;
    private final AesEncryptionService aesEncryptionService;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public DataSeeder(UserRepository userRepository,
                      DataAssetRepository dataAssetRepository,
                      PrivacyPolicyRepository privacyPolicyRepository,
                      AesEncryptionService aesEncryptionService,
                      PasswordEncoder passwordEncoder,
                      AuditService auditService) {
        this.userRepository = userRepository;
        this.dataAssetRepository = dataAssetRepository;
        this.privacyPolicyRepository = privacyPolicyRepository;
        this.aesEncryptionService = aesEncryptionService;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        User primaryUser = new User();
        primaryUser.setUserCode("USR101");
        primaryUser.setName("Aadi Namdev");
        primaryUser.setEmail("aadinamdev7@gmail.com");
        primaryUser.setPasswordHash(passwordEncoder.encode("Secure@123"));
        primaryUser.setRole("USER");
        primaryUser.setMaxEpsilonBudget(10.0);
        primaryUser.setDefaultEpsilon(1.0);
        primaryUser.setMaxQueries(50);
        primaryUser = userRepository.save(primaryUser);

        User adminUser = new User();
        adminUser.setUserCode("ADM001");
        adminUser.setName("Privacy Administrator");
        adminUser.setEmail("admin@privacyassistant.local");
        adminUser.setPasswordHash(passwordEncoder.encode("Admin@123"));
        adminUser.setRole("ADMIN");
        adminUser.setMaxEpsilonBudget(50.0);
        adminUser.setDefaultEpsilon(1.0);
        adminUser.setMaxQueries(500);
        userRepository.save(adminUser);

        // Seed 5 encrypted datasets for primaryUser (including health_records with 120 rows)
        seedDataset(primaryUser.getId(), "health_records", "Healthcare", 120, 0.9, "heartRate", 72);
        seedDataset(primaryUser.getId(), "financial_data", "Finance", 45, 0.95, "amount", 4250);
        seedDataset(primaryUser.getId(), "academic_profile", "Education", 18, 0.7, "score", 90);
        seedDataset(primaryUser.getId(), "fitness_activity", "Telemetry", 84, 0.6, "steps", 8400);
        seedDataset(primaryUser.getId(), "location_history", "Geolocation", 60, 0.85, "durationMin", 35);

        PrivacyPolicy initialPolicy = new PrivacyPolicy();
        initialPolicy.setOwnerUserId(primaryUser.getId());
        initialPolicy.setGranteeIdentifier("analytics_service");
        initialPolicy.setResourceName("health_records");
        initialPolicy.setStatus("GRANTED");
        initialPolicy.setConditions("DP epsilon <= 1.0 required");
        privacyPolicyRepository.save(initialPolicy);

        auditService.log(primaryUser.getId(), "SYSTEM_SEED", "INIT", "AES-256-GCM",
                0.0, 0.0, 0.0, null, "Initialized 5 encrypted personal datasets and default privacy policy");
    }

    private void seedDataset(Long userId, String name, String category, int count,
                             double sensitivity, String metricField, int baseValue) {
        List<Map<String, Object>> rows = new ArrayList<>(count);
        for (int i = 1; i <= count; i++) {
            rows.add(Map.of("id", i, metricField, baseValue + (i % 15)));
        }
        String json = "[" + rows.stream()
                .map(r -> "{\"id\":" + r.get("id") + ",\"" + metricField + "\":" + r.get(metricField) + "}")
                .reduce((a, b) -> a + "," + b)
                .orElse("") + "]";

        DataAsset asset = new DataAsset();
        asset.setUserId(userId);
        asset.setDatasetName(name);
        asset.setCategory(category);
        asset.setEncryptedPayload(aesEncryptionService.encrypt(json));
        asset.setRecordCount(count);
        asset.setSensitivityScore(sensitivity);
        dataAssetRepository.save(asset);
    }
}
