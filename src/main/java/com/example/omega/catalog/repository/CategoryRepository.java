package com.example.omega.catalog.repository;

import com.example.omega.catalog.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Category entity operations.
 */
@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * Find category by slug.
     */
    Optional<Category> findBySlug(String slug);

    /**
     * Find all published categories.
     */
    List<Category> findByPublishedTrueOrderByDisplayOrderAsc();

    /**
     * Find all top-level categories (no parent).
     */
    @Query("SELECT c FROM Category c WHERE c.parent IS NULL AND c.published = true ORDER BY c.displayOrder ASC")
    List<Category> findRootCategoriesPublished();

    /**
     * Find children of a parent category.
     */
    List<Category> findByParentAndPublishedTrueOrderByDisplayOrderAsc(Category parent);

    /**
     * Check if slug exists (for uniqueness validation).
     */
    boolean existsBySlug(String slug);

    /**
     * Check if slug exists excluding specific id (for updates).
     */
    boolean existsBySlugAndIdNot(String slug, Long id);
}
