package com.example.omega.catalog.repository;

import com.example.omega.catalog.domain.Brand;
import com.example.omega.catalog.domain.City;
import com.example.omega.catalog.domain.Category;
import com.example.omega.catalog.domain.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Product entity operations.
 * Uses JpaSpecificationExecutor for complex filtering scenarios.
 */
@Repository
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    @Query("""
        SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.images
        WHERE p.city = :city AND p.published = true AND p.colorGroup IN :groups
        """)
    List<Product> findColors(@Param("city") City city, @Param("groups") List<String> groups);

    Optional<Product> findByIdAndCity(Long id, City city);

    Page<Product> findByCityAndPublishedTrue(City city, Pageable pageable);

    /**
     * Find product by slug with eager loading of images and brand.
     */
    @Query("SELECT DISTINCT p FROM Product p " +
           "LEFT JOIN FETCH p.images " +
           "LEFT JOIN FETCH p.brand " +
           "LEFT JOIN FETCH p.category " +
           "WHERE p.slug = :slug AND p.city = :city AND p.published = true")
    Optional<Product> findBySlugWithDetails(@Param("slug") String slug, @Param("city") City city);

    /**
     * Find product by SKU.
     */
    Optional<Product> findBySku(String sku);

    /**
     * Search products by name, model, SKU, or brand name (for search functionality).
     */
    @Query("SELECT DISTINCT p FROM Product p " +
           "LEFT JOIN p.brand b " +
           "WHERE p.published = true AND p.city = :city " +
           "AND (LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(p.modelName) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :query, '%')) " +
           "OR LOWER(b.name) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Product> searchProducts(@Param("query") String query, @Param("city") City city, Pageable pageable);

    /**
     * Find products by category with pagination.
     */
    Page<Product> findByCategoryAndCityAndPublishedTrue(Category category, City city, Pageable pageable);

    /**
     * Find products by brand with pagination.
     */
    Page<Product> findByBrandAndCityAndPublishedTrue(Brand brand, City city, Pageable pageable);

    /**
     * Find new products.
     */
    Page<Product> findByCityAndIsNewTrueAndPublishedTrueOrderByCreatedAtDesc(City city, Pageable pageable);

    /**
     * Find hit products (bestsellers).
     */
    Page<Product> findByCityAndIsHitTrueAndPublishedTrueOrderByDisplayPriorityDesc(City city, Pageable pageable);

    /**
     * Find products by category and price range.
     */
    @Query("SELECT p FROM Product p WHERE p.category = :category " +
           "AND p.published = true " +
           "AND p.currentPrice BETWEEN :minPrice AND :maxPrice")
    Page<Product> findByCategoryAndPriceRange(
            @Param("category") Category category,
            @Param("minPrice") BigDecimal minPrice,
            @Param("maxPrice") BigDecimal maxPrice,
            Pageable pageable);

    /**
     * Find products by multiple brands (for filter).
     */
    @Query("SELECT p FROM Product p WHERE p.brand IN :brands AND p.published = true")
    Page<Product> findByBrandsIn(@Param("brands") List<Brand> brands, Pageable pageable);

    /**
     * Get price range for a category.
     */
    @Query("SELECT MIN(p.currentPrice) FROM Product p WHERE p.category = :category AND p.city = :city AND p.published = true")
    BigDecimal findMinPriceByCategory(@Param("category") Category category, @Param("city") City city);

    @Query("SELECT MAX(p.currentPrice) FROM Product p WHERE p.category = :category AND p.city = :city AND p.published = true")
    BigDecimal findMaxPriceByCategory(@Param("category") Category category, @Param("city") City city);

    /**
     * Count products by category.
     */
    long countByCategoryAndPublishedTrue(Category category);

    /**
     * Check if SKU exists.
     */
    boolean existsBySku(String sku);

    /**
     * Check if SKU exists excluding specific id.
     */
    boolean existsBySkuAndIdNot(String sku, Long id);

    /**
     * Check if slug exists.
     */
    boolean existsBySlug(String slug);

    /**
     * Check if slug exists excluding specific id.
     */
    boolean existsBySlugAndIdNot(String slug, Long id);

    /**
     * Find products by IDs (for cart/wishlist operations).
     */
    @Query("SELECT p FROM Product p WHERE p.id IN :ids AND p.city = :city AND p.published = true")
    List<Product> findByIdsPublished(@Param("ids") List<Long> ids, @Param("city") City city);
}
