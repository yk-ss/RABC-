package com.example.keti.auth.core.repository;

import com.example.keti.auth.core.entity.AuthAuthorizationCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuthAuthorizationCodeRepository extends JpaRepository<AuthAuthorizationCode, Long> {
    Optional<AuthAuthorizationCode> findByCode(String code);
}
