package com.example.omega.catalog.repository;

import com.example.omega.catalog.domain.Attribute;
import com.example.omega.catalog.domain.Product;
import com.example.omega.catalog.domain.ProductAttribute;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for ProductAttribute entity operations.
 */
@Repository
public interface ProductAttributeRepository extends JpaRepository<ProductAttribute, Long> {

    /**
     * Find all attributes for a product.
     */
    List<ProductAttribute> findByProduct(Product product);

    /**
     * Find specific attribute value for a product.
     */
    Optional<ProductAttribute> findByProductAndAttribute(Product product, Attribute attribute);

    /**
     * Find products by attribute value (for filtering).
     */
    @Query("SELECT pa.product FROM ProductAttribute pa " +
           "WHERE pa.attribute = :attribute " +
           "AND pa.value = :value " +
           "AND pa.product.published = true")
    List<Product> findProductsByAttributeValue(
            @Param("attribute") Attribute attribute,
            @Param("value") String value);

    /**
     * Find distinct values for an attribute in a category (for filter options).
     */
    @Query("SELECT DISTINCT pa.value FROM ProductAttribute pa " +
           "WHERE pa.attribute = :attribute " +
           "AND pa.product.category.id = :categoryId " +
           "AND pa.product.published = true " +
           "ORDER BY pa.value")
    List<String> findDistinctValuesByAttributeAndCategory(
            @Param("attribute") Attribute attribute,
            @Param("categoryId") Long categoryId);

    /**
     * Delete all attributes for a product.
     */
    void deleteByProduct(Product product);
}
