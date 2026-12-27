package com.example.omega.requests.service.impl;

import com.example.omega.cart.domain.CartItem;
import com.example.omega.cart.service.CartService;
import com.example.omega.catalog.domain.Product;
import com.example.omega.common.exception.BusinessException;
import com.example.omega.common.exception.ResourceNotFoundException;
import com.example.omega.identity.domain.User;
import com.example.omega.identity.repository.UserRepository;
import com.example.omega.requests.domain.Request;
import com.example.omega.requests.domain.RequestItem;
import com.example.omega.requests.repository.RequestRepository;
import com.example.omega.requests.service.RequestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.UnsupportedEncodingException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Implementation of RequestService with WhatsApp integration.
 * Handles draft creation, validation, and WhatsApp link generation per TZ requirements.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class RequestServiceImpl implements RequestService {

    private final RequestRepository requestRepository;
    private final CartService cartService;
    private final UserRepository userRepository;

    @Value("${app.whatsapp.number}")
    private String whatsappNumber;

    @Value("${app.whatsapp.message-url-threshold:1800}")
    private int messageUrlThreshold;

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_LENGTH = 32;
    private static final int TOKEN_VALIDITY_DAYS = 7;

    @Override
    @Transactional
    public Request createDraftFromCart(Long userId, String sessionId, String idempotencyKey) {
        log.info("Creating draft request - userId: {}, sessionId: {}, idempotencyKey: {}",
                userId, sessionId, idempotencyKey);

        // Check idempotency
        if (idempotencyKey != null) {
            Optional<Request> existing = requestRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                log.info("Returning existing request for idempotency key: {}", idempotencyKey);
                return existing.get();
            }
        }

        // Get cart items
        List<CartItem> cartItems = cartService.getCartItems(userId, sessionId);
        if (cartItems.isEmpty()) {
            throw new BusinessException("CART_EMPTY", "Cannot create request from empty cart");
        }

        // Validate cart
        CartService.CartValidationResult validation = cartService.validateCart(userId, sessionId);
        if (!validation.valid()) {
            throw new BusinessException("CART_INVALID", "Cart validation failed: " + String.join(", ", validation.errors()));
        }

        // Calculate totals
        BigDecimal subtotal = cartItems.stream()
                .filter(item -> item.getProduct().getCurrentPrice() != null)
                .map(item -> item.getProduct().getCurrentPrice()
                        .multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discount = BigDecimal.ZERO;
        BigDecimal total = subtotal.subtract(discount);

        // Generate request number
        String requestNumber = generateRequestNumber();

        // Generate secure token for public access
        String token = generateSecureToken();
        Instant tokenExpiry = Instant.now().plus(TOKEN_VALIDITY_DAYS, ChronoUnit.DAYS);

        // Create request
        Request.RequestBuilder requestBuilder = Request.builder()
                .city(cartItems.getFirst().getProduct().getCity())
                .requestNumber(requestNumber)
                .sessionId(sessionId)
                .status(Request.RequestStatus.DRAFT)
                .subtotal(subtotal)
                .discount(discount)
                .total(total)
                .token(token)
                .tokenExpiresAt(tokenExpiry)
                .idempotencyKey(idempotencyKey);

        // Associate with user if authenticated
        if (userId != null) {
            User user = userRepository.findById(userId).orElse(null);
            requestBuilder.user(user);
        }

        Request request = requestBuilder.build();

        // Add items
        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();

            RequestItem requestItem = RequestItem.builder()
                    .request(request)
                    .product(product)
                    .productName(product.orderItemName())
                    .productModel(product.getModelName())
                    .productSku(product.getSku())
                    .quantity(cartItem.getQuantity())
                    .priceAtTime(product.getCurrentPrice())
                    .subtotal(product.getCurrentPrice() != null
                            ? product.getCurrentPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()))
                            : BigDecimal.ZERO)
                    .build();

            request.addItem(requestItem);
        }

        Request saved = requestRepository.save(request);
        log.info("Draft request created successfully: {}", saved.getRequestNumber());

        return saved;
    }

    @Override
    public Optional<Request> findById(Long id) {
        return requestRepository.findById(id);
    }

    @Override
    public Optional<Request> findByRequestNumber(String requestNumber) {
        return requestRepository.findByRequestNumber(requestNumber);
    }

    @Override
    public Optional<Request> findByToken(String token) {
        Optional<Request> request = requestRepository.findByToken(token);

        // Check token expiry
        if (request.isPresent() && request.get().isTokenExpired()) {
            log.warn("Attempted to access request with expired token: {}", token);
            return Optional.empty();
        }

        return request;
    }

    @Override
    public Page<Request> getUserRequests(Long userId, Pageable pageable) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return requestRepository.findByUserOrderByCreatedAtDesc(user, pageable);
    }

    @Override
    public Page<Request> getRequestsByStatus(Request.RequestStatus status, Pageable pageable) {
        return requestRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
    }

    @Override
    @Transactional
    public Request updateStatus(Long requestId, Request.RequestStatus newStatus, String managerComment) {
        log.info("Updating request status - id: {}, newStatus: {}", requestId, newStatus);

        Request request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found with id: " + requestId));

        request.setStatus(newStatus);

        if (managerComment != null && !managerComment.isBlank()) {
            request.setManagerComment(managerComment);
        }

        if (newStatus == Request.RequestStatus.CONFIRMED && request.getConfirmedAt() == null) {
            request.setConfirmedAt(Instant.now());
        }

        Request updated = requestRepository.save(request);
        log.info("Request status updated successfully: {}", requestId);

        return updated;
    }

    @Override
    @Transactional
    public Request confirmRequest(Long requestId, String managerComment) {
        return updateStatus(requestId, Request.RequestStatus.CONFIRMED, managerComment);
    }

    @Override
    @Transactional
    public Request cancelRequest(Long requestId, String reason) {
        return updateStatus(requestId, Request.RequestStatus.CANCELLED, reason);
    }

    @Override
    public WhatsAppLink generateWhatsAppLink(Long requestId, String baseUrl) {
        log.debug("Generating WhatsApp link for request: {}", requestId);

        Request request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found with id: " + requestId));

        // Build message
        String message = buildWhatsAppMessage(request, baseUrl);

        // Check if message is too long (per TZ: threshold 1800 chars)
        boolean usesShortLink = false;
        String shortLinkUrl = null;

        if (message.length() > messageUrlThreshold) {
            log.info("Message exceeds threshold ({}), using short link for request: {}",
                    messageUrlThreshold, requestId);
            usesShortLink = true;
            shortLinkUrl = baseUrl + "/requests/" + request.getToken();
            message = buildShortWhatsAppMessage(request, shortLinkUrl);
        }

        // Generate WhatsApp URL
        String encodedMessage = urlEncode(message);
        String whatsappUrl = String.format("https://wa.me/%s?text=%s", whatsappNumber, encodedMessage);

        return new WhatsAppLink(whatsappUrl, message, usesShortLink, shortLinkUrl);
    }

    @Override
    public RequestValidation validateRequest(Long requestId) {
        log.debug("Validating request: {}", requestId);

        Request request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found with id: " + requestId));

        List<String> errors = new ArrayList<>();
        List<ItemValidation> itemValidations = new ArrayList<>();
        boolean allValid = true;

        // Validate each item
        for (RequestItem item : request.getItems()) {
            Product product = item.getProduct();
            boolean itemValid = true;
            boolean priceChanged = false;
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
            if (product.getStockQuantity() != null && item.getQuantity() > product.getStockQuantity()) {
                itemValid = false;
                allValid = false;
                message = "Insufficient stock";
                errors.add("Product " + product.getName() + " - only " + product.getStockQuantity() + " available");
            }

            // Check price changes
            if (product.getCurrentPrice() != null && item.getPriceAtTime() != null &&
                product.getCurrentPrice().compareTo(item.getPriceAtTime()) != 0) {
                priceChanged = true;
                message = "Price changed from " + item.getPriceAtTime() + " to " + product.getCurrentPrice();
                errors.add("Price changed for " + product.getName());
            }

            itemValidations.add(new ItemValidation(
                    product.getId(),
                    product.getName(),
                    itemValid,
                    priceChanged,
                    message
            ));
        }

        return new RequestValidation(allValid, errors, itemValidations);
    }

    @Override
    @Transactional
    public void markWhatsAppRedirect(Long requestId) {
        log.info("Marking WhatsApp redirect for request: {}", requestId);

        Request request = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found with id: " + requestId));

        if (request.getWhatsappRedirectAt() == null) {
            request.setWhatsappRedirectAt(Instant.now());
            requestRepository.save(request);
        }
    }

    /**
     * Build full WhatsApp message with all items.
     */
    private String buildWhatsAppMessage(Request request, String baseUrl) {
        StringBuilder sb = new StringBuilder();

        sb.append("Здравствуйте! Хочу оформить заказ № ").append(request.getRequestNumber()).append(".\n\n");
        if (request.getCity() != null) sb.append("Город: ").append(request.getCity().label).append("\n");

        int itemNumber = 1;
        for (RequestItem item : request.getItems()) {
            sb.append(itemNumber++).append(". ");
            sb.append(item.getProductName());

            if (item.getProductModel() != null) {
                sb.append(" ").append(item.getProductModel());
            }

            sb.append(", артикул ").append(item.getProductSku()).append("\n");
            sb.append("Количество: ").append(item.getQuantity()).append(" шт.");

            if (item.getPriceAtTime() != null) {
                sb.append(" × ").append(item.getPriceAtTime()).append(" сом");
                sb.append(" = ").append(item.getSubtotal()).append(" сом");
            } else {
                sb.append(" - Цена по запросу");
            }

            sb.append("\n");

            // Add product URL if available
            if (item.getProductUrl() != null) {
                sb.append(item.getProductUrl()).append("\n");
            }

            sb.append("\n");
        }

        sb.append("Товары: ").append(request.getSubtotal()).append(" сом\n");

        sb.append("Итого за товары: ").append(request.getTotal()).append(" сом\n\n");
        sb.append("Доставка: уточнить у менеджера.\n\n");
        sb.append("Пожалуйста, подтвердите наличие и условия заказа.");

        return sb.toString();
    }

    /**
     * Build short WhatsApp message with link to full details.
     */
    private String buildShortWhatsAppMessage(Request request, String detailsUrl) {
        StringBuilder sb = new StringBuilder();

        sb.append("Здравствуйте! Хочу оформить заказ № ").append(request.getRequestNumber()).append(".\n\n");
        if (request.getCity() != null) sb.append("Город: ").append(request.getCity().label).append("\n");
        sb.append("Количество позиций: ").append(request.getItems().size()).append("\n");
        sb.append("Итого: ").append(request.getTotal()).append(" сом\n\n");
        sb.append("Полный состав заказа:\n").append(detailsUrl).append("\n\n");
        sb.append("Пожалуйста, подтвердите наличие и условия заказа.");

        return sb.toString();
    }

    /**
     * Generate unique request number.
     */
    private String generateRequestNumber() {
        String timestamp = String.valueOf(System.currentTimeMillis());
        String randomPart = String.format("%04d", RANDOM.nextInt(10000));
        return "ORD-" + timestamp.substring(timestamp.length() - 8) + randomPart;
    }

    /**
     * Generate secure random token for public access.
     */
    private String generateSecureToken() {
        byte[] bytes = new byte[TOKEN_LENGTH];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /**
     * URL encode string for WhatsApp link.
     */
    private String urlEncode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.toString());
        } catch (UnsupportedEncodingException e) {
            log.error("Failed to URL encode message", e);
            return value;
        }
    }
}
