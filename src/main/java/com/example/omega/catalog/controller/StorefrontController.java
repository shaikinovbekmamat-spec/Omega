package com.example.omega.catalog.controller;

import com.example.omega.catalog.domain.Product;
import com.example.omega.catalog.dto.ProductResponse;
import com.example.omega.catalog.repository.*;
import jakarta.persistence.criteria.Predicate;
import com.example.omega.catalog.service.StoreCity;
import com.example.omega.catalog.service.ProductQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/store")
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StorefrontController {
    private final CategoryRepository categories;
    private final BrandRepository brands;
    private final StoreCity storeCity;
    private final ProductRepository products;
    private final ProductQueryService queries;
    private final com.example.omega.admin.StoreSettings storeSettings;
    @Value("${app.store.name:Название магазина}") private String storeName;
    @Value("${app.whatsapp.number:}") private String whatsapp;

    @GetMapping("/settings")
    public Map<String, String> settings() { return storeSettings.publicSettings(); }

    @GetMapping("/selection")
    public List<ProductResponse> selection(@RequestParam List<Long> ids) {
        if (ids.size() > 100) throw new IllegalArgumentException("Не более 100 товаров за один запрос");
        return ids.isEmpty() ? List.of() : products.findByIdsPublished(ids, storeCity.current()).stream().map(ProductResponse::from).toList();
    }

    @GetMapping("/categories")
    public List<Map<String, Object>> categories() {
        return categories.findByPublishedTrueOrderByDisplayOrderAsc().stream().map(c -> {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", c.getId()); result.put("name", c.getName()); result.put("slug", c.getSlug());
            result.put("imageUrl", c.getImageUrl()); result.put("parentId", c.getParent() == null ? null : c.getParent().getId());
            return result;
        }).toList();
    }
    @GetMapping("/brands")
    public List<Map<String, Object>> brands() {
        return brands.findByPublishedTrueOrderByDisplayOrderAsc().stream().map(b -> {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", b.getId()); result.put("name", b.getName()); result.put("slug", b.getSlug()); result.put("logoUrl", b.getLogoUrl());
            return result;
        }).toList();
    }

    @GetMapping("/products")
    public Page<ProductResponse> catalog(@RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) String category, @RequestParam(required = false) List<Long> brand,
            @RequestParam(required = false) BigDecimal min, @RequestParam(required = false) BigDecimal max,
            @RequestParam(defaultValue = "false") boolean available, @RequestParam(defaultValue = "false") boolean fresh,
            @RequestParam(defaultValue = "false") boolean hit, @RequestParam(defaultValue = "false") boolean sale,
            @RequestParam(defaultValue = "popular") String sort, @RequestParam(defaultValue = "0") int page) {
        String term = q.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        var city = storeCity.current();
        Specification<Product> spec = (root, query, cb) -> {
            List<Predicate> filters = new ArrayList<>();
            filters.add(cb.isTrue(root.get("published")));
            filters.add(cb.equal(root.get("city"), city));
            if (!term.isEmpty()) {
                String escaped = term.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
                String like = "%" + escaped + "%";
                filters.add(cb.or(cb.like(cb.lower(root.get("name")), like, '\\'),
                        cb.like(cb.lower(root.get("modelName")), like, '\\'), cb.like(cb.lower(root.get("sku")), like, '\\'),
                        cb.like(cb.lower(root.join("brand").get("name")), like, '\\')));
            }
            if (category != null && !category.isBlank()) filters.add(cb.equal(root.get("category").get("slug"), category));
            if (brand != null && !brand.isEmpty()) filters.add(root.get("brand").get("id").in(brand));
            if (min != null) filters.add(cb.greaterThanOrEqualTo(root.get("currentPrice"), min));
            if (max != null) filters.add(cb.lessThanOrEqualTo(root.get("currentPrice"), max));
            if (available) {
                filters.add(cb.equal(root.get("stockStatus"), Product.StockStatus.IN_STOCK));
                filters.add(cb.or(cb.isNull(root.get("stockQuantity")), cb.greaterThan(root.get("stockQuantity"), 0)));
            }
            if (fresh) filters.add(cb.isTrue(root.get("isNew")));
            if (hit) filters.add(cb.isTrue(root.get("isHit")));
            if (sale) filters.add(cb.greaterThan(root.get("oldPrice"), root.get("currentPrice")));
            return cb.and(filters.toArray(Predicate[]::new));
        };
        Sort order = switch (sort) {
            case "price-asc" -> Sort.by("currentPrice").ascending();
            case "price-desc" -> Sort.by("currentPrice").descending();
            case "new" -> Sort.by("createdAt").descending();
            default -> Sort.by("displayPriority").descending();
        };
        // Pick a matching SKU per family before pagination, including for searches by exact SKU.
        Specification<Product> representative = (root, query, cb) -> {
            var better = query.subquery(Long.class);
            var other = better.from(Product.class);
            var field = order.iterator().next();
            var a = other.<Comparable>get(field.getProperty());
            var b = root.<Comparable>get(field.getProperty());
            Predicate earlier = field.isAscending() ? cb.lessThan(a, b) : cb.greaterThan(a, b);
            Predicate tied = cb.or(cb.equal(a,b), cb.and(a.isNull(), b.isNull()));
            better.select(other.get("id")).where(spec.toPredicate(other, query, cb),
                    cb.equal(other.get("colorGroup"), root.get("colorGroup")),
                    cb.equal(other.get("brand"), root.get("brand")),
                    cb.equal(other.get("category"), root.get("category")),
                    cb.or(earlier, cb.and(a.isNotNull(), b.isNull()),
                            cb.and(tied, cb.lessThan(other.get("id"), root.get("id")))));
            return cb.or(root.get("colorGroup").isNull(), cb.not(cb.exists(better)));
        };
        var pageable = PageRequest.of(Math.max(0, page), 24, order.and(Sort.by("id")));
        return queries.catalogPage(products.findAll(spec.and(representative), pageable));
    }
}
