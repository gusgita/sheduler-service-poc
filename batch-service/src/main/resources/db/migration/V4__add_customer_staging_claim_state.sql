ALTER TABLE customer_staging
    ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'NEW',
    ADD COLUMN claim_token VARCHAR(64) NULL,
    ADD COLUMN claimed_at TIMESTAMP NULL,
    ADD COLUMN error_message VARCHAR(500) NULL;

UPDATE customer_staging
SET status = CASE WHEN processed = 1 THEN 'DONE' ELSE 'NEW' END,
    claim_token = NULL,
    claimed_at = NULL,
    error_message = NULL;

CREATE INDEX idx_customer_staging_status_id ON customer_staging (status, id);
CREATE INDEX idx_customer_staging_claim_token ON customer_staging (claim_token);
