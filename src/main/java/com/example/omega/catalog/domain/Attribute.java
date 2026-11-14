package com.example.omega.catalog.domain;

import com.example.omega.common.domain.BaseEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Attribute entity representing product characteristics/specifications.
 * Examples: "Тип холодильника", "Объём", "Энергоэффективность", etc.
 */
@Entity
@Table(name = "attributes", indexes = {
    @Index(name = "idx_attribute_key", columnList = "attribute_key"),
    @Index(name = "idx_attribute_category", columnList = "category_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attribute extends BaseEntity {

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, name = "attribute_key", unique = true)
    private String key;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, name = "value_type", length = 50)
    @Builder.Default
    private ValueType valueType = ValueType.STRING;

    @Column(name = "unit_of_measure")
    private String unitOfMeasure;

    @Column(name = "is_filterable", nullable = false)
    @Builder.Default
    private Boolean isFilterable = false;

    @Column(name = "display_order")
    @Builder.Default
    private Integer displayOrder = 0;

    public enum ValueType {
        STRING,
        NUMBER,
        BOOLEAN,
        RANGE
    }
}
