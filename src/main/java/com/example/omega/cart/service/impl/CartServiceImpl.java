package com.example.omega.cart.service.impl;

import com.example.omega.cart.domain.CartItem;
import com.example.omega.cart.repository.CartItemRepository;
import com.example.omega.cart.service.CartService;
import com.example.omega.catalog.domain.Product;
import com.example.omega.catalog.repository.ProductRepository;
import com.example.omega.common.exception.BusinessException;
import com.example.omega.common.exception.ResourceNotFoundException;
import com.example.omega.identity.domain.User;
import com.example.omega.identity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of CartService with thread-safe operations.
 * Handles both guest (session-based) and authenticated user carts.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CartServiceImpl implements CartService {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    private static final int MAX_QUANTITY = 99;

    @Override
    public List<CartItem> getCartItems(Long userId, String sessionId) {
        log.debug("Getting cart items for userId: {}, sessionId: {}", userId, sessionId);

        if (userId != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            return cartItemRepository.findByUserOrderByCreatedAtAsc(user);
        } else if (sessionId != null) {
            return cartItemRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
        } else {
            throw new IllegalArgumentException("Either userId or sessionId must be provided");
        }
    }

    @Override
    @Transactional
    public CartItem addItem(Long userId, String sessionId, Long productId, int quantity) {
        log.info("Adding item to cart - userId: {}, sessionId: {}, productId: {}, quantity: {}",
                userId, sessionId, productId, quantity);

        // Validate quantity
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Quantity must be between 1 and " + MAX_QUANTITY);
        }

        // Find product
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));

        // Check if product is available
        if (!product.getPublished()) {
            throw new BusinessException("PRODUCT_UNAVAILABLE", "Product is not available");
        }

        if (product.getStockStatus() == Product.StockStatus.OUT_OF_STOCK) {
            throw new BusinessException("PRODUCT_OUT_OF_STOCK", "Product is out of stock");
        }

        // Check stock quantity
        if (product.getStockQuantity() != null && quantity > product.getStockQuantity()) {
            throw new BusinessException("INSUFFICIENT_STOCK",
                    "Requested quantity exceeds available stock. Available: " + product.getStockQuantity());
        }

        // Find or create cart item
        CartItem cartItem;
        if (userId != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));

            Optional<CartItem> existing = cartItemRepository.findByUserAndProduct(user, product);
            if (existing.isPresent()) {
                cartItem = existing.get();
                int newQuantity = cartItem.getQuantity() + quantity;

                // Check max quantity
                if (newQuantity > MAX_QUANTITY) {
                    throw new BusinessException("MAX_QUANTITY_EXCEEDED",
                            "Maximum quantity per item is " + MAX_QUANTITY);
                }

                // Check stock for new quantity
                if (product.getStockQuantity() != null && newQuantity > product.getStockQuantity()) {
                    throw new BusinessException("INSUFFICIENT_STOCK",
                            "Total quantity exceeds available stock. Available: " + product.getStockQuantity());
                }

                cartItem.setQuantity(newQuantity);
            } else {
                cartItem = CartItem.builder()
                        .user(user)
                        .product(product)
                        .quantity(quantity)
                        .build();
            }
        } else if (sessionId != null) {
            Optional<CartItem> existing = cartItemRepository.findBySessionIdAndProduct(sessionId, product);
            if (existing.isPresent()) {
                cartItem = existing.get();
                int newQuantity = cartItem.getQuantity() + quantity;

                if (newQuantity > MAX_QUANTITY) {
                    throw new BusinessException("MAX_QUANTITY_EXCEEDED",
                            "Maximum quantity per item is " + MAX_QUANTITY);
                }

                if (product.getStockQuantity() != null && newQuantity > product.getStockQuantity()) {
                    throw new BusinessException("INSUFFICIENT_STOCK",
                            "Total quantity exceeds available stock. Available: " + product.getStockQuantity());
                }

                cartItem.setQuantity(newQuantity);
            } else {
                cartItem = CartItem.builder()
                        .sessionId(sessionId)
                        .product(product)
                        .quantity(quantity)
                        .build();
            }
        } else {
            throw new IllegalArgumentException("Either userId or sessionId must be provided");
        }

        CartItem saved = cartItemRepository.save(cartItem);
        log.info("Item added to cart successfully: {}", saved.getId());

        return saved;
    }

    @Override
    @Transactional
    public CartItem updateQuantity(Long userId, String sessionId, Long productId, int quantity) {
        log.info("Updating cart item quantity - userId: {}, sessionId: {}, productId: {}, quantity: {}",
                userId, sessionId, productId, quantity);

        // Validate quantity
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Quantity must be between 1 and " + MAX_QUANTITY);
        }

        // Find product
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));

        // Check stock quantity
        if (product.getStockQuantity() != null && quantity > product.getStockQuantity()) {
            throw new BusinessException("INSUFFICIENT_STOCK",
                    "Requested quantity exceeds available stock. Available: " + product.getStockQuantity());
        }

        // Find cart item
        CartItem cartItem;
        if (userId != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            cartItem = cartItemRepository.findByUserAndProduct(user, product)
                    .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        } else if (sessionId != null) {
            cartItem = cartItemRepository.findBySessionIdAndProduct(sessionId, product)
                    .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        } else {
            throw new IllegalArgumentException("Either userId or sessionId must be provided");
        }

        cartItem.setQuantity(quantity);
        CartItem updated = cartItemRepository.save(cartItem);

        log.info("Cart item quantity updated successfully: {}", updated.getId());
        return updated;
    }

    @Override
    @Transactional
    public void removeItem(Long userId, String sessionId, Long productId) {
        log.info("Removing item from cart - userId: {}, sessionId: {}, productId: {}",
                userId, sessionId, productId);

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + productId));

        if (userId != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            cartItemRepository.deleteByUserAndProduct(user, product);
        } else if (sessionId != null) {
            cartItemRepository.deleteBySessionIdAndProduct(sessionId, product);
        } else {
            throw new IllegalArgumentException("Either userId or sessionId must be provided");
        }

        log.info("Item removed from cart successfully");
    }

    @Override
    @Transactional
    public void clearCart(Long userId, String sessionId) {
        log.info("Clearing cart - userId: {}, sessionId: {}", userId, sessionId);

        if (userId != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            cartItemRepository.deleteByUser(user);
        } else if (sessionId != null) {
            cartItemRepository.deleteBySessionId(sessionId);
        } else {
            throw new IllegalArgumentException("Either userId or sessionId must be provided");
        }

        log.info("Cart cleared successfully");
    }

    @Override
    public CartSummary getCartSummary(Long userId, String sessionId) {
        log.debug("Getting cart summary for userId: {}, sessionId: {}", userId, sessionId);

        List<CartItem> items = getCartItems(userId, sessionId);

        int totalItems = items.stream()
                .mapToInt(CartItem::getQuantity)
                .sum();

        BigDecimal subtotal = items.stream()
                .filter(item -> item.getProduct().getCurrentPrice() != null)
                .map(item -> item.getProduct().getCurrentPrice()
                        .multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Discount will be calculated by PricingService
        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal total = subtotal.subtract(discount);

        return new CartSummary(totalItems, subtotal, discount, total);
    }

    @Override
    @Transactional
    public void migrateGuestCart(String sessionId, Long userId) {
        log.info("Migrating guest cart from session: {} to user: {}", sessionId, userId);

        if (sessionId == null || userId == null) {
            throw new IllegalArgumentException("Both sessionId and userId must be provided");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Get guest cart items
        List<CartItem> guestItems = cartItemRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);

        if (guestItems.isEmpty()) {
            log.debug("No guest cart items to migrate");
            return;
        }

        // Get user's existing cart items
        List<CartItem> userItems = cartItemRepository.findByUserOrderByCreatedAtAsc(user);

        // Merge carts
        for (CartItem guestItem : guestItems) {
            Optional<CartItem> existingUserItem = userItems.stream()
                    .filter(item -> item.getProduct().getId().equals(guestItem.getProduct().getId()))
                    .findFirst();

            if (existingUserItem.isPresent()) {
                // Merge quantities
                CartItem userItem = existingUserItem.get();
                int newQuantity = userItem.getQuantity() + guestItem.getQuantity();

                // Cap at MAX_QUANTITY
                if (newQuantity > MAX_QUANTITY) {
                    newQuantity = MAX_QUANTITY;
                }

                // Check stock
                if (guestItem.getProduct().getStockQuantity() != null &&
                    newQuantity > guestItem.getProduct().getStockQuantity()) {
                    newQuantity = guestItem.getProduct().getStockQuantity();
                }

                if (newQuantity <= 0) {
                    cartItemRepository.delete(userItem);
                } else {
                    userItem.setQuantity(newQuantity);
                    cartItemRepository.save(userItem);
                }
            } else {
                // Add guest item to user cart
                guestItem.setUser(user);
                guestItem.setSessionId(null);
                cartItemRepository.save(guestItem);
            }
        }

        // Delete remaining guest items
        cartItemRepository.deleteBySessionId(sessionId);

        log.info("Guest cart migrated successfully to user: {}", userId);
    }

    @Override
    public CartValidationResult validateCart(Long userId, String sessionId) {
        log.debug("Validating cart for userId: {}, sessionId: {}", userId, sessionId);

        List<CartItem> items = getCartItems(userId, sessionId);
        List<String> errors = new ArrayList<>();
        List<CartItemValidation> validations = new ArrayList<>();
        boolean allValid = true;

        for (CartItem item : items) {
            Product product = item.getProduct();
            boolean itemValid = true;
            String message = null;

            // Check if product is still published
            if (!product.getPublished()) {
                itemValid = false;
                allValid = false;
                message = "Product is no longer available";
                errors.add("Product " + product.getName() + " is no longer available");
            }

            // Check stock status
            if (product.getStockStatus() == Product.StockStatus.OUT_OF_STOCK) {
                itemValid = false;
                allValid = false;
                message = "Product is out of stock";
                errors.add("Product " + product.getName() + " is out of stock");
            }

            // Check quantity availability
            Integer maxQuantity = product.getStockQuantity();
            if (maxQuantity != null && item.getQuantity() > maxQuantity) {
                itemValid = false;
                allValid = false;
                message = "Requested quantity exceeds available stock";
                errors.add("Product " + product.getName() + " - only " + maxQuantity + " available");
            }

            // Note: Price changes are informational, not blocking
            boolean priceChanged = false;
            BigDecimal oldPrice = product.getCurrentPrice();
            BigDecimal newPrice = product.getCurrentPrice();

            validations.add(new CartItemValidation(
                    product.getId(),
                    product.getName(),
                    itemValid,
                    priceChanged,
                    oldPrice,
                    newPrice,
                    maxQuantity,
                    message
            ));
        }

        return new CartValidationResult(allValid, errors, validations);
    }

    @Override
    public long countItems(Long userId, String sessionId) {
        log.debug("Counting cart items for userId: {}, sessionId: {}", userId, sessionId);

        if (userId != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found"));
            return cartItemRepository.countByUser(user);
        } else if (sessionId != null) {
            return cartItemRepository.countBySessionId(sessionId);
        } else {
            throw new IllegalArgumentException("Either userId or sessionId must be provided");
        }
    }
}
