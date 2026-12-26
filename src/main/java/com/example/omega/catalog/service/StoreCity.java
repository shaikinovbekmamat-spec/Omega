package com.example.omega.catalog.service;

import com.example.omega.catalog.domain.City;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** The request proxy keeps independent browser tabs and concurrent requests isolated. */
@Component
@RequiredArgsConstructor
public class StoreCity {
    private final HttpServletRequest request;

    public City current() {
        return City.parse(request.getParameter("city"));
    }
}
