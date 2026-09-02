CREATE TABLE product_batches (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id         UUID NOT NULL REFERENCES shops(id),
    product_id      UUID NOT NULL REFERENCES products(id),
    batch_number    VARCHAR(100),
    expiry_date     DATE NOT NULL,
    quantity        NUMERIC(14,3) NOT NULL,
    purchase_id     UUID,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_product_batch_product_id ON product_batches(product_id);
CREATE INDEX idx_product_batch_shop_id ON product_batches(shop_id);
CREATE INDEX idx_product_batch_expiry_date ON product_batches(expiry_date);

ALTER TABLE purchase_items ADD COLUMN batch_number VARCHAR(100);
ALTER TABLE purchase_items ADD COLUMN expiry_date DATE;
