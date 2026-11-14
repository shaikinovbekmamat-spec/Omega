package com.example.omega.catalog.repository;

import com.example.omega.catalog.domain.Brand;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Brand entity operations.
 */
@Repository
public interface BrandRepository extends JpaRepository<Brand, Long> {

    /**
     * Find brand by slug.
     */
    Optional<Brand> findBySlug(String slug);

    /**
     * Find all published brands ordered by display order.
     */
    List<Brand> findByPublishedTrueOrderByDisplayOrderAsc();

    /**
     * Search brands by name (case-insensitive).
     */
    List<Brand> findByNameContainingIgnoreCaseAndPublishedTrue(String name);

    /**
     * Check if slug exists (for uniqueness validation).
     */
    boolean existsBySlug(String slug);

    /**
     * Check if slug exists excluding specific id (for updates).
     */
    boolean existsBySlugAndIdNot(String slug, Long id);

    /**
     * Check if name exists (for uniqueness validation).
     */
    boolean existsByName(String name);

    /**
     * Check if name exists excluding specific id (for updates).
     */
    boolean existsByNameAndIdNot(String name, Long id);
}
