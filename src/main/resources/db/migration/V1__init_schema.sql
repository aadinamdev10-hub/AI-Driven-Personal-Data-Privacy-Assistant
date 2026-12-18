CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    user_code VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'USER',
    max_epsilon_budget DOUBLE PRECISION NOT NULL DEFAULT 10.0,
    spent_epsilon DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    default_epsilon DOUBLE PRECISION NOT NULL DEFAULT 1.0,
    query_count INTEGER NOT NULL DEFAULT 0,
    max_queries INTEGER NOT NULL DEFAULT 50,
    preferred_mechanism VARCHAR(32) NOT NULL DEFAULT 'LAPLACE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE data_assets (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    dataset_name VARCHAR(120) NOT NULL,
    category VARCHAR(64) NOT NULL,
    encrypted_payload TEXT NOT NULL,
    record_count INTEGER NOT NULL DEFAULT 0,
    sensitivity_score DOUBLE PRECISION NOT NULL DEFAULT 1.0,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_data_assets_user_dataset ON data_assets(user_id, dataset_name);

CREATE TABLE privacy_policies (
    id BIGSERIAL PRIMARY KEY,
    owner_user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    grantee_identifier VARCHAR(120) NOT NULL,
    resource_name VARCHAR(120) NOT NULL,
    status VARCHAR(32) NOT NULL,
    conditions TEXT,
    expires_at TIMESTAMP WITH TIME ZONE,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_policy_owner_grantee_resource UNIQUE (owner_user_id, grantee_identifier, resource_name)
);

CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    action VARCHAR(100) NOT NULL,
    query_type VARCHAR(64),
    mechanism VARCHAR(32),
    epsilon_consumed DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    delta_value DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    sensitivity_score DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    risk_score DOUBLE PRECISION,
    details TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_logs_user_created ON audit_logs(user_id, created_at DESC);

CREATE TABLE redaction_history (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    epsilon_used DOUBLE PRECISION NOT NULL,
    true_pii_count INTEGER NOT NULL,
    noisy_risk_score DOUBLE PRECISION NOT NULL,
    detected_entities_json TEXT,
    redacted_text TEXT NOT NULL,
    strict_mode BOOLEAN NOT NULL DEFAULT FALSE,
    ai_provider VARCHAR(32) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
