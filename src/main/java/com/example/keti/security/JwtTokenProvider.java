package com.example.keti.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtTokenProvider {

    private final JwtProperties jwtProperties;
    private SecretKey secretKey;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    @PostConstruct
    public void init() {
        this.secretKey = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String createToken(Long userId, String username) {
        return createToken(userId, username, null);
    }

    public String createToken(Long userId, String username, RiskDecision decision) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds((long) jwtProperties.getExpirationMinutes() * 60);

        var builder = Jwts.builder()
                .setSubject(String.valueOf(userId))
                .setId(UUID.randomUUID().toString())
                .claim("username", username)
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(exp));

        if (decision != null) {
            builder.claim("riskScore", decision.score())
                    .claim("riskAction", decision.action().name());
        }

        return builder
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public Long getUserId(String token) {
        return Long.valueOf(parseClaims(token).getSubject());
    }

    public String getTokenId(String token) {
        return parseClaims(token).getId();
    }

    public Duration getRemainingTtl(String token) {
        Date exp = parseClaims(token).getExpiration();
        long seconds = Math.max(1, (exp.getTime() - System.currentTimeMillis()) / 1000);
        return Duration.ofSeconds(seconds);
    }
}
