package com.example.keti.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class SsoCodeService {

    private static final String KEY_PREFIX = "sso:code:";

    private final SecureRandom secureRandom = new SecureRandom();
    private final StringRedisTemplate redisTemplate;

    /**
     * Redis 不可用时的兜底缓存，避免 SSO 登录直接 500。
     */
    private final Map<String, LocalCodeEntry> localCodeStore = new ConcurrentHashMap<>();

    public SsoCodeService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public String issueCode(Long userId, String clientId, String redirectUri, long ttlSeconds) {
        String code = generateCode();
        long effectiveTtl = Math.max(30, ttlSeconds);
        String value = userId + "|" + clientId + "|" + redirectUri;

        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + code, value, effectiveTtl, TimeUnit.SECONDS);
        } catch (Exception ignore) {
            long expiresAtMillis = Instant.now().toEpochMilli() + effectiveTtl * 1000;
            localCodeStore.put(code, new LocalCodeEntry(value, expiresAtMillis));
        }

        return code;
    }

    public SsoCodePayload consumeCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }

        String value = null;
        String key = KEY_PREFIX + code;

        try {
            value = redisTemplate.opsForValue().get(key);
            if (value != null && !value.isBlank()) {
                redisTemplate.delete(key);
            }
        } catch (Exception ignore) {
            // Redis 异常时走本地兜底
        }

        if (value == null || value.isBlank()) {
            LocalCodeEntry entry = localCodeStore.remove(code);
            if (entry != null && entry.expiresAtMillis() > Instant.now().toEpochMilli()) {
                value = entry.value();
            }
        }

        if (value == null || value.isBlank()) {
            return null;
        }

        String[] parts = value.split("\\|", 3);
        if (parts.length != 3) {
            return null;
        }

        Long userId;
        try {
            userId = Long.valueOf(parts[0]);
        } catch (NumberFormatException e) {
            return null;
        }

        return new SsoCodePayload(userId, parts[1], parts[2]);
    }

    private String generateCode() {
        byte[] bytes = new byte[24];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record SsoCodePayload(Long userId, String clientId, String redirectUri) {
    }

    private record LocalCodeEntry(String value, long expiresAtMillis) {
    }
}
