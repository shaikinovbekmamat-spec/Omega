package com.example.omega.identity.domain;

import com.example.omega.common.domain.BaseEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * User entity representing system users (customers, managers, admins).
 * Passwords are securely hashed using Spring Security PasswordEncoder.
 */
@Entity
@Table(name = "users", indexes = {
    @Index(name = "idx_user_email", columnList = "email"),
    @Index(name = "idx_user_enabled", columnList = "enabled")
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_user_email", columnNames = "email")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {

    @NotBlank
    @Email
    @Size(max = 255)
    @Column(nullable = false, unique = true)
    private String email;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false)
    private String password;

    @Size(max = 255)
    @Column(name = "full_name")
    private String fullName;

    @Size(max = 50)
    @Column(name = "phone_number")
    private String phoneNumber;

    @Column(nullable = false)
    @Builder.Default
    private Boolean enabled = true;

    @Column(name = "email_verified", nullable = false)
    @Builder.Default
    private Boolean emailVerified = false;

    @Column(name = "account_locked", nullable = false)
    @Builder.Default
    private Boolean accountLocked = false;

    @Column(name = "failed_login_attempts")
    @Builder.Default
    private Integer failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "password_changed_at")
    private Instant passwordChangedAt;

    // MFA fields for employees
    @Column(name = "mfa_enabled", nullable = false)
    @Builder.Default
    private Boolean mfaEnabled = false;

    @Column(name = "mfa_secret")
    private String mfaSecret;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "role")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Set<Role> roles = new HashSet<>();

    /**
     * Add role to user.
     */
    public void addRole(Role role) {
        this.roles.add(role);
    }

    /**
     * Remove role from user.
     */
    public void removeRole(Role role) {
        this.roles.remove(role);
    }

    /**
     * Check if user has specific role.
     */
    public boolean hasRole(Role role) {
        return this.roles.contains(role);
    }

    /**
     * Check if user is customer (default role).
     */
    public boolean isCustomer() {
        return this.roles.contains(Role.CUSTOMER);
    }

    /**
     * Check if user is manager.
     */
    public boolean isManager() {
        return this.roles.contains(Role.MANAGER);
    }

    /**
     * Check if user is admin.
     */
    public boolean isAdmin() {
        return this.roles.contains(Role.ADMIN);
    }

    /**
     * Check if account is not locked.
     */
    public boolean isAccountNonLocked() {
        if (!accountLocked) {
            return true;
        }
        if (lockedUntil != null && Instant.now().isAfter(lockedUntil)) {
            // Auto-unlock if lock period expired
            accountLocked = false;
            lockedUntil = null;
            failedLoginAttempts = 0;
            return true;
        }
        return false;
    }

    public enum Role {
        CUSTOMER("Покупатель"),
        MANAGER("Менеджер"),
        ADMIN("Администратор");

        private final String displayName;

        Role(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
