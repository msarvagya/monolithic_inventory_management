--liquibase formatted sql

--changeset sarvagya:001-01-create-customers
--comment: Base customer table
CREATE TABLE users(
    id UUID NOT NULL DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    created_at TIMESTAMPZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_customers PRIMARY KEY (id),
    CONSTRAINT uq_customers_email UNIQUE (email)
);
--rollback DROP TABLE customers;

--changeset sarvagya:001-02-create-products
--comment: Product catalog table
CREATE TABLE products(
    id UUID NOT NULL DEFAULT gen_random_uuid(),
    sku VARCHAR(64) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    price_in_cents BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_products PRIMARY KEY (id),
    CONSTRAINT uq_products UNIQUE (sku),
    CONSTRAINT chk_products_price_is_non_neg CHECK ( price_in_cents >= 0 ),
    CONSTRAINT chk_products_version_is_non_neg CHECK ( version>= 0 )
);
--rollback DROP TABLE products;

--changeset sarvagya:001-03-create-inventory
CREATE TABLE inventory(
    product_id UUID NOT NULL,
    available_quantity INTEGER NOT NULL,
    reserved_quantity INTEGER NOT NULL,
    reorder_threshold INTEGER NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_inventory PRIMARY KEY (product_id),
    CONSTRAINT fk_inventory_product_id FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT,
    CONSTRAINT chk_inventory_available_is_not_neg CHECK ( available_quantity >= 0 ),
    CONSTRAINT chk_inventory_reserved_is_not_neg CHECK ( reserved_quantity >= 0 ),
    CONSTRAINT chk_inventory_threshold_is_not_neg CHECK ( reorder_threshold >= 0 ),
    CONSTRAINT chk_version_is_not_neg CHECK ( vesion >= 0 )
);
--rollback DROP TABLE products;

--changeset sarvagya:001-04-create-order
--comment: Customer order headers
CREATE TABLE orders(
    id UUID NOT NULL DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL,
    order_status VARCHAR(32) NOT NULL,
    total_amount BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    cancellation_reason VARCHAR(512),
    cancellation_date TIMESTAMPZ,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPZ NOT NULL,
    updated_at TIMESTAMPZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_orders PRIMARY KEY (id),
    CONSTRAINT fk_orders_customer_id FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE RESTRICT,
    CONSTRAINT chk_orders_total_non_neg CHECK (total_amount >= 0),
    CONSTRAINT chk_orders_version_non_neg CHECK (version >= 0)
);

CREATE INDEX idx_orders_customers_created ON orders (customer_id, created_at DESC);
CREATE INDEX idx_orders_pending_expires_at_id ON orders (expires_at ASC, id ASC)
    WHERE status IN ('PENDING', 'PROCESSING');
--rollback DROP TABLE orders;

--changeset sarvagya:001-05-create-order-item
--comment: Immutable order line items with snapshot pricing
CREATE TABLE checkout_items(
    id UUID NOT NULL ,
    order_id UUID NOT NULL,
    product_id UUID NOT NULL,
    quantity INTEGER NOT NULL,
    locked_price BIGINT NOT NULL,
    line_total BIGINT NOT NULL,
    CONSTRAINT pk_checkout_items PRIMARY KEY (id),
    CONSTRAINT fk_checkout_items_order_id FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE RESTRICT,
    CONSTRAINT fk_checkout_items_product_id FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE RESTRICT,
    CONSTRAINT chk_checkout_items_qty_pos CHECK (quantity > 0),
    CONSTRAINT chk_checkout_items_price_non_neg CHECK (locked_price >= 0),
    CONSTRAINT chk_checkout_items_total_valid CHECK (line_total = locked_price * quantity),
    CONSTRAINT uq_checkout_items_order_product UNIQUE (order_id, product_id)
);
--rollback DROP TABLE order_items;

--changeset sarvagya:001-06-create-processed-webhook-event
--comment: Stripe webhook idempotency duplication log
CREATE TABLE processed_webhook_event(
    stripe_event_id VARCHAR(255) NOT NULL,
    event_type VARCHAR(255) NOT NULL,
    processed_at TIMESTAMPZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_processed_webhook PRIMARY KEY (event_id)
);
--rollback DROP TABLE processed_webhook_event;

--changeset sarvagya:001-07-create-payments
--comment: Append-only payment ledger
CREATE TABLE payments (
    id UUID NOT NULL DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL,
    provider VARCHAR(32) NOT NULL DEFAULT 'STRIPE',
    provider_payment_id VARCHAR(255) NOT NULL,
    provider_refund_id VARCHAR(255),
    stripe_event_id VARCHAR(255),
    event_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    amount_cents BIGINT NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'USD',
    failure_reason VARCHAR(512),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT pk_payments PRIMARY KEY (id),
    CONSTRAINT fk_payments_order_id FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE RESTRICT,
    CONSTRAINT chk_payments_amount_pos CHECK (amount_cents > 0)
);

CREATE INDEX idx_payments_order_created ON payments (order_id, created_at DESC);
CREATE INDEX idx_payments_provider_payment_id ON payments (provider_payment_id);

-- At most one PaymentIntent created and one successful payment capture per immutable order
CREATE UNIQUE INDEX uq_payments_intent_per_order
    ON payments (order_id)
    WHERE event_type = 'INTENT_CREATED';

CREATE UNIQUE INDEX uq_payments_succeeded_per_order
    ON payments (order_id)
    WHERE event_type = 'PAYMENT_SUCCEEDED';

-- Prevents duplicate ledger entries from the same Stripe webhook event
CREATE UNIQUE INDEX uq_payments_stripe_event_id
    ON payments (stripe_event_id)
    WHERE stripe_event_id IS NOT NULL;
--rollback DROP TABLE payments;
