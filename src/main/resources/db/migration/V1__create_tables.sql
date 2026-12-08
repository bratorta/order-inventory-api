CREATE TABLE products (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    sku     VARCHAR(64)    NOT NULL,
    name    VARCHAR(255)   NOT NULL,
    price   DECIMAL(12, 2) NOT NULL,
    stock   INT            NOT NULL,
    version BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT uk_products_sku UNIQUE (sku),
    CONSTRAINT ck_products_stock CHECK (stock >= 0)
);

CREATE TABLE orders (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    status       VARCHAR(16) NOT NULL,
    created_at   TIMESTAMP(6) NOT NULL,
    cancelled_at TIMESTAMP(6) NULL
);

CREATE TABLE order_items (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id   BIGINT         NOT NULL,
    product_id BIGINT         NOT NULL,
    quantity   INT            NOT NULL,
    unit_price DECIMAL(12, 2) NOT NULL,
    CONSTRAINT fk_order_items_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_order_items_product FOREIGN KEY (product_id) REFERENCES products (id),
    CONSTRAINT ck_order_items_quantity CHECK (quantity > 0)
);

CREATE INDEX ix_products_stock ON products (stock);
