package com.example.omega.catalog.domain;

import com.example.omega.common.domain.BaseEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * ProductAttribute entity representing the join between Product and Attribute with actual values.
 * This is the many-to-many relationship that stores specific attribute values for each product.
 */
@Entity
@Table(name = "product_attributes", indexes = {
    @Index(name = "idx_product_attr_product", columnList = "product_id"),
    @Index(name = "idx_product_attr_attribute", columnList = "attribute_id"),
    @Index(name = "idx_product_attr_value", columnList = "value")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_product_attribute", columnNames = {"product_id", "attribute_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductAttribute extends BaseEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @NotNull
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "attribute_id", nullable = false)
    private Attribute attribute;

    @NotBlank
    @Column(nullable = false, columnDefinition = "TEXT")
    private String value;
}
