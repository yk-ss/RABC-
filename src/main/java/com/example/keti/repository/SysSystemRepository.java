package com.example.keti.repository;

import com.example.keti.entity.SysSystem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SysSystemRepository extends JpaRepository<SysSystem, Long> {
    Optional<SysSystem> findBySystemCode(String systemCode);
}
