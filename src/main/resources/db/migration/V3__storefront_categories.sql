-- Initial taxonomy from the approved brief; no products, prices or borrowed commercial claims.
INSERT INTO categories (name, slug, display_order, published) VALUES
('Холодильники', 'holodilniki', 1, true),
('Стиральные машины', 'stiralnye-mashiny', 2, true),
('Сушильные машины', 'sushilnye-mashiny', 3, true),
('Телевизоры', 'televizory', 4, true),
('Кухонная техника', 'kuhonnaya-tehnika', 5, true),
('Морозильные камеры', 'morozilnye-kamery', 6, true),
('Пылесосы', 'pylesosy', 7, true),
('Мелкая бытовая техника', 'melkaya-bytovaya-tehnika', 8, true),
('Посудомоечные машины', 'posudomoechnye-mashiny', 9, true),
('Уход за одеждой', 'uhod-za-odezhdoy', 10, true),
('Кондиционеры', 'kondicionery', 11, true),
('Винные шкафы', 'vinnye-shkafy', 12, true),
('Водонагреватели', 'vodonagrevateli', 13, true),
('Аудиооборудование', 'audiooborudovanie', 14, true),
('Газовые и электрические плиты', 'plity', 15, true)
ON CONFLICT (slug) DO NOTHING;
