INSERT INTO settings(setting_key,setting_value,description,is_public)
VALUES('site.map_url','','Ссылка на магазин в 2GIS',true)
ON CONFLICT(setting_key) DO NOTHING;
