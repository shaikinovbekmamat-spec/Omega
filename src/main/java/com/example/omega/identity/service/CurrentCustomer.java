package com.example.omega.identity.service;

import com.example.omega.identity.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CurrentCustomer {
    private final UserRepository users;
    public Long userId(HttpServletRequest request) {
        return request.getUserPrincipal() == null ? null : users.findByEmail(request.getUserPrincipal().getName()).orElseThrow().getId();
    }
    public String guestId(HttpServletRequest request) {
        var session = request.getSession();
        if (session.getAttribute("cartOwner") == null) session.setAttribute("cartOwner", UUID.randomUUID().toString());
        return (String) session.getAttribute("cartOwner");
    }
}
