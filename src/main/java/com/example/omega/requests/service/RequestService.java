package com.example.omega.requests.service;

import com.example.omega.requests.domain.Request;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

/**
 * Service interface for Request operations.
 * Handles draft creation, WhatsApp link generation, and idempotency.
 */
public interface RequestService {

    /**
     * Create draft request from cart.
     * Implements idempotency via idempotencyKey.
     */
    Request createDraftFromCart(Long userId, String sessionId, String idempotencyKey);

    /**
     * Find request by ID.
     */
    Optional<Request> findById(Long id);

    /**
     * Find request by request number.
     */
    Optional<Request> findByRequestNumber(String requestNumber);

    /**
     * Find request by token (for public link).
     */
    Optional<Request> findByToken(String token);

    /**
     * Get user's requests.
     */
    Page<Request> getUserRequests(Long userId, Pageable pageable);

    /**
     * Get requests by status (for managers).
     */
    Page<Request> getRequestsByStatus(Request.RequestStatus status, Pageable pageable);

    /**
     * Update request status (manager action).
     */
    Request updateStatus(Long requestId, Request.RequestStatus newStatus, String managerComment);

    /**
     * Confirm request (manager action).
     */
    Request confirmRequest(Long requestId, String managerComment);

    /**
     * Cancel request.
     */
    Request cancelRequest(Long requestId, String reason);

    /**
     * Generate WhatsApp link for request.
     */
    WhatsAppLink generateWhatsAppLink(Long requestId, String baseUrl);

    /**
     * Validate request before WhatsApp redirect.
     */
    RequestValidation validateRequest(Long requestId);

    /**
     * Mark request as redirected to WhatsApp.
     */
    void markWhatsAppRedirect(Long requestId);

    /**
     * WhatsApp link result DTO.
     */
    record WhatsAppLink(
        String url,
        String message,
        boolean usesShortLink,
        String shortLinkUrl
    ) {}

    /**
     * Request validation result.
     */
    record RequestValidation(
        boolean valid,
        List<String> errors,
        List<ItemValidation> itemValidations
    ) {}

    /**
     * Individual item validation.
     */
    record ItemValidation(
        Long productId,
        String productName,
        boolean available,
        boolean priceChanged,
        String message
    ) {}
}
