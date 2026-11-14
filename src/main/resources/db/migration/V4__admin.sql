CREATE TABLE media_files (
 id UUID PRIMARY KEY, data BYTEA NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
ALTER TABLE attributes ADD COLUMN allowed_values TEXT;
CREATE TABLE benefits (
 id BIGSERIAL PRIMARY KEY, title VARCHAR(255) NOT NULL, description TEXT,
 display_order INTEGER NOT NULL DEFAULT 0, published BOOLEAN NOT NULL DEFAULT false,
 version BIGINT NOT NULL DEFAULT 0, created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- Do not publish the example contact details from the initial schema.
UPDATE settings SET setting_value='' WHERE
 (setting_key='site.email' AND setting_value='info@example.com') OR
 (setting_key='site.phone' AND setting_value='+996700000000') OR
 (setting_key='site.whatsapp' AND setting_value='996700000000') OR
 (setting_key='site.address' AND setting_value='г. Бишкек, ул. Примерная 1');
UPDATE settings SET setting_value='OMEGA' WHERE setting_key='site.name' AND setting_value='Название магазина';
INSERT INTO settings(setting_key,setting_value,description,is_public) VALUES
 ('site.logo','/omega-logo.svg','Логотип',true),
 ('site.url','','Домен магазина',true),
 ('site.seo_title','','SEO заголовок',true),
 ('site.seo_description','','SEO описание',true)
 ON CONFLICT DO NOTHING;
