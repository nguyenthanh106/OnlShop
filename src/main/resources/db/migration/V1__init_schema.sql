


-- 1. Tài khoản người dùng (Khách hàng & Admin)
CREATE TABLE users (
                       id            BIGSERIAL PRIMARY KEY,
                       email         VARCHAR(150) NOT NULL UNIQUE,
                       password_hash VARCHAR(255) NOT NULL,
                       full_name     VARCHAR(100) NOT NULL,
                       phone         VARCHAR(20),
                       role          VARCHAR(20)  NOT NULL DEFAULT 'USER'
                           CHECK (role IN ('USER', 'ADMIN')),
                       created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 2. Refresh Token để giữ đăng nhập an toàn
CREATE TABLE refresh_tokens (
                                id         BIGSERIAL PRIMARY KEY,
                                user_id    BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                token      VARCHAR(255) NOT NULL UNIQUE,
                                expires_at TIMESTAMPTZ  NOT NULL,
                                revoked    BOOLEAN      NOT NULL DEFAULT FALSE,
                                created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens(user_id);

-- 3. Danh mục sản phẩm
CREATE TABLE categories (
                            id          BIGSERIAL PRIMARY KEY,
                            name        VARCHAR(100) NOT NULL,
                            slug        VARCHAR(120) NOT NULL UNIQUE,
                            description TEXT
);

-- 4. Sản phẩm
CREATE TABLE products (
                          id             BIGSERIAL PRIMARY KEY,
                          category_id    BIGINT         NOT NULL REFERENCES categories(id),
                          name           VARCHAR(200)   NOT NULL,
                          slug           VARCHAR(220)   NOT NULL UNIQUE,
                          description    TEXT,
                          price          NUMERIC(12, 2) NOT NULL CHECK (price >= 0),
                          stock_quantity INT            NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
                          image_url      VARCHAR(500),
                          is_active      BOOLEAN        NOT NULL DEFAULT TRUE,
                          created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_products_category_id ON products(category_id);
CREATE INDEX idx_products_is_active   ON products(is_active);

-- 5. Giỏ hàng
CREATE TABLE cart_items (
                            id         BIGSERIAL PRIMARY KEY,
                            user_id    BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                            product_id BIGINT NOT NULL REFERENCES products(id) ON DELETE CASCADE,
                            quantity   INT    NOT NULL CHECK (quantity > 0),
                            UNIQUE (user_id, product_id)
);
CREATE INDEX idx_cart_items_user_id ON cart_items(user_id);

-- 6. Đơn hàng
CREATE TABLE orders (
                        id               BIGSERIAL PRIMARY KEY,
                        user_id          BIGINT         NOT NULL REFERENCES users(id),
                        order_code       VARCHAR(40)    NOT NULL UNIQUE,
                        status           VARCHAR(20)    NOT NULL DEFAULT 'PENDING'
                            CHECK (status IN ('PENDING', 'CONFIRMED', 'SHIPPING', 'DELIVERED', 'CANCELLED')),
                        total_amount     NUMERIC(12, 2) NOT NULL CHECK (total_amount >= 0),
                        receiver_name    VARCHAR(100)   NOT NULL,
                        receiver_phone   VARCHAR(20)    NOT NULL,
                        shipping_address VARCHAR(255)   NOT NULL,
                        note             TEXT,
                        created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);
CREATE INDEX idx_orders_user_id ON orders(user_id);
CREATE INDEX idx_orders_status  ON orders(status);

-- 7. Chi tiết từng món trong đơn (snapshot tên & giá lúc mua)
CREATE TABLE order_items (
                             id           BIGSERIAL PRIMARY KEY,
                             order_id     BIGINT         NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
                             product_id   BIGINT         NOT NULL REFERENCES products(id),
                             product_name VARCHAR(200)   NOT NULL,
                             unit_price   NUMERIC(12, 2) NOT NULL CHECK (unit_price >= 0),
                             quantity     INT            NOT NULL CHECK (quantity > 0),
                             line_total   NUMERIC(12, 2) NOT NULL CHECK (line_total >= 0)
);
CREATE INDEX idx_order_items_order_id ON order_items(order_id);