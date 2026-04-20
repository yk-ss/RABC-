package com.example.keti.auth.core.repository;

import com.example.keti.auth.core.entity.AuthClient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AuthClientRepository extends JpaRepository<AuthClient, Long> {
    Optional<AuthClient> findByClientIdAndStatus(String clientId, Integer status);
}
