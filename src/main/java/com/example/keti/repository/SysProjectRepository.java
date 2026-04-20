package com.example.keti.repository;

import com.example.keti.entity.SysProject;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SysProjectRepository extends JpaRepository<SysProject, Long> {
    Optional<SysProject> findByProjectCode(String projectCode);
}
