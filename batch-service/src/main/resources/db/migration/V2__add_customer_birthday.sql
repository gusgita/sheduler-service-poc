ALTER TABLE customer_staging
    ADD COLUMN birthday DATE NULL;

ALTER TABLE customer
    ADD COLUMN birthday DATE NULL;
