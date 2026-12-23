-- Use the same split rule for existing rows and concurrent legacy writes.
UPDATE customers SET full_name = full_name WHERE first_name IS NULL;
ALTER TABLE customers ALTER COLUMN first_name SET NOT NULL, ALTER COLUMN last_name SET NOT NULL;
ALTER TABLE customers ADD CONSTRAINT customer_parts
    UNIQUE NULLS NOT DISTINCT (first_name, last_name, address, phone);
