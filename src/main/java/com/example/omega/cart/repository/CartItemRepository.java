package com.example.omega.cart.repository;

import com.example.omega.cart.domain.CartItem;
import com.example.omega.catalog.domain.City;
import com.example.omega.catalog.domain.Product;
import com.example.omega.identity.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for CartItem entity operations.
 */
@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    /**
     * Find all cart items for a user.
     */
    List<CartItem> findByUserAndProductCityOrderByCreatedAtAsc(User user, City city);
    List<CartItem> findByUserOrderByCreatedAtAsc(User user);

    /**
     * Find all cart items for a session (guest cart).
     */
    List<CartItem> findBySessionIdAndProductCityOrderByCreatedAtAsc(String sessionId, City city);
    List<CartItem> findBySessionIdOrderByCreatedAtAsc(String sessionId);

    /**
     * Find specific cart item for user and product.
     */
    Optional<CartItem> findByUserAndProduct(User user, Product product);

    /**
     * Find specific cart item for session and product.
     */
    Optional<CartItem> findBySessionIdAndProduct(String sessionId, Product product);

    /**
     * Delete all cart items for a user.
     */
    void deleteByUser(User user);

    /**
     * Delete all cart items for a session.
     */
    void deleteBySessionId(String sessionId);

    /**
     * Delete specific cart item for user and product.
     */
    void deleteByUserAndProduct(User user, Product product);

    /**
     * Delete specific cart item for session and product.
     */
    void deleteBySessionIdAndProduct(String sessionId, Product product);

    /**
     * Count cart items for a user.
     */
    long countByUser(User user);

    /**
     * Count cart items for a session.
     */
    long countBySessionId(String sessionId);

    /**
     * Migrate guest cart to user cart (on login).
     */
    @Modifying
    @Query("UPDATE CartItem c SET c.user = :user, c.sessionId = null WHERE c.sessionId = :sessionId")
    void migrateGuestCartToUser(@Param("sessionId") String sessionId, @Param("user") User user);

    /**
     * Delete old guest carts (older than 30 days).
     */
    @Modifying
    @Query("DELETE FROM CartItem c WHERE c.sessionId IS NOT NULL AND c.createdAt < :cutoffDate")
    void deleteOldGuestCarts(@Param("cutoffDate") java.time.Instant cutoffDate);
}
