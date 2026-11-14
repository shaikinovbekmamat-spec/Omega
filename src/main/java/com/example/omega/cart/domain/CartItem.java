package com.example.omega.cart.domain;

import com.example.omega.catalog.domain.Product;
import com.example.omega.common.domain.BaseEntity;
import com.example.omega.identity.domain.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

/**
 * CartItem entity representing a product in the cart.
 * Supports both guest (session-based) and authenticated user carts.
 */
@Entity
@Table(name = "cart_items", indexes = {
    @Index(name = "idx_cart_item_user", columnList = "user_id"),
    @Index(name = "idx_cart_item_session", columnList = "session_id"),
    @Index(name = "idx_cart_item_product", columnList = "product_id")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_cart_user_product", columnNames = {"user_id", "product_id"}),
    @UniqueConstraint(name = "uk_cart_session_product", columnNames = {"session_id", "product_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "session_id", length = 255)
    private String sessionId;

    @NotNull
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer quantity;

    /**
     * Check if this cart item belongs to a guest.
     */
    @Transient
    public boolean isGuestCart() {
        return user == null && sessionId != null;
    }

    /**
     * Check if this cart item belongs to a user.
     */
    @Transient
    public boolean isUserCart() {
        return user != null;
    }
}
