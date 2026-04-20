package com.example.keti.security;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "app.sso")
public class SsoProperties {
    /**
     * 授权码有效期（秒）
     */
    private long codeTtlSeconds = 120;

    private List<Client> clients = new ArrayList<>();

    @Data
    public static class Client {
        private String clientId;
        private List<String> redirectUris = new ArrayList<>();
        /**
         * 统一登出时通知业务系统清理本地会话的回调地址
         */
        private String logoutNotifyUrl;
    }

    public boolean isAllowedRedirect(String clientId, String redirectUri) {
        return clients.stream()
                .filter(c -> c.getClientId() != null && c.getClientId().equals(clientId))
                .anyMatch(c -> c.getRedirectUris().stream().anyMatch(redirectUri::equals));
    }
}
