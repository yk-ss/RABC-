package com.example.keti.repository;

import com.example.keti.entity.SysMenu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SysMenuRepository extends JpaRepository<SysMenu, Long> {
    Optional<SysMenu> findByPath(String path);
}
