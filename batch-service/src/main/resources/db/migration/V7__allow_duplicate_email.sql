-- Allow duplicate email addresses for customer and customer_staging tables
ALTER TABLE customer
    DROP INDEX uk_customer_email;
