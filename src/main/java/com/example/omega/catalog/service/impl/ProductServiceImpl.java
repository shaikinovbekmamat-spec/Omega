package com.example.omega.catalog.service.impl;

import com.example.omega.catalog.domain.Brand;
import com.example.omega.catalog.domain.Category;
import com.example.omega.catalog.domain.Product;
import com.example.omega.catalog.repository.BrandRepository;
import com.example.omega.catalog.repository.CategoryRepository;
import com.example.omega.catalog.repository.ProductRepository;
import com.example.omega.catalog.service.ProductService;
import com.example.omega.common.exception.ResourceNotFoundException;
import com.example.omega.catalog.service.StoreCity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of ProductService.
 * Thread-safe service with transactional support for concurrent access.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ProductServiceImpl implements ProductService {

    private final StoreCity storeCity;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;

    @Override
    public Optional<Product> findById(Long id) {
        log.debug("Finding product by id: {}", id);
        return productRepository.findByIdAndCity(id, storeCity.current())
                .filter(Product::getPublished);
    }

    @Override
    public Optional<Product> findBySlugWithDetails(String slug) {
        log.debug("Finding product by slug with details: {}", slug);
        return productRepository.findBySlugWithDetails(slug, storeCity.current());
    }

    @Override
    public Optional<Product> findBySku(String sku) {
        log.debug("Finding product by SKU: {}", sku);
        return productRepository.findBySku(sku).filter(p -> p.getCity() == storeCity.current());
    }

    @Override
    public Page<Product> searchProducts(String query, Pageable pageable) {
        log.debug("Searching products with query: {}, page: {}", query, pageable.getPageNumber());

        // Sanitize search query
        String sanitized = query.trim();
        if (sanitized.isEmpty()) {
            return Page.empty(pageable);
        }

        return productRepository.searchProducts(sanitized, storeCity.current(), pageable);
    }

    @Override
    public Page<Product> findByCategory(Long categoryId, Pageable pageable) {
        log.debug("Finding products by category: {}, page: {}", categoryId, pageable.getPageNumber());

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));

        return productRepository.findByCategoryAndCityAndPublishedTrue(category, storeCity.current(), pageable);
    }

    @Override
    public Page<Product> findByBrand(Long brandId, Pageable pageable) {
        log.debug("Finding products by brand: {}, page: {}", brandId, pageable.getPageNumber());

        Brand brand = brandRepository.findById(brandId)
                .orElseThrow(() -> new ResourceNotFoundException("Brand not found with id: " + brandId));

        return productRepository.findByBrandAndCityAndPublishedTrue(brand, storeCity.current(), pageable);
    }

    @Override
    public Page<Product> findNewProducts(Pageable pageable) {
        log.debug("Finding new products, page: {}", pageable.getPageNumber());
        return productRepository.findByCityAndIsNewTrueAndPublishedTrueOrderByCreatedAtDesc(storeCity.current(), pageable);
    }

    @Override
    public Page<Product> findHitProducts(Pageable pageable) {
        log.debug("Finding hit products, page: {}", pageable.getPageNumber());
        return productRepository.findByCityAndIsHitTrueAndPublishedTrueOrderByDisplayPriorityDesc(storeCity.current(), pageable);
    }

    @Override
    public Page<Product> findAllPublished(Pageable pageable) {
        log.debug("Finding all published products, page: {}", pageable.getPageNumber());
        return productRepository.findByCityAndPublishedTrue(storeCity.current(), pageable);
    }

    @Override
    @Transactional
    public Product create(Product product) {
        log.info("Creating new product: {}", product.getName());

        // Validate uniqueness
        if (productRepository.existsBySku(product.getSku())) {
            throw new IllegalArgumentException("Product with SKU already exists: " + product.getSku());
        }

        if (productRepository.existsBySlug(product.getSlug())) {
            throw new IllegalArgumentException("Product with slug already exists: " + product.getSlug());
        }

        // Set default values
        if (product.getPublished() == null) {
            product.setPublished(false);
        }

        Product saved = productRepository.save(product);
        log.info("Product created successfully with id: {}", saved.getId());

        return saved;
    }

    @Override
    @Transactional
    public Product update(Long id, Product product) {
        log.info("Updating product with id: {}", id);

        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        // Validate uniqueness for changed values
        if (!existing.getSku().equals(product.getSku()) &&
            productRepository.existsBySkuAndIdNot(product.getSku(), id)) {
            throw new IllegalArgumentException("Product with SKU already exists: " + product.getSku());
        }

        if (!existing.getSlug().equals(product.getSlug()) &&
            productRepository.existsBySlugAndIdNot(product.getSlug(), id)) {
            throw new IllegalArgumentException("Product with slug already exists: " + product.getSlug());
        }

        // Update fields (optimistic locking handles concurrent updates)
        existing.setCity(product.getCity());
        existing.setName(product.getName());
        existing.setSlug(product.getSlug());
        existing.setSku(product.getSku());
        existing.setModelName(product.getModelName());
        existing.setDescription(product.getDescription());
        existing.setBrand(product.getBrand());
        existing.setCategory(product.getCategory());
        existing.setSubcategory(product.getSubcategory());
        existing.setCurrentPrice(product.getCurrentPrice());
        existing.setOldPrice(product.getOldPrice());
        existing.setStockStatus(product.getStockStatus());
        existing.setStockQuantity(product.getStockQuantity());
        existing.setWarrantyMonths(product.getWarrantyMonths());
        existing.setDisplayPriority(product.getDisplayPriority());
        existing.setIsNew(product.getIsNew());
        existing.setIsHit(product.getIsHit());
        existing.setPublished(product.getPublished());
        existing.setSeoTitle(product.getSeoTitle());
        existing.setSeoDescription(product.getSeoDescription());

        Product updated = productRepository.save(existing);
        log.info("Product updated successfully: {}", id);

        return updated;
    }

    @Override
    @Transactional
    public void delete(Long id) {
        log.info("Deleting product with id: {}", id);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        // Soft delete by unpublishing
        product.setPublished(false);
        productRepository.save(product);

        log.info("Product unpublished (soft deleted): {}", id);
    }

    @Override
    @Transactional
    public Product publish(Long id) {
        log.info("Publishing product with id: {}", id);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        product.setPublished(true);
        Product published = productRepository.save(product);

        log.info("Product published successfully: {}", id);
        return published;
    }

    @Override
    @Transactional
    public Product unpublish(Long id) {
        log.info("Unpublishing product with id: {}", id);

        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

        product.setPublished(false);
        Product unpublished = productRepository.save(product);

        log.info("Product unpublished successfully: {}", id);
        return unpublished;
    }

    @Override
    public PriceRange getPriceRangeForCategory(Long categoryId) {
        log.debug("Getting price range for category: {}", categoryId);

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));

        BigDecimal min = productRepository.findMinPriceByCategory(category, storeCity.current());
        BigDecimal max = productRepository.findMaxPriceByCategory(category, storeCity.current());

        // Handle null values if no products in category
        min = min != null ? min : BigDecimal.ZERO;
        max = max != null ? max : BigDecimal.ZERO;

        return new PriceRange(min, max);
    }

    @Override
    public List<Product> findByIds(List<Long> ids) {
        log.debug("Finding products by IDs: {}", ids);

        if (ids == null || ids.isEmpty()) {
            return List.of();
        }

        return productRepository.findByIdsPublished(ids, storeCity.current());
    }

    @Override
    public boolean checkAvailability(Long productId, int quantity) {
        log.debug("Checking availability for product: {}, quantity: {}", productId, quantity);

        if (quantity <= 0) {
            return false;
        }

        Product product = productRepository.findByIdAndCity(productId, storeCity.current())
                .orElse(null);

        if (product == null || !product.getPublished()) {
            return false;
        }

        // Check stock status
        if (product.getStockStatus() == Product.StockStatus.OUT_OF_STOCK) {
            return false;
        }

        // Check quantity if stock is tracked
        if (product.getStockQuantity() != null) {
            return product.getStockQuantity() >= quantity;
        }

        // If stock quantity is not tracked, allow if status is not OUT_OF_STOCK
        return true;
    }
}
