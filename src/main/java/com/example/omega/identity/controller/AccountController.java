package com.example.omega.identity.controller;

import com.example.omega.identity.domain.User;
import com.example.omega.identity.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AccountController {
    private final UserService users;
    private final com.example.omega.identity.service.EmailRegistrationService registration;
    public record Registration(@Email @NotBlank String email, @Size(min=10,max=128) @NotBlank String password,
                               @NotBlank @Size(max=255) String fullName) {}
    public record Profile(Long id, String email, String fullName, String phoneNumber, Set<User.Role> roles) {
        static Profile from(User user) { return new Profile(user.getId(), user.getEmail(), user.getFullName(), user.getPhoneNumber(), user.getRoles()); }
    }
    @GetMapping("/csrf") public Map<String, String> csrf(CsrfToken token) { return Map.of("token", token.getToken(), "headerName", token.getHeaderName()); }
    @GetMapping("/me") public Map<String, Object> me(HttpServletRequest request) {
        if (request.getUserPrincipal() == null) return Map.of("authenticated", false);
        return Map.of("authenticated", true, "profile", Profile.from(users.findByEmail(request.getUserPrincipal().getName()).orElseThrow()));
    }
    public record Verification(@Valid @NotNull Registration registration,
                               @NotBlank @Pattern(regexp="[0-9]{6}") String code) {}
    @PostMapping("/register") public Map<String, Object> register(@Valid @RequestBody Registration body) {
        registration.sendCode(body.email());
        return Map.of("verificationRequired", true, "expiresIn", 600, "resendAfter", 60);
    }
    @PostMapping("/verify-email") public Profile verify(@Valid @RequestBody Verification body) {
        var details = body.registration();
        return Profile.from(registration.verify(details.email(), body.code(), details.password(), details.fullName()));
    }
}
