package com.example.omega.catalog.service;

import com.example.omega.catalog.domain.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Service interface for Product operations.
 * Following Interface Segregation Principle (SOLID).
 */
public interface ProductService {

    /**
     * Find product by ID.
     */
    Optional<Product> findById(Long id);

    /**
     * Find product by slug with all details.
     */
    Optional<Product> findBySlugWithDetails(String slug);

    /**
     * Find product by SKU.
     */
    Optional<Product> findBySku(String sku);

    /**
     * Search products by query string.
     */
    Page<Product> searchProducts(String query, Pageable pageable);

    /**
     * Find products by category.
     */
    Page<Product> findByCategory(Long categoryId, Pageable pageable);

    /**
     * Find products by brand.
     */
    Page<Product> findByBrand(Long brandId, Pageable pageable);

    /**
     * Find new products.
     */
    Page<Product> findNewProducts(Pageable pageable);

    /**
     * Find hit products (bestsellers).
     */
    Page<Product> findHitProducts(Pageable pageable);

    /**
     * Find all published products.
     */
    Page<Product> findAllPublished(Pageable pageable);

    /**
     * Create new product.
     */
    Product create(Product product);

    /**
     * Update existing product.
     */
    Product update(Long id, Product product);

    /**
     * Delete product (soft delete by unpublishing).
     */
    void delete(Long id);

    /**
     * Publish product.
     */
    Product publish(Long id);

    /**
     * Unpublish product.
     */
    Product unpublish(Long id);

    /**
     * Get price range for category.
     */
    PriceRange getPriceRangeForCategory(Long categoryId);

    /**
     * Find products by IDs (for cart/wishlist).
     */
    List<Product> findByIds(List<Long> ids);

    /**
     * Check stock availability.
     */
    boolean checkAvailability(Long productId, int quantity);

    /**
     * Price range DTO.
     */
    record PriceRange(BigDecimal min, BigDecimal max) {}
}
