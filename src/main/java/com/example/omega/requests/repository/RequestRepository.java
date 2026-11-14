package com.example.omega.requests.repository;

import com.example.omega.identity.domain.User;
import com.example.omega.requests.domain.Request;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Repository for Request entity operations.
 */
@Repository
public interface RequestRepository extends JpaRepository<Request, Long> {

    /**
     * Find request by request number.
     */
    Optional<Request> findByRequestNumber(String requestNumber);

    /**
     * Find request by token (for public access to request details).
     */
    Optional<Request> findByToken(String token);

    /**
     * Find request by idempotency key (to prevent duplicates).
     */
    Optional<Request> findByIdempotencyKey(String idempotencyKey);

    /**
     * Find all requests for a user.
     */
    Page<Request> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    /**
     * Find requests by status.
     */
    Page<Request> findByStatusOrderByCreatedAtDesc(Request.RequestStatus status, Pageable pageable);

    /**
     * Find requests by user and status.
     */
    Page<Request> findByUserAndStatusOrderByCreatedAtDesc(User user, Request.RequestStatus status, Pageable pageable);

    /**
     * Count unconfirmed drafts older than specified time.
     */
    @Query("SELECT COUNT(r) FROM Request r WHERE r.status = 'DRAFT' AND r.createdAt < :cutoffTime")
    long countOldDrafts(@Param("cutoffTime") Instant cutoffTime);

    /**
     * Delete old unconfirmed drafts (cleanup job).
     */
    @Query("DELETE FROM Request r WHERE r.status = 'DRAFT' AND r.createdAt < :cutoffTime")
    void deleteOldDrafts(@Param("cutoffTime") Instant cutoffTime);

    /**
     * Find requests with expired tokens.
     */
    @Query("SELECT r FROM Request r WHERE r.tokenExpiresAt < :now")
    List<Request> findExpiredTokens(@Param("now") Instant now);
}
