-- 1. Tạo bảng biến thể sản phẩm (SKU: mỗi cặp size + màu có giá & tồn kho riêng)
CREATE TABLE product_variants (
                                  id             BIGSERIAL PRIMARY KEY,
                                  product_id     BIGINT         NOT NULL REFERENCES products(id) ON DELETE CASCADE,
                                  sku            VARCHAR(60)    NOT NULL UNIQUE,
                                  size           VARCHAR(20)    NOT NULL DEFAULT 'DEFAULT',
                                  color          VARCHAR(50)    NOT NULL DEFAULT 'DEFAULT',
                                  price          NUMERIC(12, 2) NOT NULL CHECK (price >= 0),
                                  stock_quantity INT            NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
                                  image_url      VARCHAR(500),
                                  is_active      BOOLEAN        NOT NULL DEFAULT TRUE,
                                  created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
                                  CONSTRAINT uq_product_variants_product_size_color UNIQUE (product_id, size, color)
);
CREATE INDEX idx_product_variants_product_id ON product_variants(product_id);
CREATE INDEX idx_product_variants_is_active  ON product_variants(is_active);

-- 2. Tự động tạo 1 biến thể mặc định cho mỗi sản phẩm đang có (giữ nguyên giá & tồn kho cũ)
INSERT INTO product_variants (product_id, sku, size, color, price, stock_quantity, image_url, is_active)
SELECT
    p.id,
    'SKU-' || p.id || '-DEFAULT',
    COALESCE(NULLIF(TRIM(p.size), ''), 'DEFAULT'),
    COALESCE(NULLIF(TRIM(p.color), ''), 'DEFAULT'),
    p.price,
    p.stock_quantity,
    p.image_url,
    p.is_active
FROM products p;

-- 3. Nâng cấp cart_items: trỏ tới variant_id và đổi ràng buộc UNIQUE
ALTER TABLE cart_items
    ADD COLUMN variant_id BIGINT REFERENCES product_variants(id) ON DELETE CASCADE;

UPDATE cart_items ci
SET variant_id = pv.id
FROM product_variants pv
WHERE pv.product_id = ci.product_id;

ALTER TABLE cart_items
    ALTER COLUMN variant_id SET NOT NULL;

ALTER TABLE cart_items DROP CONSTRAINT IF EXISTS cart_items_user_id_product_id_key;
ALTER TABLE cart_items ADD CONSTRAINT uq_cart_items_user_variant UNIQUE (user_id, variant_id);
CREATE INDEX idx_cart_items_variant_id ON cart_items(variant_id);

-- 4. Nâng cấp order_items: lưu variant_id + bản chụp (snapshot) sku, size, color lúc mua
ALTER TABLE order_items
    ADD COLUMN variant_id BIGINT REFERENCES product_variants(id),
    ADD COLUMN sku        VARCHAR(60),
    ADD COLUMN size       VARCHAR(20),
    ADD COLUMN color      VARCHAR(50);

UPDATE order_items oi
SET variant_id = pv.id,
    sku        = pv.sku,
    size       = pv.size,
    color      = pv.color
FROM product_variants pv
WHERE pv.product_id = oi.product_id;