package com.example.omega.catalog.domain;

import com.example.omega.common.domain.BaseEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Product entity representing an item in the catalog.
 * Uses BigDecimal for precise money calculations to avoid float errors.
 * Supports inventory tracking, pricing, and multi-image galleries.
 */
@Entity
@Table(name = "products", indexes = {
    @Index(name = "idx_product_slug", columnList = "slug"),
    @Index(name = "idx_product_sku", columnList = "sku"),
    @Index(name = "idx_product_brand", columnList = "brand_id"),
    @Index(name = "idx_product_category", columnList = "category_id"),
    @Index(name = "idx_product_published", columnList = "published"),
    @Index(name = "idx_product_is_new", columnList = "is_new"),
    @Index(name = "idx_product_is_hit", columnList = "is_hit")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product extends BaseEntity {
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private City city = City.BISHKEK;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, unique = true)
    private String sku;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, unique = true)
    private String slug;

    @NotBlank
    @Size(max = 500)
    @Column(nullable = false)
    private String name;

    @Size(max = 255)
    @Column(name = "model_name")
    private String modelName;

    @Column(name = "color_group", length = 80)
    private String colorGroup;

    @Column(name = "color_name", length = 64)
    private String colorName;

    @Column(name = "color_hex", length = 7)
    private String colorHex;

    public String orderItemName() {
        return colorName == null ? name : name + " · " + colorName;
    }

    @Column(columnDefinition = "TEXT")
    private String description;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "brand_id", nullable = false)
    private Brand brand;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subcategory_id")
    private Category subcategory;

    // Price in minimum currency units (tyiyn for KGS, stored as kopecks equivalent)
    // Example: 10000.00 KGS = 1000000 tyiyn
    @Column(name = "current_price", precision = 19, scale = 2)
    private BigDecimal currentPrice;

    @Column(name = "old_price", precision = 19, scale = 2)
    private BigDecimal oldPrice;

    @NotBlank
    @Size(max = 3)
    @Column(nullable = false, length = 3)
    @Builder.Default
    private String currency = "KGS";

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private StockStatus stockStatus = StockStatus.IN_STOCK;

    @Column(name = "stock_quantity")
    private Integer stockQuantity;

    @Column(name = "warranty_months")
    private Integer warrantyMonths;

    @Column(name = "display_priority")
    @Builder.Default
    private Integer displayPriority = 0;

    @Column(name = "is_new", nullable = false)
    @Builder.Default
    private Boolean isNew = false;

    @Column(name = "is_hit", nullable = false)
    @Builder.Default
    private Boolean isHit = false;

    @Column(nullable = false)
    @Builder.Default
    private Boolean published = false;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("isPrimary DESC, displayOrder ASC, id ASC")
    @Builder.Default
    private List<ProductImage> images = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ProductAttribute> attributes = new ArrayList<>();

    @Column(name = "seo_title")
    private String seoTitle;

    @Column(name = "seo_description", columnDefinition = "TEXT")
    private String seoDescription;

    @Transient
    private Double averageRating;

    @Transient
    private Long reviewCount;

    /**
     * Calculate discount percentage if old price exists.
     */
    @Transient
    public Integer getDiscountPercentage() {
        if (oldPrice == null || currentPrice == null || oldPrice.compareTo(currentPrice) <= 0) {
            return null;
        }
        BigDecimal discount = oldPrice.subtract(currentPrice)
                .divide(oldPrice, 4, BigDecimal.ROUND_HALF_UP)
                .multiply(BigDecimal.valueOf(100));
        return discount.intValue();
    }

    /**
     * Check if product has discount.
     */
    @Transient
    public boolean hasDiscount() {
        return getDiscountPercentage() != null;
    }

    /**
     * Check if product is available for purchase.
     */
    @Transient
    public boolean isAvailableForPurchase() {
        return Boolean.TRUE.equals(published) && stockStatus != StockStatus.OUT_OF_STOCK
                && currentPrice != null && (stockQuantity == null || stockQuantity > 0);
    }

    /**
     * Add image to product.
     */
    public void addImage(ProductImage image) {
        images.add(image);
        image.setProduct(this);
    }

    /**
     * Remove image from product.
     */
    public void removeImage(ProductImage image) {
        images.remove(image);
        image.setProduct(null);
    }

    /**
     * Add attribute to product.
     */
    public void addAttribute(ProductAttribute attribute) {
        attributes.add(attribute);
        attribute.setProduct(this);
    }

    /**
     * Remove attribute from product.
     */
    public void removeAttribute(ProductAttribute attribute) {
        attributes.remove(attribute);
        attribute.setProduct(null);
    }

    public enum StockStatus {
        IN_STOCK("В наличии"),
        ON_ORDER("Под заказ"),
        CHECK_AVAILABILITY("Уточнить наличие"),
        OUT_OF_STOCK("Нет в наличии");

        private final String displayName;

        StockStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
