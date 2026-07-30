-- ============================================================
-- Fix invoices table: V1 columns never matched the Invoice entity
-- (unlike purchases/suppliers/expenses which V2 already fixed)
-- ============================================================
ALTER TABLE invoices DROP COLUMN IF EXISTS invoice_type;
ALTER TABLE invoices DROP COLUMN IF EXISTS discount_type;
ALTER TABLE invoices DROP COLUMN IF EXISTS discount_value;
ALTER TABLE invoices DROP COLUMN IF EXISTS round_off;
ALTER TABLE invoices DROP COLUMN IF EXISTS pdf_url;
ALTER TABLE invoices DROP COLUMN IF EXISTS archived;
ALTER TABLE invoices DROP COLUMN IF EXISTS payment_status;

ALTER TABLE invoices RENAME COLUMN cgst_amount    TO cgst;
ALTER TABLE invoices RENAME COLUMN sgst_amount    TO sgst;
ALTER TABLE invoices RENAME COLUMN igst_amount    TO igst;
ALTER TABLE invoices RENAME COLUMN total_tax      TO total_gst;
ALTER TABLE invoices RENAME COLUMN total_amount   TO grand_total;
ALTER TABLE invoices RENAME COLUMN payment_method TO payment_mode;
ALTER TABLE invoices RENAME COLUMN is_gst_invoice  TO gst_invoice;

ALTER TABLE invoices ADD COLUMN IF NOT EXISTS customer_name    VARCHAR(150) NOT NULL DEFAULT 'Walk-in Customer';
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS customer_mobile  VARCHAR(15);
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS customer_gst     VARCHAR(20);
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS place_of_supply  VARCHAR(100);
ALTER TABLE invoices ADD COLUMN IF NOT EXISTS deletion_reason  VARCHAR(500);

ALTER TABLE invoices ALTER COLUMN subtotal        TYPE NUMERIC(14,2);
ALTER TABLE invoices ALTER COLUMN discount_amount TYPE NUMERIC(14,2);
ALTER TABLE invoices ALTER COLUMN taxable_amount  TYPE NUMERIC(14,2);
ALTER TABLE invoices ALTER COLUMN cgst            TYPE NUMERIC(14,2);
ALTER TABLE invoices ALTER COLUMN sgst            TYPE NUMERIC(14,2);
ALTER TABLE invoices ALTER COLUMN igst            TYPE NUMERIC(14,2);
ALTER TABLE invoices ALTER COLUMN total_gst       TYPE NUMERIC(14,2);
ALTER TABLE invoices ALTER COLUMN grand_total     TYPE NUMERIC(14,2);
ALTER TABLE invoices ALTER COLUMN paid_amount     TYPE NUMERIC(14,2);
ALTER TABLE invoices ALTER COLUMN balance_amount  TYPE NUMERIC(14,2);

-- ============================================================
-- Fix invoice_items table to match InvoiceItem entity
-- ============================================================
ALTER TABLE invoice_items DROP COLUMN IF EXISTS shop_id;
ALTER TABLE invoice_items DROP COLUMN IF EXISTS sku;
ALTER TABLE invoice_items DROP COLUMN IF EXISTS hsn_code;
ALTER TABLE invoice_items DROP COLUMN IF EXISTS created_at;
ALTER TABLE invoice_items DROP COLUMN IF EXISTS cgst_pct;
ALTER TABLE invoice_items DROP COLUMN IF EXISTS sgst_pct;
ALTER TABLE invoice_items DROP COLUMN IF EXISTS igst_pct;
ALTER TABLE invoice_items DROP COLUMN IF EXISTS tax_amount;

ALTER TABLE invoice_items RENAME COLUMN discount_pct   TO discount_percent;
ALTER TABLE invoice_items RENAME COLUMN gst_percentage TO gst_percent;

ALTER TABLE invoice_items ADD COLUMN IF NOT EXISTS cgst NUMERIC(14,2) NOT NULL DEFAULT 0;
ALTER TABLE invoice_items ADD COLUMN IF NOT EXISTS sgst NUMERIC(14,2) NOT NULL DEFAULT 0;
ALTER TABLE invoice_items ADD COLUMN IF NOT EXISTS igst NUMERIC(14,2) NOT NULL DEFAULT 0;

ALTER TABLE invoice_items ALTER COLUMN product_id      DROP NOT NULL;
ALTER TABLE invoice_items ALTER COLUMN quantity        TYPE NUMERIC(14,3);
ALTER TABLE invoice_items ALTER COLUMN unit_price       TYPE NUMERIC(14,2);
ALTER TABLE invoice_items ALTER COLUMN discount_percent TYPE NUMERIC(5,2);
ALTER TABLE invoice_items ALTER COLUMN discount_amount  TYPE NUMERIC(14,2);
ALTER TABLE invoice_items ALTER COLUMN taxable_amount   TYPE NUMERIC(14,2);
ALTER TABLE invoice_items ALTER COLUMN gst_percent      TYPE NUMERIC(5,2);
ALTER TABLE invoice_items ALTER COLUMN total_amount     TYPE NUMERIC(14,2);

-- ============================================================
-- Place of supply on estimates (for IGST vs CGST/SGST determination)
-- ============================================================
ALTER TABLE estimates ADD COLUMN IF NOT EXISTS place_of_supply VARCHAR(100);

-- ============================================================
-- Fix customer_ledger table to match CustomerLedger entity
-- ============================================================
ALTER TABLE customer_ledger RENAME COLUMN type          TO transaction_type;
ALTER TABLE customer_ledger RENAME COLUMN balance_after  TO balance;
ALTER TABLE customer_ledger RENAME COLUMN note           TO description;

ALTER TABLE customer_ledger ADD COLUMN IF NOT EXISTS payment_mode VARCHAR(20);

ALTER TABLE customer_ledger ALTER COLUMN amount      TYPE NUMERIC(14,2);
ALTER TABLE customer_ledger ALTER COLUMN balance     TYPE NUMERIC(14,2);
ALTER TABLE customer_ledger ALTER COLUMN description TYPE VARCHAR(500);

-- ============================================================
-- Fix customers table to match Customer entity
-- ============================================================
ALTER TABLE customers ADD COLUMN IF NOT EXISTS state          VARCHAR(100);
ALTER TABLE customers ADD COLUMN IF NOT EXISTS pincode        VARCHAR(10);
ALTER TABLE customers ADD COLUMN IF NOT EXISTS total_purchase NUMERIC(14,2) NOT NULL DEFAULT 0;
ALTER TABLE customers ADD COLUMN IF NOT EXISTS notes          TEXT;
ALTER TABLE customers ADD COLUMN IF NOT EXISTS active         BOOLEAN NOT NULL DEFAULT TRUE;

ALTER TABLE customers ALTER COLUMN gst_number          TYPE VARCHAR(20);
ALTER TABLE customers ALTER COLUMN outstanding_balance TYPE NUMERIC(14,2);

-- ============================================================
-- Purchase Returns
-- ============================================================
CREATE TABLE purchase_returns (
    id                UUID          PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id           UUID          NOT NULL REFERENCES shops(id),
    purchase_id       UUID          NOT NULL REFERENCES purchases(id),
    supplier_id       UUID          REFERENCES suppliers(id),
    return_number     VARCHAR(50)   NOT NULL,
    return_date       DATE          NOT NULL,
    supplier_name     VARCHAR(150),
    reason            VARCHAR(500),
    subtotal          NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_gst         NUMERIC(14,2) NOT NULL DEFAULT 0,
    grand_total       NUMERIC(14,2) NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by        VARCHAR(100),
    updated_by        VARCHAR(100),
    deleted           BOOLEAN       NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_purchase_return_shop     ON purchase_returns(shop_id);
CREATE INDEX idx_purchase_return_purchase ON purchase_returns(purchase_id);
CREATE UNIQUE INDEX idx_purchase_return_number ON purchase_returns(shop_id, return_number);

CREATE TABLE purchase_return_items (
    id                UUID          PRIMARY KEY DEFAULT uuid_generate_v4(),
    purchase_return_id UUID         NOT NULL REFERENCES purchase_returns(id) ON DELETE CASCADE,
    purchase_item_id   UUID         REFERENCES purchase_items(id),
    product_id         UUID         REFERENCES products(id),
    product_name       VARCHAR(200) NOT NULL,
    unit                VARCHAR(20),
    quantity            NUMERIC(14,3) NOT NULL,
    unit_price          NUMERIC(14,2) NOT NULL,
    gst_percent         NUMERIC(5,2)  NOT NULL DEFAULT 0,
    gst_amount          NUMERIC(14,2) NOT NULL DEFAULT 0,
    total_amount        NUMERIC(14,2) NOT NULL
);

CREATE INDEX idx_purchase_return_item_return ON purchase_return_items(purchase_return_id);
