package com.example.omega.identity.service;

import com.example.omega.identity.domain.User;

import java.util.Optional;

/**
 * Service interface for User operations.
 */
public interface UserService {

    /**
     * Register new customer.
     */
    User registerCustomer(String email, String password, String fullName);

    /**
     * Find user by email.
     */
    Optional<User> findByEmail(String email);

    /**
     * Find user by ID.
     */
    Optional<User> findById(Long id);

    /**
     * Update user profile.
     */
    User updateProfile(Long userId, String fullName, String phoneNumber);

    /**
     * Change password.
     */
    void changePassword(Long userId, String oldPassword, String newPassword);

    /**
     * Verify email.
     */
    void verifyEmail(Long userId);

    /**
     * Enable/disable user account.
     */
    User setEnabled(Long userId, boolean enabled);

    /**
     * Lock user account.
     */
    void lockAccount(Long userId, int durationMinutes);

    /**
     * Unlock user account.
     */
    void unlockAccount(Long userId);

    /**
     * Handle failed login attempt.
     */
    void handleFailedLogin(Long userId);

    /**
     * Handle successful login.
     */
    void handleSuccessfulLogin(Long userId);

    /**
     * Add role to user.
     */
    User addRole(Long userId, User.Role role);

    /**
     * Remove role from user.
     */
    User removeRole(Long userId, User.Role role);

    /**
     * Check if email is available.
     */
    boolean isEmailAvailable(String email);
}
