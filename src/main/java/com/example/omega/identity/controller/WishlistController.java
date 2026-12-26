package com.example.omega.identity.controller;

import com.example.omega.catalog.dto.ProductResponse;
import com.example.omega.catalog.repository.ProductRepository;
import com.example.omega.identity.service.CurrentCustomer;
import jakarta.servlet.http.HttpServletRequest;
import com.example.omega.catalog.service.StoreCity;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@RestController
@RequestMapping("/api/v1/wishlist")
@RequiredArgsConstructor
@Transactional
public class WishlistController {
    private final CurrentCustomer customer;
    private final JdbcTemplate jdbc;
    private final StoreCity storeCity;
    private final ProductRepository products;
    private Long user(HttpServletRequest request) {
        Long id = customer.userId(request);
        if (id == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return id;
    }
    @GetMapping public List<ProductResponse> get(HttpServletRequest request) {
        List<Long> ids = jdbc.queryForList("SELECT product_id FROM wishlist_items WHERE user_id=? ORDER BY created_at", Long.class, user(request));
        return ids.isEmpty() ? List.of() : products.findByIdsPublished(ids, storeCity.current()).stream().map(ProductResponse::from).toList();
    }
    @PostMapping("/{id}") public void add(@PathVariable Long id, HttpServletRequest request) {
        Long userId = user(request);
        if (products.findByIdAndCity(id, storeCity.current()).filter(p -> p.getPublished()).isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        jdbc.update("INSERT INTO wishlist_items(user_id,product_id) VALUES (?,?) ON CONFLICT (user_id,product_id) DO NOTHING", userId, id);
    }
    @DeleteMapping("/{id}") public void delete(@PathVariable Long id, HttpServletRequest request) {
        jdbc.update("DELETE FROM wishlist_items WHERE user_id=? AND product_id=? AND product_id IN (SELECT id FROM products WHERE city=?)",
                user(request), id, storeCity.current().name());
    }
}
