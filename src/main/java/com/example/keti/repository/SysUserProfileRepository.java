package com.example.keti.repository;

import com.example.keti.entity.SysUserProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SysUserProfileRepository extends JpaRepository<SysUserProfile, Long> {
    Optional<SysUserProfile> findByUserIdAndSystemId(Long userId, Long systemId);
}
