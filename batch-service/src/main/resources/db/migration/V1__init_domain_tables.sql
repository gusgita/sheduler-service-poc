CREATE TABLE IF NOT EXISTS customer_staging (
    id BIGINT NOT NULL AUTO_INCREMENT,
    external_id VARCHAR(100) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) NOT NULL,
    processed BIT(1) NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_customer_staging_external_id (external_id)
);

CREATE TABLE IF NOT EXISTS customer (
    id BIGINT NOT NULL AUTO_INCREMENT,
    external_id VARCHAR(100) NOT NULL,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_customer_external_id (external_id),
    UNIQUE KEY uk_customer_email (email)
);

CREATE TABLE IF NOT EXISTS job_audit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    job_name VARCHAR(120) NOT NULL,
    status VARCHAR(40) NOT NULL,
    message VARCHAR(500),
    triggered_by VARCHAR(120),
    started_at TIMESTAMP NOT NULL,
    finished_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    KEY idx_job_audit_job_name_started_at (job_name, started_at)
);
