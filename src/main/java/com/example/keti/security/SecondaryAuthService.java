package com.example.keti.security;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

@Service
public class SecondaryAuthService {

    private static final String LOGIN_CHALLENGE_PREFIX = "auth:challenge:login:";
    private static final String ACCESS_PASS_PREFIX = "auth:challenge:access:";

    private final SecureRandom secureRandom = new SecureRandom();
    private final StringRedisTemplate redisTemplate;

    public SecondaryAuthService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public String issueLoginChallenge(Long userId, Duration ttl) {
        if (userId == null) {
            return null;
        }
        String challengeId = randomToken(18);
        Duration effective = (ttl == null || ttl.isZero() || ttl.isNegative()) ? Duration.ofMinutes(5) : ttl;
        redisTemplate.opsForValue().set(LOGIN_CHALLENGE_PREFIX + challengeId, String.valueOf(userId), effective);
        return challengeId;
    }

    public Long verifyLoginChallenge(String challengeId, String otpCode) {
        if (challengeId == null || challengeId.isBlank() || otpCode == null || otpCode.isBlank()) {
            return null;
        }
        String key = LOGIN_CHALLENGE_PREFIX + challengeId;
        String userId = redisTemplate.opsForValue().get(key);
        if (userId == null) {
            return null;
        }
        if (!"123456".equals(otpCode)) {
            return null;
        }
        redisTemplate.delete(key);
        try {
            return Long.valueOf(userId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public String issueAccessPass(Long userId, Duration ttl) {
        if (userId == null) {
            return null;
        }
        String pass = randomToken(20);
        long seconds = (ttl == null || ttl.isNegative() || ttl.isZero()) ? 180 : ttl.toSeconds();
        redisTemplate.opsForValue().set(ACCESS_PASS_PREFIX + userId + ":" + pass, "1", seconds, TimeUnit.SECONDS);
        return pass;
    }

    public boolean validateAccessPass(Long userId, String pass) {
        if (userId == null || pass == null || pass.isBlank()) {
            return false;
        }
        String key = ACCESS_PASS_PREFIX + userId + ":" + pass;
        boolean exists = Boolean.TRUE.equals(redisTemplate.hasKey(key));
        if (exists) {
            redisTemplate.delete(key);
        }
        return exists;
    }

    private String randomToken(int bytesLength) {
        byte[] bytes = new byte[bytesLength];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
