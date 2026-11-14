package com.example.omega.catalog.service;

import com.example.omega.catalog.dto.ProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

/** Materializes public responses inside the read transaction. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductQueryService {
    private final ProductService products;

    public Page<ProductResponse> findAllPublished(Pageable page) {
        return products.findAllPublished(page).map(ProductResponse::from);
    }
    public Optional<ProductResponse> findBySlugWithDetails(String slug) {
        return products.findBySlugWithDetails(slug).map(ProductResponse::from);
    }
    public Page<ProductResponse> searchProducts(String query, Pageable page) {
        return products.searchProducts(query, page).map(ProductResponse::from);
    }
    public Page<ProductResponse> findByCategory(Long id, Pageable page) {
        return products.findByCategory(id, page).map(ProductResponse::from);
    }
    public Page<ProductResponse> findByBrand(Long id, Pageable page) {
        return products.findByBrand(id, page).map(ProductResponse::from);
    }
    public Page<ProductResponse> findNewProducts(Pageable page) {
        return products.findNewProducts(page).map(ProductResponse::from);
    }
    public Page<ProductResponse> findHitProducts(Pageable page) {
        return products.findHitProducts(page).map(ProductResponse::from);
    }
    public ProductService.PriceRange getPriceRangeForCategory(Long id) {
        return products.getPriceRangeForCategory(id);
    }
    public boolean checkAvailability(Long id, int quantity) {
        return products.checkAvailability(id, quantity);
    }
}
