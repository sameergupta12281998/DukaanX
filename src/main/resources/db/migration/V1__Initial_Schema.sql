-- ============================================================
-- DukaanX - Initial Database Schema
-- ============================================================

-- Extensions
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS "pg_trgm";

-- ============================================================
-- USERS
-- ============================================================
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    username        VARCHAR(50)  NOT NULL UNIQUE,
    email           VARCHAR(150) UNIQUE,
    mobile          VARCHAR(15)  NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,
    role            VARCHAR(20)  NOT NULL DEFAULT 'SHOP_OWNER',
    enabled         BOOLEAN      NOT NULL DEFAULT TRUE,
    email_verified  BOOLEAN      NOT NULL DEFAULT FALSE,
    mobile_verified BOOLEAN      NOT NULL DEFAULT FALSE,
    last_login_at       TIMESTAMPTZ,
    password_changed_at TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    deleted         BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_email    ON users(email);
CREATE INDEX idx_users_mobile   ON users(mobile);
CREATE INDEX idx_users_role     ON users(role);

-- ============================================================
-- SHOPS
-- ============================================================
CREATE TABLE shops (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id         UUID         NOT NULL UNIQUE REFERENCES users(id),
    shop_name       VARCHAR(150) NOT NULL,
    owner_name      VARCHAR(100) NOT NULL,
    business_name   VARCHAR(150),
    gst_number      VARCHAR(15)  UNIQUE,
    pan_number      VARCHAR(10),
    email           VARCHAR(150),
    mobile          VARCHAR(15)  NOT NULL,
    address         TEXT,
    city            VARCHAR(100),
    state           VARCHAR(100),
    pincode         VARCHAR(10),
    logo_url        VARCHAR(500),
    currency        VARCHAR(10)  NOT NULL DEFAULT 'INR',
    timezone        VARCHAR(50)  NOT NULL DEFAULT 'Asia/Kolkata',
    invoice_prefix  VARCHAR(20)  NOT NULL DEFAULT 'INV',
    invoice_counter BIGINT       NOT NULL DEFAULT 0,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    deleted         BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_shops_user_id    ON shops(user_id);
CREATE INDEX idx_shops_mobile     ON shops(mobile);
CREATE INDEX idx_shops_gst_number ON shops(gst_number);
CREATE INDEX idx_shops_status     ON shops(status);

-- ============================================================
-- TRUSTED DEVICES
-- ============================================================
CREATE TABLE trusted_devices (
    id               UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id          UUID         NOT NULL REFERENCES users(id),
    shop_id          UUID         NOT NULL REFERENCES shops(id),
    device_id        VARCHAR(100) NOT NULL,
    device_name      VARCHAR(200),
    operating_system VARCHAR(100),
    browser          VARCHAR(100),
    ip_address       VARCHAR(45),
    last_login_at    TIMESTAMPTZ,
    trusted          BOOLEAN      NOT NULL DEFAULT FALSE,
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by       VARCHAR(100),
    updated_by       VARCHAR(100),
    deleted          BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_trusted_devices_user_id   ON trusted_devices(user_id);
CREATE INDEX idx_trusted_devices_device_id ON trusted_devices(device_id);
CREATE INDEX idx_trusted_devices_shop_id   ON trusted_devices(shop_id);
CREATE UNIQUE INDEX idx_trusted_devices_user_device ON trusted_devices(user_id, device_id) WHERE active = TRUE;

-- ============================================================
-- SUBSCRIPTION PLANS (lookup)
-- ============================================================
CREATE TABLE subscription_plans (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    name        VARCHAR(50)    NOT NULL UNIQUE,
    price       NUMERIC(10,2)  NOT NULL,
    currency    VARCHAR(10)    NOT NULL DEFAULT 'INR',
    duration_days INT          NOT NULL DEFAULT 30,
    description TEXT,
    active      BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

-- ============================================================
-- SUBSCRIPTIONS
-- ============================================================
CREATE TABLE subscriptions (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id             UUID           NOT NULL UNIQUE REFERENCES shops(id),
    plan_id             UUID           NOT NULL REFERENCES subscription_plans(id),
    status              VARCHAR(20)    NOT NULL DEFAULT 'TRIAL',
    start_date          DATE           NOT NULL,
    end_date            DATE           NOT NULL,
    trial_end_date      DATE,
    razorpay_sub_id     VARCHAR(100),
    auto_renew          BOOLEAN        NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(100),
    updated_by          VARCHAR(100),
    deleted             BOOLEAN        NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_subscriptions_shop_id   ON subscriptions(shop_id);
CREATE INDEX idx_subscriptions_status    ON subscriptions(status);
CREATE INDEX idx_subscriptions_end_date  ON subscriptions(end_date);

-- ============================================================
-- PAYMENTS (Razorpay subscription payments)
-- ============================================================
CREATE TABLE payments (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id             UUID           NOT NULL REFERENCES shops(id),
    subscription_id     UUID           REFERENCES subscriptions(id),
    plan_id             UUID           REFERENCES subscription_plans(id),
    amount              NUMERIC(10,2)  NOT NULL,
    currency            VARCHAR(10)    NOT NULL DEFAULT 'INR',
    status              VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    razorpay_order_id   VARCHAR(100),
    razorpay_payment_id VARCHAR(100),
    razorpay_signature  VARCHAR(500),
    failure_reason      TEXT,
    paid_at             TIMESTAMPTZ,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(100),
    updated_by          VARCHAR(100),
    deleted             BOOLEAN        NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_payments_shop_id            ON payments(shop_id);
CREATE INDEX idx_payments_status             ON payments(status);
CREATE INDEX idx_payments_razorpay_order_id  ON payments(razorpay_order_id);
CREATE INDEX idx_payments_razorpay_payment_id ON payments(razorpay_payment_id);

-- ============================================================
-- CATEGORIES
-- ============================================================
CREATE TABLE categories (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id     UUID         NOT NULL REFERENCES shops(id),
    name        VARCHAR(100) NOT NULL,
    description TEXT,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by  VARCHAR(100),
    updated_by  VARCHAR(100),
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_categories_shop_id ON categories(shop_id);
CREATE UNIQUE INDEX idx_categories_shop_name ON categories(shop_id, name) WHERE deleted = FALSE;

-- ============================================================
-- BRANDS
-- ============================================================
CREATE TABLE brands (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id     UUID         NOT NULL REFERENCES shops(id),
    name        VARCHAR(100) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by  VARCHAR(100),
    updated_by  VARCHAR(100),
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_brands_shop_id ON brands(shop_id);
CREATE UNIQUE INDEX idx_brands_shop_name ON brands(shop_id, name) WHERE deleted = FALSE;

-- ============================================================
-- PRODUCTS
-- ============================================================
CREATE TABLE products (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id         UUID           NOT NULL REFERENCES shops(id),
    category_id     UUID           REFERENCES categories(id),
    brand_id        UUID           REFERENCES brands(id),
    name            VARCHAR(200)   NOT NULL,
    description     TEXT,
    sku             VARCHAR(100),
    barcode         VARCHAR(100),
    purchase_price  NUMERIC(12,2)  NOT NULL DEFAULT 0,
    selling_price   NUMERIC(12,2)  NOT NULL DEFAULT 0,
    mrp             NUMERIC(12,2),
    gst_percentage  NUMERIC(5,2)   NOT NULL DEFAULT 0,
    hsn_code        VARCHAR(20),
    unit            VARCHAR(20)    NOT NULL DEFAULT 'PCS',
    stock           NUMERIC(12,3)  NOT NULL DEFAULT 0,
    low_stock_alert NUMERIC(12,3)  NOT NULL DEFAULT 5,
    image_url       VARCHAR(500),
    active          BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    deleted         BOOLEAN        NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_products_shop_id     ON products(shop_id);
CREATE INDEX idx_products_category_id ON products(category_id);
CREATE INDEX idx_products_brand_id    ON products(brand_id);
CREATE INDEX idx_products_barcode     ON products(shop_id, barcode);
CREATE INDEX idx_products_sku         ON products(shop_id, sku);
CREATE INDEX idx_products_name_trgm   ON products USING GIN (name gin_trgm_ops);
CREATE INDEX idx_products_low_stock   ON products(shop_id, stock) WHERE deleted = FALSE AND active = TRUE;

-- ============================================================
-- STOCK HISTORY
-- ============================================================
CREATE TABLE stock_history (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id         UUID           NOT NULL REFERENCES shops(id),
    product_id      UUID           NOT NULL REFERENCES products(id),
    type            VARCHAR(30)    NOT NULL,
    quantity        NUMERIC(12,3)  NOT NULL,
    stock_before    NUMERIC(12,3)  NOT NULL,
    stock_after     NUMERIC(12,3)  NOT NULL,
    reference_type  VARCHAR(50),
    reference_id    UUID,
    note            TEXT,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100)
);

CREATE INDEX idx_stock_history_product_id ON stock_history(product_id);
CREATE INDEX idx_stock_history_shop_id    ON stock_history(shop_id);
CREATE INDEX idx_stock_history_created_at ON stock_history(created_at);

-- ============================================================
-- CUSTOMERS
-- ============================================================
CREATE TABLE customers (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id             UUID         NOT NULL REFERENCES shops(id),
    name                VARCHAR(150) NOT NULL,
    mobile              VARCHAR(15),
    email               VARCHAR(150),
    address             TEXT,
    city                VARCHAR(100),
    gst_number          VARCHAR(15),
    outstanding_balance NUMERIC(12,2) NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(100),
    updated_by          VARCHAR(100),
    deleted             BOOLEAN       NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_customers_shop_id ON customers(shop_id);
CREATE INDEX idx_customers_mobile  ON customers(shop_id, mobile);
CREATE INDEX idx_customers_name_trgm ON customers USING GIN (name gin_trgm_ops);

-- ============================================================
-- INVOICES
-- ============================================================
CREATE TABLE invoices (
    id                  UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id             UUID           NOT NULL REFERENCES shops(id),
    customer_id         UUID           REFERENCES customers(id),
    invoice_number      VARCHAR(50)    NOT NULL,
    invoice_type        VARCHAR(20)    NOT NULL DEFAULT 'INVOICE',
    invoice_date        DATE           NOT NULL,
    due_date            DATE,
    subtotal            NUMERIC(12,2)  NOT NULL DEFAULT 0,
    discount_type       VARCHAR(10),
    discount_value      NUMERIC(12,2)  NOT NULL DEFAULT 0,
    discount_amount     NUMERIC(12,2)  NOT NULL DEFAULT 0,
    taxable_amount      NUMERIC(12,2)  NOT NULL DEFAULT 0,
    cgst_amount         NUMERIC(12,2)  NOT NULL DEFAULT 0,
    sgst_amount         NUMERIC(12,2)  NOT NULL DEFAULT 0,
    igst_amount         NUMERIC(12,2)  NOT NULL DEFAULT 0,
    total_tax           NUMERIC(12,2)  NOT NULL DEFAULT 0,
    round_off           NUMERIC(5,2)   NOT NULL DEFAULT 0,
    total_amount        NUMERIC(12,2)  NOT NULL DEFAULT 0,
    paid_amount         NUMERIC(12,2)  NOT NULL DEFAULT 0,
    balance_amount      NUMERIC(12,2)  NOT NULL DEFAULT 0,
    payment_method      VARCHAR(20),
    payment_status      VARCHAR(20)    NOT NULL DEFAULT 'UNPAID',
    is_gst_invoice      BOOLEAN        NOT NULL DEFAULT FALSE,
    notes               TEXT,
    status              VARCHAR(20)    NOT NULL DEFAULT 'ACTIVE',
    pdf_url             VARCHAR(500),
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by          VARCHAR(100),
    updated_by          VARCHAR(100),
    deleted             BOOLEAN        NOT NULL DEFAULT FALSE,
    deleted_at          TIMESTAMPTZ,
    archived            BOOLEAN        NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_invoices_shop_id        ON invoices(shop_id);
CREATE INDEX idx_invoices_customer_id    ON invoices(customer_id);
CREATE INDEX idx_invoices_invoice_number ON invoices(shop_id, invoice_number);
CREATE INDEX idx_invoices_invoice_date   ON invoices(shop_id, invoice_date);
CREATE INDEX idx_invoices_payment_status ON invoices(shop_id, payment_status);
CREATE INDEX idx_invoices_invoice_type   ON invoices(shop_id, invoice_type);
CREATE UNIQUE INDEX idx_invoices_shop_number ON invoices(shop_id, invoice_number) WHERE deleted = FALSE;

-- ============================================================
-- INVOICE ITEMS
-- ============================================================
CREATE TABLE invoice_items (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    invoice_id      UUID           NOT NULL REFERENCES invoices(id) ON DELETE CASCADE,
    product_id      UUID           REFERENCES products(id),
    shop_id         UUID           NOT NULL REFERENCES shops(id),
    product_name    VARCHAR(200)   NOT NULL,
    sku             VARCHAR(100),
    barcode         VARCHAR(100),
    hsn_code        VARCHAR(20),
    quantity        NUMERIC(12,3)  NOT NULL,
    unit            VARCHAR(20)    NOT NULL DEFAULT 'PCS',
    unit_price      NUMERIC(12,2)  NOT NULL,
    discount_pct    NUMERIC(5,2)   NOT NULL DEFAULT 0,
    discount_amount NUMERIC(12,2)  NOT NULL DEFAULT 0,
    taxable_amount  NUMERIC(12,2)  NOT NULL DEFAULT 0,
    gst_percentage  NUMERIC(5,2)   NOT NULL DEFAULT 0,
    cgst_pct        NUMERIC(5,2)   NOT NULL DEFAULT 0,
    sgst_pct        NUMERIC(5,2)   NOT NULL DEFAULT 0,
    igst_pct        NUMERIC(5,2)   NOT NULL DEFAULT 0,
    tax_amount      NUMERIC(12,2)  NOT NULL DEFAULT 0,
    total_amount    NUMERIC(12,2)  NOT NULL,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_invoice_items_invoice_id  ON invoice_items(invoice_id);
CREATE INDEX idx_invoice_items_product_id  ON invoice_items(product_id);
CREATE INDEX idx_invoice_items_shop_id     ON invoice_items(shop_id);

-- ============================================================
-- SUPPLIERS
-- ============================================================
CREATE TABLE suppliers (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id     UUID         NOT NULL REFERENCES shops(id),
    name        VARCHAR(150) NOT NULL,
    mobile      VARCHAR(15),
    email       VARCHAR(150),
    address     TEXT,
    gst_number  VARCHAR(15),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by  VARCHAR(100),
    updated_by  VARCHAR(100),
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_suppliers_shop_id ON suppliers(shop_id);

-- ============================================================
-- PURCHASES
-- ============================================================
CREATE TABLE purchases (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id         UUID           NOT NULL REFERENCES shops(id),
    supplier_id     UUID           REFERENCES suppliers(id),
    purchase_number VARCHAR(50)    NOT NULL,
    purchase_date   DATE           NOT NULL,
    subtotal        NUMERIC(12,2)  NOT NULL DEFAULT 0,
    discount_amount NUMERIC(12,2)  NOT NULL DEFAULT 0,
    tax_amount      NUMERIC(12,2)  NOT NULL DEFAULT 0,
    total_amount    NUMERIC(12,2)  NOT NULL DEFAULT 0,
    paid_amount     NUMERIC(12,2)  NOT NULL DEFAULT 0,
    balance_amount  NUMERIC(12,2)  NOT NULL DEFAULT 0,
    payment_status  VARCHAR(20)    NOT NULL DEFAULT 'UNPAID',
    notes           TEXT,
    status          VARCHAR(20)    NOT NULL DEFAULT 'RECEIVED',
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    deleted         BOOLEAN        NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_purchases_shop_id      ON purchases(shop_id);
CREATE INDEX idx_purchases_supplier_id  ON purchases(supplier_id);
CREATE INDEX idx_purchases_date         ON purchases(shop_id, purchase_date);

-- ============================================================
-- PURCHASE ITEMS
-- ============================================================
CREATE TABLE purchase_items (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    purchase_id     UUID           NOT NULL REFERENCES purchases(id) ON DELETE CASCADE,
    product_id      UUID           NOT NULL REFERENCES products(id),
    shop_id         UUID           NOT NULL REFERENCES shops(id),
    product_name    VARCHAR(200)   NOT NULL,
    quantity        NUMERIC(12,3)  NOT NULL,
    unit            VARCHAR(20)    NOT NULL DEFAULT 'PCS',
    purchase_price  NUMERIC(12,2)  NOT NULL,
    tax_pct         NUMERIC(5,2)   NOT NULL DEFAULT 0,
    tax_amount      NUMERIC(12,2)  NOT NULL DEFAULT 0,
    total_amount    NUMERIC(12,2)  NOT NULL,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_purchase_items_purchase_id ON purchase_items(purchase_id);
CREATE INDEX idx_purchase_items_product_id  ON purchase_items(product_id);

-- ============================================================
-- EXPENSE CATEGORIES
-- ============================================================
CREATE TABLE expense_categories (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id     UUID         NOT NULL REFERENCES shops(id),
    name        VARCHAR(100) NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    created_by  VARCHAR(100),
    updated_by  VARCHAR(100),
    deleted     BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_expense_categories_shop_id ON expense_categories(shop_id);
CREATE UNIQUE INDEX idx_expense_categories_name ON expense_categories(shop_id, name) WHERE deleted = FALSE;

-- ============================================================
-- EXPENSES
-- ============================================================
CREATE TABLE expenses (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id         UUID           NOT NULL REFERENCES shops(id),
    category_id     UUID           REFERENCES expense_categories(id),
    description     VARCHAR(300)   NOT NULL,
    amount          NUMERIC(12,2)  NOT NULL,
    expense_date    DATE           NOT NULL,
    payment_method  VARCHAR(20),
    notes           TEXT,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100),
    updated_by      VARCHAR(100),
    deleted         BOOLEAN        NOT NULL DEFAULT FALSE
);

CREATE INDEX idx_expenses_shop_id     ON expenses(shop_id);
CREATE INDEX idx_expenses_category_id ON expenses(category_id);
CREATE INDEX idx_expenses_date        ON expenses(shop_id, expense_date);

-- ============================================================
-- CUSTOMER LEDGER
-- ============================================================
CREATE TABLE customer_ledger (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id         UUID           NOT NULL REFERENCES shops(id),
    customer_id     UUID           NOT NULL REFERENCES customers(id),
    type            VARCHAR(20)    NOT NULL,
    amount          NUMERIC(12,2)  NOT NULL,
    balance_after   NUMERIC(12,2)  NOT NULL,
    reference_type  VARCHAR(30),
    reference_id    UUID,
    note            TEXT,
    transaction_date DATE          NOT NULL,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_by      VARCHAR(100)
);

CREATE INDEX idx_ledger_customer_id ON customer_ledger(customer_id);
CREATE INDEX idx_ledger_shop_id     ON customer_ledger(shop_id);
CREATE INDEX idx_ledger_date        ON customer_ledger(transaction_date);

-- ============================================================
-- AUDIT LOGS
-- ============================================================
CREATE TABLE audit_logs (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    shop_id     UUID,
    user_id     UUID,
    username    VARCHAR(100),
    action      VARCHAR(100)  NOT NULL,
    entity_type VARCHAR(100),
    entity_id   VARCHAR(100),
    description TEXT,
    ip_address  VARCHAR(45),
    user_agent  VARCHAR(500),
    request_id  VARCHAR(100),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_logs_shop_id    ON audit_logs(shop_id);
CREATE INDEX idx_audit_logs_user_id    ON audit_logs(user_id);
CREATE INDEX idx_audit_logs_action     ON audit_logs(action);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at);

-- ============================================================
-- SEED: Subscription Plans
-- ============================================================
INSERT INTO subscription_plans (id, name, price, currency, duration_days, description, active)
VALUES
    (uuid_generate_v4(), 'Starter',  49.00, 'INR', 30, 'Starter plan for small shops', TRUE),
    (uuid_generate_v4(), 'Business', 99.00, 'INR', 30, 'Business plan for growing shops', TRUE);
