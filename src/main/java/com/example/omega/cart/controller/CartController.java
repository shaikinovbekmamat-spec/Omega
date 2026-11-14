package com.example.omega.cart.controller;

import com.example.omega.cart.service.CartService;
import com.example.omega.catalog.dto.ProductResponse;
import com.example.omega.identity.service.CurrentCustomer;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/v1/cart")
@RequiredArgsConstructor
@Transactional
public class CartController {
    private final CartService carts;
    private final CurrentCustomer customer;
    public record Item(ProductResponse product, int quantity) {}
    public record Add(@NotNull Long productId, @Min(1) @Max(99) int quantity) {}
    public record Quantity(@Min(1) @Max(99) int quantity) {}
    @GetMapping public List<Item> get(HttpServletRequest request) {
        return carts.getCartItems(customer.userId(request), customer.guestId(request)).stream()
                .map(i -> new Item(ProductResponse.from(i.getProduct()), i.getQuantity())).toList();
    }
    @PostMapping("/items") public List<Item> add(@Valid @RequestBody Add body, HttpServletRequest request) {
        carts.addItem(customer.userId(request), customer.guestId(request), body.productId(), body.quantity()); return get(request);
    }
    @PutMapping("/items/{id}") public List<Item> update(@PathVariable Long id, @Valid @RequestBody Quantity body, HttpServletRequest request) {
        carts.updateQuantity(customer.userId(request), customer.guestId(request), id, body.quantity()); return get(request);
    }
    @DeleteMapping("/items/{id}") public List<Item> remove(@PathVariable Long id, HttpServletRequest request) {
        carts.removeItem(customer.userId(request), customer.guestId(request), id); return get(request);
    }
    @DeleteMapping public void clear(HttpServletRequest request) { carts.clearCart(customer.userId(request), customer.guestId(request)); }
}
