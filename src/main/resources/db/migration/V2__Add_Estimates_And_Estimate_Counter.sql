-- Add estimate_counter to shops for sequential estimate number generation
ALTER TABLE shops ADD COLUMN IF NOT EXISTS estimate_counter BIGINT NOT NULL DEFAULT 0;

-- Add missing columns to suppliers (contact_person, outstanding_payable, active)
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS contact_person      VARCHAR(100);
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS outstanding_payable NUMERIC(14,2) NOT NULL DEFAULT 0;
ALTER TABLE suppliers ADD COLUMN IF NOT EXISTS active              BOOLEAN       NOT NULL DEFAULT TRUE;

-- Fix purchase_items column names to match entity mapping
ALTER TABLE purchase_items DROP   COLUMN IF EXISTS shop_id;
ALTER TABLE purchase_items DROP   COLUMN IF EXISTS created_at;
ALTER TABLE purchase_items RENAME COLUMN purchase_price TO unit_price;
ALTER TABLE purchase_items RENAME COLUMN tax_pct        TO gst_percent;
ALTER TABLE purchase_items RENAME COLUMN tax_amount     TO gst_amount;
ALTER TABLE purchase_items ALTER  COLUMN product_id DROP NOT NULL;
ALTER TABLE purchase_items ALTER  COLUMN unit       DROP NOT NULL;
ALTER TABLE purchase_items ALTER  COLUMN unit       DROP DEFAULT;

-- Fix purchases table: align columns with entity mapping
ALTER TABLE purchases ADD    COLUMN IF NOT EXISTS supplier_name   VARCHAR(150);
ALTER TABLE purchases ADD    COLUMN IF NOT EXISTS supplier_mobile VARCHAR(15);
ALTER TABLE purchases ADD    COLUMN IF NOT EXISTS total_gst       NUMERIC(14,2) NOT NULL DEFAULT 0;
ALTER TABLE purchases ADD    COLUMN IF NOT EXISTS grand_total     NUMERIC(14,2) NOT NULL DEFAULT 0;
ALTER TABLE purchases ADD    COLUMN IF NOT EXISTS payment_mode    VARCHAR(20);
ALTER TABLE purchases DROP   COLUMN IF EXISTS discount_amount;
ALTER TABLE purchases DROP   COLUMN IF EXISTS tax_amount;
ALTER TABLE purchases DROP   COLUMN IF EXISTS total_amount;
ALTER TABLE purchases DROP   COLUMN IF EXISTS payment_status;
ALTER TABLE purchases ALTER  COLUMN subtotal     TYPE NUMERIC(14,2);
ALTER TABLE purchases ALTER  COLUMN paid_amount  TYPE NUMERIC(14,2);
ALTER TABLE purchases ALTER  COLUMN balance_amount TYPE NUMERIC(14,2);

-- Fix expense_categories: add icon and active columns
ALTER TABLE expense_categories ADD COLUMN IF NOT EXISTS icon   VARCHAR(10);
ALTER TABLE expense_categories ADD COLUMN IF NOT EXISTS active BOOLEAN NOT NULL DEFAULT TRUE;

-- Fix expenses: rename payment_method → payment_mode, extend description, add receipt_url
ALTER TABLE expenses RENAME COLUMN payment_method TO payment_mode;
ALTER TABLE expenses ALTER  COLUMN description TYPE VARCHAR(500);
ALTER TABLE expenses ALTER  COLUMN amount      TYPE NUMERIC(14,2);
ALTER TABLE expenses ADD    COLUMN IF NOT EXISTS receipt_url VARCHAR(500);

-- Estimates (quotations before converting to invoices)
CREATE TABLE estimates (
    id                      UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id                 UUID         NOT NULL REFERENCES shops(id),
    customer_id             UUID         REFERENCES customers(id),
    estimate_number         VARCHAR(50)  NOT NULL,
    estimate_date           DATE         NOT NULL,
    valid_until             DATE,
    customer_name           VARCHAR(150),
    customer_mobile         VARCHAR(15),
    subtotal                NUMERIC(14,2) NOT NULL DEFAULT 0,
    discount_amount         NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_gst               NUMERIC(14,2) NOT NULL DEFAULT 0,
    grand_total             NUMERIC(14,2) NOT NULL DEFAULT 0,
    status                  VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    converted_to_invoice_id UUID,
    gst_invoice             BOOLEAN      NOT NULL DEFAULT FALSE,
    notes                   TEXT,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by              VARCHAR(100),
    updated_by              VARCHAR(100),
    deleted                 BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_estimates_shop_id ON estimates(shop_id);
CREATE INDEX idx_estimates_date    ON estimates(shop_id, estimate_date);

-- Estimate line items
CREATE TABLE estimate_items (
    id               UUID          PRIMARY KEY DEFAULT uuid_generate_v4(),
    estimate_id      UUID          NOT NULL REFERENCES estimates(id) ON DELETE CASCADE,
    product_id       UUID          REFERENCES products(id),
    product_name     VARCHAR(200)  NOT NULL,
    unit             VARCHAR(20),
    barcode          VARCHAR(50),
    quantity         NUMERIC(14,3) NOT NULL,
    unit_price       NUMERIC(14,2) NOT NULL,
    discount_percent NUMERIC(5,2)  NOT NULL DEFAULT 0,
    discount_amount  NUMERIC(14,2) NOT NULL DEFAULT 0,
    taxable_amount   NUMERIC(14,2) NOT NULL DEFAULT 0,
    gst_percent      NUMERIC(5,2)  NOT NULL DEFAULT 0,
    cgst             NUMERIC(14,2) NOT NULL DEFAULT 0,
    sgst             NUMERIC(14,2) NOT NULL DEFAULT 0,
    igst             NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_amount     NUMERIC(14,2) NOT NULL
);

CREATE INDEX idx_estimate_items_estimate_id ON estimate_items(estimate_id);
