-- Each colour remains a separate SKU with its own gallery, price and stock.
ALTER TABLE products
    ADD COLUMN color_group VARCHAR(80),
    ADD COLUMN color_name VARCHAR(64),
    ADD COLUMN color_hex VARCHAR(7),
    ADD CONSTRAINT products_color_complete CHECK (
        (color_group IS NULL AND color_name IS NULL AND color_hex IS NULL)
        OR (color_group IS NOT NULL AND btrim(color_group) <> ''
            AND color_name IS NOT NULL AND btrim(color_name) <> ''
            AND color_hex IS NOT NULL AND color_hex ~ '^#[0-9a-fA-F]{6}$')
    );

CREATE UNIQUE INDEX idx_product_color
    ON products (city, color_group, brand_id, category_id, lower(color_name))
    WHERE color_group IS NOT NULL;

-- Only link known pairs from the original demo catalogue.
UPDATE products p SET color_group = c.family, color_name = c.label, color_hex = c.hex
FROM (VALUES
    ('OMEGA-DEMO-002','holodilnik-toshiba-gr-rb572wi-pmj51','toshiba-gr-rb572wi-pmj','Матовый белый','#EDECE7'),
    ('OMEGA-DEMO-007','holodilnik-toshiba-gr-rb572wi-pmj06','toshiba-gr-rb572wi-pmj','Мокрый асфальт','#515254'),
    ('OMEGA-DEMO-003','holodilnik-hisense-rb440n4gwd','hisense-rb440n4g','Белое стекло','#F5F5F1'),
    ('OMEGA-DEMO-008','holodilnik-hisense-rb440n4gbd','hisense-rb440n4g','Чёрное стекло','#242426')
) AS c(sku, slug, family, label, hex)
WHERE p.sku = c.sku AND p.slug = c.slug;
