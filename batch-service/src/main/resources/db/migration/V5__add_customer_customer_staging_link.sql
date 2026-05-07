ALTER TABLE customer
    ADD COLUMN customer_staging_id BIGINT NULL;

CREATE INDEX idx_customer_customer_staging_id
    ON customer (customer_staging_id);

ALTER TABLE customer
    ADD CONSTRAINT fk_customer_customer_staging
    FOREIGN KEY (customer_staging_id)
    REFERENCES customer_staging (id);