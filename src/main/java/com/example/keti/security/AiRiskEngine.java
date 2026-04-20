package com.example.keti.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AiRiskEngine {

    public int scoreLogin(Long userId, List<String> roles, HttpServletRequest request) {
        int score = 10;
        if (userId == null) {
            score += 50;
        }
        if (roles == null || roles.isEmpty()) {
            score += 20;
        }
        String userAgent = request == null ? null : request.getHeader("User-Agent");
        if (userAgent == null || userAgent.isBlank()) {
            score += 20;
        }
        return Math.min(score, 100);
    }

    public int scoreApi(HttpServletRequest request, List<String> permissions) {
        int score = 5;
        if (permissions == null || permissions.isEmpty()) {
            score += 30;
        }
        String method = request.getMethod();
        if ("DELETE".equalsIgnoreCase(method)) {
            score += 25;
        } else if ("PUT".equalsIgnoreCase(method) || "PATCH".equalsIgnoreCase(method)) {
            score += 15;
        }
        String uri = request.getRequestURI();
        if (uri != null && uri.contains("/system/")) {
            score += 20;
        }
        String userAgent = request.getHeader("User-Agent");
        if (userAgent == null || userAgent.isBlank()) {
            score += 20;
        }
        return Math.min(score, 100);
    }
}
