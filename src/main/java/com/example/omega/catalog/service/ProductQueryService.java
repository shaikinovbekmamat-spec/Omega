package com.example.omega.catalog.service;

import com.example.omega.catalog.dto.ProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.omega.catalog.domain.Product;
import com.example.omega.catalog.repository.ProductRepository;
import java.util.*;
import java.util.stream.Collectors;
import java.util.function.Function;

/** Materializes public responses inside the read transaction. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductQueryService {
    private final ProductService products;
    private final ProductRepository repository;

    private record Family(String group, Long brand, Long category) {
        static Family of(Product p) {
            return new Family(p.getColorGroup(), p.getBrand().getId(), p.getCategory().getId());
        }
    }

    // Fetch siblings once per page. Nested responses are leaves, never recursive.
    private Function<Product,ProductResponse> withColors(List<Product> items) {
        var groups = items.stream().map(Product::getColorGroup).filter(Objects::nonNull).distinct().toList();
        if (groups.isEmpty()) return ProductResponse::from;
        var colors = repository.findColors(items.getFirst().getCity(), groups).stream()
                .sorted(Comparator.comparing(Product::getId))
                .collect(Collectors.groupingBy(Family::of));
        return p -> {
            if (p.getColorGroup() == null) return ProductResponse.from(p);
            var siblings = colors.getOrDefault(Family.of(p), List.of()).stream()
                    .filter(other -> !other.getId().equals(p.getId())).map(ProductResponse::from).toList();
            return ProductResponse.from(p, siblings);
        };
    }

    public Page<ProductResponse> catalogPage(Page<Product> page) {
        return page.map(withColors(page.getContent()));
    }

    public Page<ProductResponse> findAllPublished(Pageable page) {
        return catalogPage(products.findAllPublished(page));
    }
    public Optional<ProductResponse> findBySlugWithDetails(String slug) {
        return products.findBySlugWithDetails(slug).map(p -> withColors(List.of(p)).apply(p));
    }
    public Page<ProductResponse> searchProducts(String query, Pageable page) {
        return catalogPage(products.searchProducts(query, page));
    }
    public Page<ProductResponse> findByCategory(Long id, Pageable page) {
        return catalogPage(products.findByCategory(id, page));
    }
    public Page<ProductResponse> findByBrand(Long id, Pageable page) {
        return catalogPage(products.findByBrand(id, page));
    }
    public Page<ProductResponse> findNewProducts(Pageable page) {
        return catalogPage(products.findNewProducts(page));
    }
    public Page<ProductResponse> findHitProducts(Pageable page) {
        return catalogPage(products.findHitProducts(page));
    }
    public ProductService.PriceRange getPriceRangeForCategory(Long id) {
        return products.getPriceRangeForCategory(id);
    }
    public boolean checkAvailability(Long id, int quantity) {
        return products.checkAvailability(id, quantity);
    }
}
