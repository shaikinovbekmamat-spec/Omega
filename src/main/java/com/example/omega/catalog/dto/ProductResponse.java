package com.example.omega.catalog.dto;

import com.example.omega.catalog.domain.*;
import java.math.BigDecimal;
import java.util.List;

/** A finite public representation; no Hibernate proxies or back references. */
public record ProductResponse(
        Long id, City city, String sku, String slug, String name, String modelName, String description,
        BrandResponse brand, CategoryResponse category, CategoryResponse subcategory,
        BigDecimal currentPrice, BigDecimal oldPrice, String currency,
        Product.StockStatus stockStatus, Integer stockQuantity, Integer warrantyMonths,
        Integer displayPriority, Boolean isNew, Boolean isHit, Boolean published,
        String seoTitle, String seoDescription, Integer discountPercentage,
        boolean availableForPurchase, List<ImageResponse> images, List<AttributeResponse> attributes,
        String colorName, String colorHex, List<ProductResponse> otherColors) {

    public static ProductResponse from(Product p) {
        return from(p, List.of());
    }

    public static ProductResponse from(Product p, List<ProductResponse> otherColors) {
        Brand b = p.getBrand();
        return new ProductResponse(p.getId(), p.getCity(), p.getSku(), p.getSlug(), p.getName(),
                p.getModelName(), p.getDescription(),
                b == null ? null : new BrandResponse(b.getId(), b.getName(), b.getSlug(), b.getLogoUrl()),
                CategoryResponse.from(p.getCategory()), CategoryResponse.from(p.getSubcategory()),
                p.getCurrentPrice(), p.getOldPrice(), p.getCurrency(), p.getStockStatus(),
                p.getStockQuantity(), p.getWarrantyMonths(), p.getDisplayPriority(),
                p.getIsNew(), p.getIsHit(), p.getPublished(), p.getSeoTitle(), p.getSeoDescription(),
                p.getDiscountPercentage(), p.isAvailableForPurchase(),
                p.getImages().stream().map(i -> new ImageResponse(i.getId(), i.getImageUrl(),
                        i.getAltText(), i.getDisplayOrder(), i.getIsPrimary())).toList(),
                p.getAttributes().stream().map(a -> new AttributeResponse(a.getId(),
                        a.getAttribute().getKey(), a.getAttribute().getName(), a.getValue(),
                        a.getAttribute().getUnitOfMeasure())).toList(),
                p.getColorName(), p.getColorHex(), otherColors);
    }

    public record BrandResponse(Long id, String name, String slug, String logoUrl) {}
    public record CategoryResponse(Long id, String name, String slug, Long parentId) {
        static CategoryResponse from(Category c) {
            return c == null ? null : new CategoryResponse(c.getId(), c.getName(), c.getSlug(),
                    c.getParent() == null ? null : c.getParent().getId());
        }
    }
    public record ImageResponse(Long id, String imageUrl, String altText, Integer displayOrder, Boolean isPrimary) {}
    public record AttributeResponse(Long id, String key, String name, String value, String unitOfMeasure) {}
}
