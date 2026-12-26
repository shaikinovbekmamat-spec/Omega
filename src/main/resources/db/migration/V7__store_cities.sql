ALTER TABLE products ADD COLUMN city VARCHAR(32) NOT NULL DEFAULT 'BISHKEK'
    CHECK (city IN ('BISHKEK', 'KARAKOL'));

CREATE INDEX idx_products_city_catalog ON products (city, display_priority DESC, id)
    WHERE published;

-- Keep the original branch even if the product is moved later.
-- Historical requests have no recorded city.
ALTER TABLE requests ADD COLUMN city VARCHAR(32)
    CHECK (city IN ('BISHKEK', 'KARAKOL'));
