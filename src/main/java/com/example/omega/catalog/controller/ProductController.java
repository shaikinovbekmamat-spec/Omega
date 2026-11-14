package com.example.omega.catalog.controller;

import com.example.omega.catalog.dto.ProductResponse;
import com.example.omega.catalog.service.ProductService;
import com.example.omega.catalog.service.ProductQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * REST API controller for Product operations.
 * Handles catalog browsing, search, and product details.
 */
@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Products", description = "Product catalog API")
public class ProductController {

    private final ProductQueryService productService;

    @GetMapping
    @Operation(summary = "Get all published products with pagination")
    public ResponseEntity<Page<ProductResponse>> getAllProducts(
            @PageableDefault(size = 24, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        log.debug("GET /api/v1/products - page: {}", pageable.getPageNumber());
        Page<ProductResponse> products = productService.findAllPublished(pageable);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/{slug}")
    @Operation(summary = "Get product by slug with full details")
    public ResponseEntity<ProductResponse> getProductBySlug(@PathVariable String slug) {
        log.debug("GET /api/v1/products/{}", slug);
        return productService.findBySlugWithDetails(slug)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    @Operation(summary = "Search products by query string")
    public ResponseEntity<Page<ProductResponse>> searchProducts(
            @RequestParam String q,
            @PageableDefault(size = 24) Pageable pageable) {
        log.debug("GET /api/v1/products/search?q={}", q);
        Page<ProductResponse> results = productService.searchProducts(q, pageable);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/category/{categoryId}")
    @Operation(summary = "Get products by category")
    public ResponseEntity<Page<ProductResponse>> getProductsByCategory(
            @PathVariable Long categoryId,
            @PageableDefault(size = 24) Pageable pageable) {
        log.debug("GET /api/v1/products/category/{}", categoryId);
        Page<ProductResponse> products = productService.findByCategory(categoryId, pageable);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/brand/{brandId}")
    @Operation(summary = "Get products by brand")
    public ResponseEntity<Page<ProductResponse>> getProductsByBrand(
            @PathVariable Long brandId,
            @PageableDefault(size = 24) Pageable pageable) {
        log.debug("GET /api/v1/products/brand/{}", brandId);
        Page<ProductResponse> products = productService.findByBrand(brandId, pageable);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/new")
    @Operation(summary = "Get new products")
    public ResponseEntity<Page<ProductResponse>> getNewProducts(
            @PageableDefault(size = 24) Pageable pageable) {
        log.debug("GET /api/v1/products/new");
        Page<ProductResponse> products = productService.findNewProducts(pageable);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/hits")
    @Operation(summary = "Get hit products (bestsellers)")
    public ResponseEntity<Page<ProductResponse>> getHitProducts(
            @PageableDefault(size = 24) Pageable pageable) {
        log.debug("GET /api/v1/products/hits");
        Page<ProductResponse> products = productService.findHitProducts(pageable);
        return ResponseEntity.ok(products);
    }

    @GetMapping("/category/{categoryId}/price-range")
    @Operation(summary = "Get price range for category")
    public ResponseEntity<ProductService.PriceRange> getPriceRange(@PathVariable Long categoryId) {
        log.debug("GET /api/v1/products/category/{}/price-range", categoryId);
        ProductService.PriceRange range = productService.getPriceRangeForCategory(categoryId);
        return ResponseEntity.ok(range);
    }

    @GetMapping("/{productId}/availability")
    @Operation(summary = "Check product availability")
    public ResponseEntity<AvailabilityResponse> checkAvailability(
            @PathVariable Long productId,
            @RequestParam(defaultValue = "1") int quantity) {
        log.debug("GET /api/v1/products/{}/availability?quantity={}", productId, quantity);
        boolean available = productService.checkAvailability(productId, quantity);
        return ResponseEntity.ok(new AvailabilityResponse(productId, quantity, available));
    }

    /**
     * Availability response DTO.
     */
    public record AvailabilityResponse(
            Long productId,
            int quantity,
            boolean available
    ) {}
}
