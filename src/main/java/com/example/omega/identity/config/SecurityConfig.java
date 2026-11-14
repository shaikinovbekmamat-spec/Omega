package com.example.omega.identity.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.session.SessionFixationProtectionStrategy;
import org.springframework.session.jdbc.config.annotation.web.http.EnableJdbcHttpSession;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Security configuration for the application.
 * Implements session-based authentication with CSRF protection, rate limiting, and proper access control.
 * Sessions are stored in PostgreSQL via Spring Session JDBC for distributed session management.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(securedEnabled = true, jsr250Enabled = true)
@EnableJdbcHttpSession(maxInactiveIntervalInSeconds = 2592000) // Guest carts survive return visits for 30 days.
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserDetailsService userDetailsService;

    @Value("${app.cors.allowed-origins:http://localhost:3000,http://127.0.0.1:3000}")
    private String allowedOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
            com.example.omega.cart.service.CartService carts,
            com.example.omega.identity.repository.UserRepository users,
            org.springframework.beans.factory.ObjectProvider<com.example.omega.identity.service.UserService> userServices) throws Exception {
        http
            // CORS configuration
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))

            // CSRF protection enabled (required by TZ)
            .csrf(csrf -> {})

            // Session management
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                .maximumSessions(5) // Max 5 concurrent sessions per user
                .maxSessionsPreventsLogin(false) // Allow new session, expire oldest
            )

            // Authorization rules
            .authorizeHttpRequests(auth -> auth
                // Public endpoints
                .requestMatchers(HttpMethod.GET, "/api/v1/store/**", "/api/v1/auth/csrf", "/api/v1/auth/me", "/api/v1/requests/public/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/products/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/categories/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/brands/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/search/**").permitAll()
                .requestMatchers("/api/v1/auth/register", "/api/v1/auth/verify-email", "/api/v1/auth/login", "/api/v1/auth/logout").permitAll()

                // Cart and wishlist (guest + authenticated)
                .requestMatchers("/api/v1/cart/**", "/api/v1/wishlist/**").permitAll()

                // Request creation (guest + authenticated)
                .requestMatchers(HttpMethod.POST, "/api/v1/requests/**").permitAll()

                // Profile and personal data (authenticated only)
                .requestMatchers("/api/v1/profile/**").authenticated()
                .requestMatchers("/api/v1/reviews/my/**").authenticated()

                // Admin endpoints
                .requestMatchers("/api/v1/admin/**").hasAnyRole("ADMIN", "MANAGER")

                // Actuator endpoints (internal monitoring only)
                .requestMatchers("/actuator/health").permitAll()
                .requestMatchers("/actuator/**").hasRole("ADMIN")

                // OpenAPI documentation
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()

                // All other requests require authentication
                .anyRequest().authenticated()
            )

            // Form login (for web interface if needed)
            .formLogin(form -> form
                .loginProcessingUrl("/api/v1/auth/login")
                .successHandler((request, response, authentication) -> {
                    request.getSession().setMaxInactiveInterval(86400);
                    String guest = (String) request.getSession().getAttribute("cartOwner");
                    if (guest != null) carts.migrateGuestCart(guest, users.findByEmail(authentication.getName()).orElseThrow().getId());
                    users.findByEmail(authentication.getName()).ifPresent(user -> userServices.getObject().handleSuccessfulLogin(user.getId()));
                    response.setStatus(204);
                })
                .failureHandler((request, response, exception) -> {
                    String email = request.getParameter("username");
                    if (email != null) users.findByEmail(email).ifPresent(user -> userServices.getObject().handleFailedLogin(user.getId()));
                    response.sendError(401, "Неверный email или пароль");
                })
                .permitAll()
            )
            .exceptionHandling(errors -> errors.defaultAuthenticationEntryPointFor(
                (request, response, exception) -> response.sendError(401),
                request -> request.getRequestURI().startsWith("/api/")))

            // Logout configuration
            .logout(logout -> logout
                .logoutUrl("/api/v1/auth/logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID", "SESSION")
                .logoutSuccessHandler((request, response, authentication) -> response.setStatus(204))
                .permitAll()
            )

            // Session fixation protection
            .sessionManagement(session -> session
                .sessionFixation(fixation -> fixation.changeSessionId())
            )

            // Security headers
            .headers(headers -> headers
                .frameOptions(frame -> frame.deny())
                .xssProtection(xss -> xss.disable()) // Modern browsers handle this
                .contentSecurityPolicy(csp -> csp
                    .policyDirectives("default-src 'self'; script-src 'self' 'unsafe-inline'; style-src 'self' 'unsafe-inline'")
                )
            );

        return http.build();
    }

    @Bean
    public org.springframework.session.web.http.CookieSerializer cookieSerializer() {
        var serializer = new org.springframework.session.web.http.DefaultCookieSerializer();
        serializer.setCookieMaxAge(2592000);
        serializer.setUseHttpOnlyCookie(true);
        serializer.setSameSite("Lax");
        return serializer;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        // BCrypt with strength 12 for production security
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                .map(String::trim).filter(origin -> !origin.isEmpty()).toList());
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        return source;
    }
}
