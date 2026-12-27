package com.example.omega.admin;

import java.util.*;

/** Explicit allowlist shared by validation, SQL and the admin form renderer. */
public final class AdminSchema {
    public record Field(String key, String label, String type, boolean required, List<String> options) {}
    public record Resource(String key, String title, boolean manager, boolean create, List<Field> fields, List<String> readOnly) {}
    private static Field f(String spec) {
        String[] a=spec.split(":",-1); String type=a[1];
        return new Field(a[0],a[2],type.replace("!",""),type.endsWith("!"),a.length>3?List.of(a[3].split(",")):List.of());
    }
    private static Resource r(String key,String title,boolean manager,boolean create,String fields,String extra) {
        return new Resource(key,title,manager,create,Arrays.stream(fields.split(";")).map(AdminSchema::f).toList(),extra.isEmpty()?List.of():List.of(extra.split(",")));
    }
    public static final List<Resource> ALL=List.of(
      r("products","Товары",true,true,"name:text!:Название;sku:text!:Артикул;city:select!:Город:BISHKEK,KARAKOL;slug:slug!:URL товара;model_name:text:Модель;color_group:text:Группа цветов;color_name:text:Название цвета;color_hex:color:Оттенок;brand_id:ref!:Бренд:brands;category_id:ref!:Категория:categories;subcategory_id:ref:Подкатегория:categories;description:textarea:Описание;current_price:money:Цена, сом;old_price:money:Старая цена;stock_status:select!:Наличие:IN_STOCK,ON_ORDER,CHECK_AVAILABILITY,OUT_OF_STOCK;stock_quantity:number:Остаток;warranty_months:number:Гарантия, месяцев;display_priority:number:Приоритет;is_new:bool:Новинка;is_hit:bool:Хит;published:bool:Опубликован;seo_title:text:SEO заголовок;seo_description:textarea:SEO описание",""),
      r("categories","Категории",false,true,"name:text!:Название;slug:slug!:URL категории;parent_id:ref:Родительская категория:categories;description:textarea:Описание;image_url:image:Изображение;display_order:number:Порядок;published:bool:Опубликована;seo_title:text:SEO заголовок;seo_description:textarea:SEO описание",""),
      r("brands","Бренды",false,true,"name:text!:Название;slug:slug!:URL бренда;description:textarea:Описание;logo_url:image:Логотип;display_order:number:Порядок;published:bool:Опубликован",""),
      r("attributes","Характеристики",false,true,"attribute_key:slug!:Ключ;name:text!:Название;category_id:ref:Категория:categories;value_type:select!:Тип:STRING,NUMBER,BOOLEAN;unit_of_measure:text:Единица измерения;allowed_values:textarea:Допустимые значения (по одному в строке);is_filterable:bool:Показывать в фильтрах;display_order:number:Порядок",""),
      r("product_images","Фотографии товаров",true,true,"product_id:ref!:Товар:products;image_url:image!:Фотография;alt_text:text!:Описание фотографии;display_order:number:Порядок;is_primary:bool:Главная фотография",""),
      r("product_attributes","Значения характеристик",true,true,"product_id:ref!:Товар:products;attribute_id:ref!:Характеристика:attributes;value:text!:Значение",""),
      r("requests","Заявки",true,false,"status:select!:Статус:DRAFT,CONFIRMED,IN_PROCESSING,SHIPPED,COMPLETED,CANCELLED;manager_comment:textarea:Внутренний комментарий;customer_name:text:Имя клиента;customer_phone:text:Телефон клиента;customer_address:textarea:Адрес клиента","request_number,city,total,created_at"),
      r("reviews","Отзывы",true,false,"status:select!:Решение:PENDING,PUBLISHED,REJECTED;moderation_comment:textarea:Причина модерации","product_id,user_id,rating,comment,created_at"),
      r("banners","Баннеры",false,true,"title:text!:Заголовок;description:textarea:Описание;image_url:image!:Изображение для компьютера;mobile_image_url:image:Изображение для телефона;link_url:url:Ссылка;display_order:number:Порядок;published:bool:Опубликован;valid_from:date:Начало публикации;valid_until:date:Конец публикации",""),
      r("benefits","Преимущества",false,true,"title:text!:Заголовок;description:textarea:Описание;display_order:number:Порядок;published:bool:Опубликовано",""),
      r("pages","Страницы",false,true,"slug:select!:Адрес страницы:about,contacts,delivery,warranty,privacy,return;title:text!:Заголовок;content:textarea!:Текст;page_type:select!:Тип:ABOUT,CONTACTS,DELIVERY,WARRANTY,PRIVACY,RETURN;published:bool:Опубликована;seo_title:text:SEO заголовок;seo_description:textarea:SEO описание",""),
      r("promo_codes","Промокоды",false,true,"code:text!:Код;description:textarea:Описание;discount_type:select!:Тип скидки:PERCENTAGE,FIXED_AMOUNT;discount_value:money!:Размер скидки;min_purchase_amount:money:Минимальная сумма;valid_from:date!:Действует с;valid_until:date!:Действует до;usage_limit:number:Лимит использований;enabled:bool:Включён","usage_count"),
      r("settings","Настройки магазина",false,false,"setting_value:textarea:Значение","setting_key,description"),
      r("users","Пользователи и роли",false,false,"full_name:text:Имя;enabled:bool:Аккаунт активен;roles:roles!:Роли:CUSTOMER,MANAGER,ADMIN","email"),
      r("audit_log","Журнал изменений",false,false,"action:text:Действие","user_id,entity_type,entity_id,old_values,new_values,created_at")
    );
    public static Resource get(String key) {return ALL.stream().filter(r->r.key().equals(key)).findFirst().orElseThrow(()->new IllegalArgumentException("Неизвестный раздел"));}
}
