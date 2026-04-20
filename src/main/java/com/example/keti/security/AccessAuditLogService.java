package com.example.keti.security;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AccessAuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AccessAuditLogService.class);

    public void log(Long userId, HttpServletRequest request, RiskDecision decision) {
        String uri = request == null ? "-" : request.getRequestURI();
        String method = request == null ? "-" : request.getMethod();
        String ip = request == null ? "-" : request.getRemoteAddr();
        log.info("[dynamic-access] userId={}, method={}, uri={}, ip={}, riskScore={}, action={}, reason={}",
                userId, method, uri, ip,
                decision.score(), decision.action(), decision.reason());
    }
}
