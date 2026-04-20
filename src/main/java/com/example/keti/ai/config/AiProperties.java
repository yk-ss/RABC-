package com.example.keti.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {
    private String baseUrl = "https://api.openai.com";
    /**
     * 通用网关聊天接口路径（会拼接到 baseUrl 后）
     * 例：/v1/chat/completions 或 /openai/v1/chat/completions
     */
    private String chatPath = "/v1/chat/completions";
    private String apiKey;
    /**
     * 认证头，默认 Authorization
     */
    private String authHeader = "Authorization";
    /**
     * 认证前缀，默认 Bearer。若网关要求直接传 key，可设为空字符串
     */
    private String authPrefix = "Bearer";
    private String model = "gpt-4o-mini";
    private Integer timeoutMs = 30000;
}
