package com.example.keti.auth.core.repository;

import com.example.keti.auth.core.entity.AuthToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuthTokenRepository extends JpaRepository<AuthToken, Long> {
    Optional<AuthToken> findByAccessTokenAndRevoked(String accessToken, Integer revoked);
    Optional<AuthToken> findByRefreshTokenAndRevoked(String refreshToken, Integer revoked);
}
