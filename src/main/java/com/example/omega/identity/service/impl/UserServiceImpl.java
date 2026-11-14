package com.example.omega.identity.service.impl;

import com.example.omega.common.exception.BusinessException;
import com.example.omega.common.exception.ResourceNotFoundException;
import com.example.omega.identity.domain.User;
import com.example.omega.identity.repository.UserRepository;
import com.example.omega.identity.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Implementation of UserService with security features.
 * Thread-safe with proper transaction management.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_DURATION_MINUTES = 30;

    @Override
    @Transactional
    public User registerCustomer(String email, String password, String fullName) {
        log.info("Registering new customer with email: {}", email);

        // Check if email already exists
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException("EMAIL_EXISTS", "Email already registered: " + email);
        }

        // Create new user
        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(password))
                .fullName(fullName)
                .enabled(true)
                .emailVerified(false)
                .accountLocked(false)
                .failedLoginAttempts(0)
                .mfaEnabled(false)
                .passwordChangedAt(Instant.now())
                .build();

        // Add default customer role
        user.addRole(User.Role.CUSTOMER);

        User saved = userRepository.save(user);
        log.info("Customer registered successfully with id: {}", saved.getId());

        return saved;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        log.debug("Finding user by email: {}", email);
        return userRepository.findByEmail(email);
    }

    @Override
    public Optional<User> findById(Long id) {
        log.debug("Finding user by id: {}", id);
        return userRepository.findById(id);
    }

    @Override
    @Transactional
    public User updateProfile(Long userId, String fullName, String phoneNumber) {
        log.info("Updating profile for user: {}", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        user.setFullName(fullName);
        user.setPhoneNumber(phoneNumber);

        User updated = userRepository.save(user);
        log.info("Profile updated successfully for user: {}", userId);

        return updated;
    }

    @Override
    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        log.info("Changing password for user: {}", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        // Verify old password
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException("INVALID_PASSWORD", "Current password is incorrect");
        }

        // Update password
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordChangedAt(Instant.now());

        userRepository.save(user);
        log.info("Password changed successfully for user: {}", userId);
    }

    @Override
    @Transactional
    public void verifyEmail(Long userId) {
        log.info("Verifying email for user: {}", userId);

        userRepository.verifyEmail(userId);

        log.info("Email verified successfully for user: {}", userId);
    }

    @Override
    @Transactional
    public User setEnabled(Long userId, boolean enabled) {
        log.info("Setting enabled={} for user: {}", enabled, userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        user.setEnabled(enabled);

        User updated = userRepository.save(user);
        log.info("User enabled status updated: {}", userId);

        return updated;
    }

    @Override
    @Transactional
    public void lockAccount(Long userId, int durationMinutes) {
        log.warn("Locking account for user: {} for {} minutes", userId, durationMinutes);

        Instant lockUntil = Instant.now().plus(durationMinutes, ChronoUnit.MINUTES);
        userRepository.lockAccount(userId, lockUntil);

        log.warn("Account locked until {} for user: {}", lockUntil, userId);
    }

    @Override
    @Transactional
    public void unlockAccount(Long userId) {
        log.info("Unlocking account for user: {}", userId);

        userRepository.unlockAccount(userId);

        log.info("Account unlocked successfully for user: {}", userId);
    }

    @Override
    @Transactional
    public void handleFailedLogin(Long userId) {
        log.warn("Failed login attempt for user: {}", userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        userRepository.incrementFailedLoginAttempts(userId);

        int attempts = user.getFailedLoginAttempts() + 1;

        if (attempts >= MAX_FAILED_ATTEMPTS) {
            lockAccount(userId, LOCK_DURATION_MINUTES);
            log.warn("Account locked due to {} failed login attempts for user: {}", attempts, userId);
        }
    }

    @Override
    @Transactional
    public void handleSuccessfulLogin(Long userId) {
        log.debug("Successful login for user: {}", userId);

        userRepository.resetFailedLoginAttempts(userId);
        userRepository.updateLastLogin(userId, Instant.now());
    }

    @Override
    @Transactional
    public User addRole(Long userId, User.Role role) {
        log.info("Adding role {} to user: {}", role, userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        user.addRole(role);

        User updated = userRepository.save(user);
        log.info("Role added successfully to user: {}", userId);

        return updated;
    }

    @Override
    @Transactional
    public User removeRole(Long userId, User.Role role) {
        log.info("Removing role {} from user: {}", role, userId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        // Prevent removing last role
        if (user.getRoles().size() <= 1) {
            throw new BusinessException("CANNOT_REMOVE_LAST_ROLE", "User must have at least one role");
        }

        user.removeRole(role);

        User updated = userRepository.save(user);
        log.info("Role removed successfully from user: {}", userId);

        return updated;
    }

    @Override
    public boolean isEmailAvailable(String email) {
        return !userRepository.existsByEmail(email);
    }
}
