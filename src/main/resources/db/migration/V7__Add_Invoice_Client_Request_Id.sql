ALTER TABLE invoices ADD COLUMN client_request_id VARCHAR(64);

CREATE UNIQUE INDEX uq_invoices_shop_client_request_id
    ON invoices (shop_id, client_request_id)
    WHERE client_request_id IS NOT NULL;
