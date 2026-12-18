package com.privacyassistant.data;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DataAssetRepository extends JpaRepository<DataAsset, Long> {
    List<DataAsset> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<DataAsset> findFirstByUserIdAndDatasetNameIgnoreCase(Long userId, String datasetName);
    Optional<DataAsset> findFirstByDatasetNameIgnoreCase(String datasetName);
    List<DataAsset> findByUserIdAndDatasetNameContainingIgnoreCase(Long userId, String keyword);
}
