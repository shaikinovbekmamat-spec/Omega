package com.example.omega.requests.domain;

import com.example.omega.catalog.domain.City;
import com.example.omega.common.domain.BaseEntity;
import com.example.omega.identity.domain.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Request entity representing a draft order/request.
 * Created before WhatsApp redirect and tracked through lifecycle.
 * Supports idempotency to prevent duplicate requests.
 */
@Entity
@Table(name = "requests", indexes = {
    @Index(name = "idx_request_user", columnList = "user_id"),
    @Index(name = "idx_request_status", columnList = "status"),
    @Index(name = "idx_request_token", columnList = "token"),
    @Index(name = "idx_request_idempotency", columnList = "idempotency_key")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Request extends BaseEntity {
    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private City city;

    @NotBlank
    @Size(max = 50)
    @Column(nullable = false, unique = true, length = 50)
    private String requestNumber;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "session_id", length = 255)
    private String sessionId;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    @Builder.Default
    private RequestStatus status = RequestStatus.DRAFT;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RequestItem> items = new ArrayList<>();

    @NotNull
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotal;

    @Column(precision = 19, scale = 2)
    @Builder.Default
    private BigDecimal discount = BigDecimal.ZERO;

    @NotNull
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal total;

    @Size(max = 50)
    @Column(name = "promo_code", length = 50)
    private String promoCode;

    @Column(name = "promo_discount", precision = 19, scale = 2)
    private BigDecimal promoDiscount;

    // Token for accessing request details via public link (for long messages)
    @NotBlank
    @Size(max = 255)
    @Column(nullable = false, unique = true)
    private String token;

    @Column(name = "token_expires_at")
    private Instant tokenExpiresAt;

    // Idempotency key to prevent duplicate request creation
    @Size(max = 255)
    @Column(name = "idempotency_key", unique = true)
    private String idempotencyKey;

    @Column(name = "whatsapp_redirect_at")
    private Instant whatsappRedirectAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "manager_comment", columnDefinition = "TEXT")
    private String managerComment;

    @Column(name = "customer_name")
    private String customerName;

    @Column(name = "customer_phone")
    private String customerPhone;

    @Column(name = "customer_address", columnDefinition = "TEXT")
    private String customerAddress;

    /**
     * Add item to request.
     */
    public void addItem(RequestItem item) {
        items.add(item);
        item.setRequest(this);
    }

    /**
     * Remove item from request.
     */
    public void removeItem(RequestItem item) {
        items.remove(item);
        item.setRequest(null);
    }

    /**
     * Check if token is expired.
     */
    @Transient
    public boolean isTokenExpired() {
        return tokenExpiresAt != null && Instant.now().isAfter(tokenExpiresAt);
    }

    /**
     * Check if request is editable (draft status).
     */
    @Transient
    public boolean isEditable() {
        return status == RequestStatus.DRAFT;
    }

    public enum RequestStatus {
        DRAFT("Черновик"),
        CONFIRMED("Подтверждён менеджером"),
        IN_PROCESSING("В обработке"),
        SHIPPED("Передан в доставку"),
        COMPLETED("Завершён"),
        CANCELLED("Отменён");

        private final String displayName;

        RequestStatus(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
