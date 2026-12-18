package com.privacyassistant.data;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PrivacyPolicyRepository extends JpaRepository<PrivacyPolicy, Long> {
    List<PrivacyPolicy> findByOwnerUserIdOrderByUpdatedAtDesc(Long ownerUserId);
    Optional<PrivacyPolicy> findByOwnerUserIdAndGranteeIdentifierIgnoreCaseAndResourceNameIgnoreCase(
            Long ownerUserId, String granteeIdentifier, String resourceName);
}
