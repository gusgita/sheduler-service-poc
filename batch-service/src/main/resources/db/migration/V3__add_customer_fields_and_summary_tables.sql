-- Add new fields to customer_staging
ALTER TABLE customer_staging
    ADD COLUMN username VARCHAR(100) NULL,
    ADD COLUMN sex     VARCHAR(1)      NULL,
    ADD COLUMN address VARCHAR(300) NULL;

-- Add new fields to customer
ALTER TABLE customer
    ADD COLUMN username VARCHAR(100) NULL,
    ADD COLUMN sex     VARCHAR(1)      NULL,
    ADD COLUMN address VARCHAR(300) NULL;

-- Summary: username + email per customer
CREATE TABLE IF NOT EXISTS customer_username_email_summary (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    external_id VARCHAR(100) NOT NULL,
    username    VARCHAR(100),
    email       VARCHAR(150) NOT NULL,
    run_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

-- Summary: gender count
CREATE TABLE IF NOT EXISTS customer_gender_summary (
    id     BIGINT NOT NULL AUTO_INCREMENT,
    sex    VARCHAR(1) NOT NULL,
    cnt    BIGINT NOT NULL DEFAULT 0,
    run_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);

-- Summary: full name + address per customer
CREATE TABLE IF NOT EXISTS customer_fullname_address_summary (
    id          BIGINT NOT NULL AUTO_INCREMENT,
    external_id VARCHAR(100) NOT NULL,
    full_name   VARCHAR(150) NOT NULL,
    address     VARCHAR(300),
    run_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
);
