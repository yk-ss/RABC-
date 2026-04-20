package com.example.keti.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Service
public class LogoutNotifyService {

    private static final Logger log = LoggerFactory.getLogger(LogoutNotifyService.class);

    private final SsoProperties ssoProperties;
    private final RestTemplate restTemplate = new RestTemplate();

    public LogoutNotifyService(SsoProperties ssoProperties) {
        this.ssoProperties = ssoProperties;
    }

    public void notifyAllClients(Long userId) {
        if (userId == null) {
            return;
        }
        for (SsoProperties.Client client : ssoProperties.getClients()) {
            String url = client.getLogoutNotifyUrl();
            if (url == null || url.isBlank()) {
                continue;
            }
            try {
                ResponseEntity<String> response = restTemplate.postForEntity(url, Map.of("userId", userId), String.class);
                log.info("[sso-logout-notify] clientId={}, userId={}, status={}",
                        client.getClientId(), userId, response.getStatusCode().value());
            } catch (Exception e) {
                log.warn("[sso-logout-notify] clientId={}, userId={}, error={}",
                        client.getClientId(), userId, e.getMessage());
            }
        }
    }
}
