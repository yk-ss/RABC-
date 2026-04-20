package com.example.keti.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class TokenSessionService {

    private static final String TOKEN_BLACKLIST_PREFIX = "auth:token:blacklist:";
    private static final String USER_SESSION_PREFIX = "auth:user:session:";

    private final StringRedisTemplate redisTemplate;

    public TokenSessionService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void saveUserSession(Long userId, String tokenId, Duration ttl) {
        if (userId == null || tokenId == null || tokenId.isBlank() || ttl == null || ttl.isNegative() || ttl.isZero()) {
            return;
        }
        redisTemplate.opsForValue().set(USER_SESSION_PREFIX + userId + ":" + tokenId, "1", ttl);
    }

    public void revokeToken(String tokenId, Duration ttl) {
        if (tokenId == null || tokenId.isBlank() || ttl == null || ttl.isNegative() || ttl.isZero()) {
            return;
        }
        redisTemplate.opsForValue().set(TOKEN_BLACKLIST_PREFIX + tokenId, "1", ttl);
    }

    public boolean isTokenRevoked(String tokenId) {
        if (tokenId == null || tokenId.isBlank()) {
            return true;
        }
        return Boolean.TRUE.equals(redisTemplate.hasKey(TOKEN_BLACKLIST_PREFIX + tokenId));
    }

    public void revokeAllByUser(Long userId, Duration ttl) {
        if (userId == null) {
            return;
        }
        String prefix = USER_SESSION_PREFIX + userId + ":";
        var keys = redisTemplate.keys(prefix + "*");
        if (keys == null || keys.isEmpty()) {
            return;
        }
        for (String key : keys) {
            String tokenId = key.substring(prefix.length());
            revokeToken(tokenId, ttl);
            redisTemplate.delete(key);
        }
    }
}
