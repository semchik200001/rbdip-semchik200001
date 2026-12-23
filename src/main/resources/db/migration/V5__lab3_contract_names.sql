-- Run only after every instance reads and writes the split columns.
DROP TRIGGER customer_names ON customers;
DROP FUNCTION sync_customer_names();
ALTER TABLE customers DROP COLUMN full_name;
