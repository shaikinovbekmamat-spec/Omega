package com.example.omega.catalog.repository;

import com.example.omega.catalog.domain.Attribute;
import com.example.omega.catalog.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Attribute entity operations.
 */
@Repository
public interface AttributeRepository extends JpaRepository<Attribute, Long> {

    /**
     * Find attribute by key.
     */
    Optional<Attribute> findByKey(String key);

    /**
     * Find filterable attributes for a category.
     */
    List<Attribute> findByCategoryAndIsFilterableTrueOrderByDisplayOrderAsc(Category category);

    /**
     * Find all attributes for a category.
     */
    List<Attribute> findByCategoryOrderByDisplayOrderAsc(Category category);

    /**
     * Check if key exists.
     */
    boolean existsByKey(String key);

    /**
     * Check if key exists excluding specific id.
     */
    boolean existsByKeyAndIdNot(String key, Long id);
}
