package com.example.omega.requests.domain;

import com.example.omega.catalog.domain.Product;
import com.example.omega.common.domain.BaseEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;

/**
 * RequestItem entity representing a product snapshot in a request.
 * Stores product details at the time of request creation (immutable snapshot).
 */
@Entity
@Table(name = "request_items", indexes = {
    @Index(name = "idx_request_item_request", columnList = "request_id"),
    @Index(name = "idx_request_item_product", columnList = "product_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RequestItem extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false)
    private Request request;

    @NotNull
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    // Snapshot of product details at request time
    @NotBlank
    @Size(max = 500)
    @Column(nullable = false, name = "product_name")
    private String productName;

    @Size(max = 255)
    @Column(name = "product_model")
    private String productModel;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, name = "product_sku")
    private String productSku;

    @Column(name = "product_url", length = 500)
    private String productUrl;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "price_at_time", precision = 19, scale = 2)
    private BigDecimal priceAtTime;

    @NotNull
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotal;

    /**
     * Calculate subtotal from price and quantity.
     */
    @Transient
    public BigDecimal calculateSubtotal() {
        if (priceAtTime == null) {
            return BigDecimal.ZERO;
        }
        return priceAtTime.multiply(BigDecimal.valueOf(quantity));
    }
}
