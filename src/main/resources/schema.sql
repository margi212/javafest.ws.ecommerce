CREATE TABLE IF NOT EXISTS category (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    parent_id BIGINT,
    CONSTRAINT fk_category_parent FOREIGN KEY (parent_id) REFERENCES category(id)
);

CREATE TABLE IF NOT EXISTS brand (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    logo_url VARCHAR(500),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS app_user (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(200) NOT NULL UNIQUE,
    password_hash VARCHAR(255),
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    role VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER',
    provider VARCHAR(30) NOT NULL DEFAULT 'LOCAL',
    provider_id VARCHAR(255),
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS address (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    label VARCHAR(50) NOT NULL DEFAULT 'HOME',
    line1 VARCHAR(255) NOT NULL,
    line2 VARCHAR(255),
    city VARCHAR(100) NOT NULL,
    state VARCHAR(100),
    postal_code VARCHAR(20) NOT NULL,
    country VARCHAR(100) NOT NULL DEFAULT 'IN',
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_address_user FOREIGN KEY (user_id) REFERENCES app_user(id)
);

CREATE TABLE IF NOT EXISTS product (
    id BIGSERIAL PRIMARY KEY,
    sku VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    price DECIMAL(19,4) NOT NULL,
    stock_quantity INT NOT NULL DEFAULT 0,
    version BIGINT NOT NULL DEFAULT 0,
    category_id BIGINT,
    brand_id BIGINT,
    seller_id BIGINT,
    avg_rating DECIMAL(3,2) DEFAULT 0.00,
    review_count INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category(id),
    CONSTRAINT fk_product_brand FOREIGN KEY (brand_id) REFERENCES brand(id)
);

CREATE TABLE IF NOT EXISTS product_image (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL,
    url VARCHAR(500) NOT NULL,
    alt_text VARCHAR(200),
    sort_order INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_image_product FOREIGN KEY (product_id) REFERENCES product(id)
);

CREATE TABLE IF NOT EXISTS product_variant (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL,
    sku VARCHAR(60) NOT NULL UNIQUE,
    size VARCHAR(50),
    color VARCHAR(50),
    storage VARCHAR(50),
    additional_price DECIMAL(19,4) NOT NULL DEFAULT 0,
    stock_quantity INT NOT NULL DEFAULT 0,
    CONSTRAINT fk_variant_product FOREIGN KEY (product_id) REFERENCES product(id)
);

CREATE TABLE IF NOT EXISTS product_review (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    rating INT NOT NULL CHECK (rating >= 1 AND rating <= 5),
    title VARCHAR(200),
    body VARCHAR(2000),
    verified_purchase BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_product FOREIGN KEY (product_id) REFERENCES product(id),
    CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES app_user(id),
    CONSTRAINT uq_review_user_product UNIQUE (user_id, product_id)
);

CREATE TABLE IF NOT EXISTS orders (
    id BIGSERIAL PRIMARY KEY,
    order_reference VARCHAR(50) NOT NULL UNIQUE,
    customer_id VARCHAR(100) NOT NULL,
    user_id BIGINT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    total_amount DECIMAL(19,4) NOT NULL,
    discount_amount DECIMAL(19,4) NOT NULL DEFAULT 0,
    tax_amount DECIMAL(19,4) NOT NULL DEFAULT 0,
    shipping_amount DECIMAL(19,4) NOT NULL DEFAULT 0,
    coupon_code VARCHAR(50),
    shipping_address_id BIGINT,
    payment_method VARCHAR(30),
    tracking_number VARCHAR(100),
    cancel_reason VARCHAR(500),
    return_reason VARCHAR(500),
    exchange_reason VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS order_item (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    variant_id BIGINT,
    quantity INT NOT NULL,
    unit_price DECIMAL(19,4) NOT NULL,
    CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES orders(id),
    CONSTRAINT fk_order_item_product FOREIGN KEY (product_id) REFERENCES product(id),
    CONSTRAINT fk_order_item_variant FOREIGN KEY (variant_id) REFERENCES product_variant(id)
);

CREATE INDEX IF NOT EXISTS idx_product_sku ON product(sku);
CREATE INDEX IF NOT EXISTS idx_product_category ON product(category_id);
CREATE INDEX IF NOT EXISTS idx_product_brand ON product(brand_id);
CREATE INDEX IF NOT EXISTS idx_product_active ON product(active);
CREATE INDEX IF NOT EXISTS idx_orders_reference ON orders(order_reference);
CREATE INDEX IF NOT EXISTS idx_orders_customer ON orders(customer_id);
CREATE INDEX IF NOT EXISTS idx_orders_user ON orders(user_id);
CREATE INDEX IF NOT EXISTS idx_orders_status ON orders(status);

CREATE TABLE IF NOT EXISTS payment_record (
    id                    BIGSERIAL PRIMARY KEY,
    order_reference       VARCHAR(50)  NOT NULL,
    idempotency_key       VARCHAR(100) NOT NULL,
    amount                DECIMAL(19,4) NOT NULL,
    currency              VARCHAR(3)   NOT NULL DEFAULT 'INR',
    gateway_transaction_id VARCHAR(100),
    payment_method        VARCHAR(30)  NOT NULL DEFAULT 'CARD',
    status                VARCHAR(30)  NOT NULL DEFAULT 'PENDING',
    retry_count           INT          NOT NULL DEFAULT 0,
    created_at            TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_payment_order_ref    ON payment_record(order_reference);
CREATE INDEX IF NOT EXISTS idx_payment_idempotency  ON payment_record(idempotency_key);

CREATE TABLE IF NOT EXISTS cart (
    id                    BIGSERIAL PRIMARY KEY,
    session_id            VARCHAR(100) NOT NULL UNIQUE,
    customer_id           VARCHAR(100),
    user_id               BIGINT,
    total_amount          DECIMAL(19,4) NOT NULL DEFAULT 0,
    applied_coupon        VARCHAR(50),
    applied_discount_rate DECIMAL(5,4) NOT NULL DEFAULT 0,
    expires_at            TIMESTAMP,
    created_at            TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS cart_item (
    id              BIGSERIAL PRIMARY KEY,
    cart_id         BIGINT        NOT NULL,
    product_id      BIGINT        NOT NULL,
    variant_id      BIGINT,
    quantity        INT           NOT NULL,
    reserved_price  DECIMAL(19,4) NOT NULL,
    saved_for_later BOOLEAN       NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_cart_item_cart    FOREIGN KEY (cart_id)    REFERENCES cart(id),
    CONSTRAINT fk_cart_item_product FOREIGN KEY (product_id) REFERENCES product(id),
    CONSTRAINT fk_cart_item_variant FOREIGN KEY (variant_id) REFERENCES product_variant(id)
);

CREATE INDEX IF NOT EXISTS idx_cart_session  ON cart(session_id);
CREATE INDEX IF NOT EXISTS idx_cart_customer ON cart(customer_id);
CREATE INDEX IF NOT EXISTS idx_cart_expires  ON cart(expires_at);
CREATE INDEX IF NOT EXISTS idx_cart_item_cart    ON cart_item(cart_id);
CREATE INDEX IF NOT EXISTS idx_cart_item_product ON cart_item(product_id);

CREATE TABLE IF NOT EXISTS wishlist (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_wishlist_user    FOREIGN KEY (user_id)    REFERENCES app_user(id),
    CONSTRAINT fk_wishlist_product FOREIGN KEY (product_id) REFERENCES product(id),
    CONSTRAINT uq_wishlist_user_product UNIQUE (user_id, product_id)
);

CREATE INDEX IF NOT EXISTS idx_wishlist_user ON wishlist(user_id);

CREATE TABLE IF NOT EXISTS coupon (
    id                BIGSERIAL PRIMARY KEY,
    code              VARCHAR(50) NOT NULL UNIQUE,
    description       VARCHAR(500),
    discount_type     VARCHAR(20) NOT NULL DEFAULT 'PERCENTAGE',
    discount_value    DECIMAL(19,4) NOT NULL,
    min_order_amount  DECIMAL(19,4) NOT NULL DEFAULT 0,
    max_uses          INT,
    current_uses      INT NOT NULL DEFAULT 0,
    valid_from        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    valid_until       TIMESTAMP,
    active            BOOLEAN NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_coupon_code ON coupon(code);

CREATE TABLE IF NOT EXISTS notification (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT NOT NULL,
    type       VARCHAR(50) NOT NULL,
    channel    VARCHAR(20) NOT NULL DEFAULT 'IN_APP',
    title      VARCHAR(200) NOT NULL,
    body       VARCHAR(1000) NOT NULL,
    ref_type   VARCHAR(50),
    ref_id     VARCHAR(100),
    read       BOOLEAN NOT NULL DEFAULT FALSE,
    sent_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES app_user(id)
);

CREATE INDEX IF NOT EXISTS idx_notification_user ON notification(user_id);
CREATE INDEX IF NOT EXISTS idx_notification_read ON notification(user_id, read);

CREATE TABLE IF NOT EXISTS seller (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT NOT NULL UNIQUE,
    store_name   VARCHAR(200) NOT NULL,
    description  VARCHAR(1000),
    status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_seller_user FOREIGN KEY (user_id) REFERENCES app_user(id)
);

CREATE TABLE IF NOT EXISTS seller_product (
    seller_id  BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    PRIMARY KEY (seller_id, product_id),
    CONSTRAINT fk_sp_seller  FOREIGN KEY (seller_id)  REFERENCES seller(id),
    CONSTRAINT fk_sp_product FOREIGN KEY (product_id) REFERENCES product(id)
);

CREATE TABLE IF NOT EXISTS flash_sale (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    product_id      BIGINT NOT NULL,
    sale_price      DECIMAL(19,4) NOT NULL,
    quantity_limit  INT NOT NULL,
    starts_at       TIMESTAMP NOT NULL,
    ends_at         TIMESTAMP NOT NULL,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT fk_flash_sale_product FOREIGN KEY (product_id) REFERENCES product(id)
);

CREATE TABLE IF NOT EXISTS campaign (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    description VARCHAR(1000),
    coupon_id   BIGINT,
    starts_at   TIMESTAMP NOT NULL,
    ends_at     TIMESTAMP NOT NULL,
    active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_campaign_coupon FOREIGN KEY (coupon_id) REFERENCES coupon(id)
);

CREATE TABLE IF NOT EXISTS referral (
    id              BIGSERIAL PRIMARY KEY,
    referrer_id     BIGINT NOT NULL,
    referred_email  VARCHAR(200) NOT NULL,
    coupon_id       BIGINT,
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_referral_referrer FOREIGN KEY (referrer_id) REFERENCES app_user(id),
    CONSTRAINT fk_referral_coupon   FOREIGN KEY (coupon_id)   REFERENCES coupon(id)
);

CREATE INDEX IF NOT EXISTS idx_referral_referrer ON referral(referrer_id);

CREATE TABLE IF NOT EXISTS checkout_failure (
    id            BIGSERIAL PRIMARY KEY,
    customer_id   VARCHAR(100),
    error_type    VARCHAR(100) NOT NULL,
    message       VARCHAR(500),
    analysis      VARCHAR(2000),
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_checkout_failure_created ON checkout_failure(created_at);
