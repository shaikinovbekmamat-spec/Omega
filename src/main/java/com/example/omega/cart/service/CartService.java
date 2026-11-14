package com.example.omega.cart.service;

import com.example.omega.cart.domain.CartItem;

import java.math.BigDecimal;
import java.util.List;

/**
 * Service interface for Cart operations.
 * Supports both guest (session-based) and authenticated user carts.
 */
public interface CartService {

    /**
     * Get all items in cart (guest or user).
     */
    List<CartItem> getCartItems(Long userId, String sessionId);

    /**
     * Add item to cart or update quantity if exists.
     */
    CartItem addItem(Long userId, String sessionId, Long productId, int quantity);

    /**
     * Update item quantity.
     */
    CartItem updateQuantity(Long userId, String sessionId, Long productId, int quantity);

    /**
     * Remove item from cart.
     */
    void removeItem(Long userId, String sessionId, Long productId);

    /**
     * Clear entire cart.
     */
    void clearCart(Long userId, String sessionId);

    /**
     * Get cart summary (total items, total price).
     */
    CartSummary getCartSummary(Long userId, String sessionId);

    /**
     * Migrate guest cart to user cart (on login).
     */
    void migrateGuestCart(String sessionId, Long userId);

    /**
     * Validate cart items (check availability, prices).
     */
    CartValidationResult validateCart(Long userId, String sessionId);

    /**
     * Count items in cart.
     */
    long countItems(Long userId, String sessionId);

    /**
     * Cart summary DTO.
     */
    record CartSummary(
        int totalItems,
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal total
    ) {}

    /**
     * Cart validation result DTO.
     */
    record CartValidationResult(
        boolean valid,
        List<String> errors,
        List<CartItemValidation> itemValidations
    ) {}

    /**
     * Individual cart item validation.
     */
    record CartItemValidation(
        Long productId,
        String productName,
        boolean available,
        boolean priceChanged,
        BigDecimal oldPrice,
        BigDecimal newPrice,
        Integer maxQuantity,
        String message
    ) {}
}
