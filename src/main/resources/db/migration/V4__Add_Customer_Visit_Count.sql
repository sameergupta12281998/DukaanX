ALTER TABLE customers ADD COLUMN visit_count INTEGER NOT NULL DEFAULT 0;

UPDATE customers c
SET visit_count = COALESCE((
    SELECT COUNT(*) FROM invoices i
    WHERE i.customer_id = c.id AND i.deleted = false
), 0);
