package com.example.keti.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class RbacQueryRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<String> findRoleCodesByUserId(Long userId) {
        String sql = """
                SELECT r.role_code
                FROM sys_role r
                JOIN sys_user_role ur ON ur.role_id = r.id
                WHERE ur.user_id = :userId AND r.status = 1
                """;
        List<?> results = entityManager.createNativeQuery(sql)
                .setParameter("userId", userId)
                .getResultList();

        return results.stream()
                .map(String.class::cast)
                .toList();
    }

    public List<String> findPermissionCodesByUserId(Long userId) {
        String sql = """
                SELECT DISTINCT p.perm_code
                FROM sys_permission p
                JOIN sys_role_permission rp ON rp.permission_id = p.id
                JOIN sys_user_role ur ON ur.role_id = rp.role_id
                JOIN sys_role r ON r.id = ur.role_id
                WHERE ur.user_id = :userId AND r.status = 1
                """;
        List<?> results = entityManager.createNativeQuery(sql)
                .setParameter("userId", userId)
                .getResultList();

        return results.stream()
                .map(String.class::cast)
                .toList();
    }

    public List<String> findMenuPathsByUserId(Long userId) {
        String sql = """
                SELECT m.path
                FROM sys_menu m
                JOIN sys_menu_permission mp ON mp.menu_id = m.id
                JOIN sys_permission p ON p.id = mp.permission_id
                JOIN sys_role_permission rp ON rp.permission_id = p.id
                JOIN sys_user_role ur ON ur.role_id = rp.role_id
                JOIN sys_role r ON r.id = ur.role_id
                WHERE ur.user_id = :userId
                  AND m.visible = 1
                  AND r.status = 1
                GROUP BY m.path
                ORDER BY MIN(m.sort_no) ASC
                """;
        List<?> results = entityManager.createNativeQuery(sql)
                .setParameter("userId", userId)
                .getResultList();

        return results.stream()
                .map(String.class::cast)
                .toList();
    }
}
