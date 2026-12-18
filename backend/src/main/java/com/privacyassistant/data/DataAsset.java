package com.privacyassistant.data;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "data_assets")
public class DataAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "dataset_name", nullable = false, length = 120)
    private String datasetName;

    @Column(nullable = false, length = 64)
    private String category;

    @Column(name = "encrypted_payload", nullable = false, columnDefinition = "TEXT")
    private String encryptedPayload;

    @Column(name = "record_count", nullable = false)
    private int recordCount;

    @Column(name = "sensitivity_score", nullable = false)
    private double sensitivityScore = 1.0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public DataAsset() {}

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getDatasetName() { return datasetName; }
    public void setDatasetName(String datasetName) { this.datasetName = datasetName; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getEncryptedPayload() { return encryptedPayload; }
    public void setEncryptedPayload(String encryptedPayload) { this.encryptedPayload = encryptedPayload; }
    public int getRecordCount() { return recordCount; }
    public void setRecordCount(int recordCount) { this.recordCount = recordCount; }
    public double getSensitivityScore() { return sensitivityScore; }
    public void setSensitivityScore(double sensitivityScore) { this.sensitivityScore = sensitivityScore; }
    public Instant getCreatedAt() { return createdAt; }
}
