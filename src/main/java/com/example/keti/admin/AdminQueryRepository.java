package com.example.keti.admin;

import com.example.keti.admin.dto.AdminPageResult;
import com.example.keti.admin.dto.MenuAdminItem;
import com.example.keti.admin.dto.SystemAdminItem;
import com.example.keti.admin.dto.ProjectAdminItem;
import com.example.keti.admin.dto.UserAdminItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class AdminQueryRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public List<UserAdminItem> findUserItems() {
        String sql = """
                SELECT u.id, u.username, u.nickname, u.status,
                       r.id AS role_id, r.role_code, r.role_name
                FROM sys_user u
                LEFT JOIN sys_user_role ur ON ur.user_id = u.id
                LEFT JOIN sys_role r ON r.id = ur.role_id
                ORDER BY u.id ASC
                """;

        List<?> rows = entityManager.createNativeQuery(sql).getResultList();
        return mapUserItems(rows);
    }

    public AdminPageResult<UserAdminItem> findUserItemsPage(String username,
                                                            String nickname,
                                                            Integer status,
                                                            int page,
                                                            int size,
                                                            String sortBy,
                                                            String sortDir) {
        String safeSortBy = safeUserSortColumn(sortBy);
        String safeSortDir = "desc".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(size, 1);
        int offset = (safePage - 1) * safeSize;

        StringBuilder whereSql = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();

        if (username != null && !username.isBlank()) {
            whereSql.append(" AND LOWER(u.username) LIKE :username ");
            params.put("username", "%" + username.trim().toLowerCase() + "%");
        }
        if (nickname != null && !nickname.isBlank()) {
            whereSql.append(" AND LOWER(u.nickname) LIKE :nickname ");
            params.put("nickname", "%" + nickname.trim().toLowerCase() + "%");
        }
        if (status != null) {
            whereSql.append(" AND u.status = :status ");
            params.put("status", status);
        }

        String countSql = "SELECT COUNT(1) FROM sys_user u " + whereSql;
        Query countQuery = entityManager.createNativeQuery(countSql);
        setParams(countQuery, params);
        long total = ((Number) countQuery.getSingleResult()).longValue();

        String dataSql = """
                SELECT u.id, u.username, u.nickname, u.status,
                       r.id AS role_id, r.role_code, r.role_name
                FROM sys_user u
                LEFT JOIN sys_user_role ur ON ur.user_id = u.id
                LEFT JOIN sys_role r ON r.id = ur.role_id
                """ + whereSql + " ORDER BY " + safeSortBy + " " + safeSortDir;

        Query dataQuery = entityManager.createNativeQuery(dataSql)
                .setFirstResult(offset)
                .setMaxResults(safeSize);
        setParams(dataQuery, params);
        List<?> rows = dataQuery.getResultList();

        return new AdminPageResult<>(mapUserItems(rows), total, safePage, safeSize);
    }

    public AdminPageResult<Object[]> findRoleItemsPage(String roleCode,
                                                       String roleName,
                                                       Integer status,
                                                       int page,
                                                       int size,
                                                       String sortBy,
                                                       String sortDir) {
        String safeSortBy = safeRoleSortColumn(sortBy);
        String safeSortDir = "desc".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(size, 1);
        int offset = (safePage - 1) * safeSize;

        StringBuilder whereSql = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();

        if (roleCode != null && !roleCode.isBlank()) {
            whereSql.append(" AND LOWER(r.role_code) LIKE :roleCode ");
            params.put("roleCode", "%" + roleCode.trim().toLowerCase() + "%");
        }
        if (roleName != null && !roleName.isBlank()) {
            whereSql.append(" AND LOWER(r.role_name) LIKE :roleName ");
            params.put("roleName", "%" + roleName.trim().toLowerCase() + "%");
        }
        if (status != null) {
            whereSql.append(" AND r.status = :status ");
            params.put("status", status);
        }

        String countSql = "SELECT COUNT(1) FROM sys_role r " + whereSql;
        Query countQuery = entityManager.createNativeQuery(countSql);
        setParams(countQuery, params);
        long total = ((Number) countQuery.getSingleResult()).longValue();

        String dataSql = """
                SELECT r.id, r.role_code, r.role_name, r.status
                FROM sys_role r
                """ + whereSql + " ORDER BY " + safeSortBy + " " + safeSortDir;

        Query dataQuery = entityManager.createNativeQuery(dataSql)
                .setFirstResult(offset)
                .setMaxResults(safeSize);
        setParams(dataQuery, params);
        List<?> rows = dataQuery.getResultList();

        @SuppressWarnings("unchecked")
        List<Object[]> items = (List<Object[]>) (List<?>) rows;
        return new AdminPageResult<>(items, total, safePage, safeSize);
    }

    public AdminPageResult<SystemAdminItem> findSystemItemsPage(String systemCode,
                                                                String systemName,
                                                                Integer status,
                                                                int page,
                                                                int size,
                                                                String sortBy,
                                                                String sortDir) {
        String safeSortBy = safeSystemSortColumn(sortBy);
        String safeSortDir = "desc".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(size, 1);
        int offset = (safePage - 1) * safeSize;

        StringBuilder whereSql = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();

        if (systemCode != null && !systemCode.isBlank()) {
            whereSql.append(" AND LOWER(s.system_code) LIKE :systemCode ");
            params.put("systemCode", "%" + systemCode.trim().toLowerCase() + "%");
        }
        if (systemName != null && !systemName.isBlank()) {
            whereSql.append(" AND LOWER(s.system_name) LIKE :systemName ");
            params.put("systemName", "%" + systemName.trim().toLowerCase() + "%");
        }
        if (status != null) {
            whereSql.append(" AND s.status = :status ");
            params.put("status", status);
        }

        String countSql = "SELECT COUNT(1) FROM sys_system s " + whereSql;
        Query countQuery = entityManager.createNativeQuery(countSql);
        setParams(countQuery, params);
        long total = ((Number) countQuery.getSingleResult()).longValue();

        String dataSql = """
                SELECT s.id, s.system_code, s.system_name, s.status
                FROM sys_system s
                """ + whereSql + " ORDER BY " + safeSortBy + " " + safeSortDir;

        Query dataQuery = entityManager.createNativeQuery(dataSql)
                .setFirstResult(offset)
                .setMaxResults(safeSize);
        setParams(dataQuery, params);
        List<?> rows = dataQuery.getResultList();

        List<SystemAdminItem> items = new ArrayList<>();
        for (Object row : rows) {
            Object[] c = (Object[]) row;
            items.add(new SystemAdminItem(toLong(c[0]), toStringValue(c[1]), toStringValue(c[2]), toInteger(c[3])));
        }
        return new AdminPageResult<>(items, total, safePage, safeSize);
    }

    public AdminPageResult<MenuAdminItem> findMenuItemsPage(Long systemId,
                                                            String menuName,
                                                            Integer visible,
                                                            int page,
                                                            int size,
                                                            String sortBy,
                                                            String sortDir) {
        String safeSortBy = safeMenuSortColumn(sortBy);
        String safeSortDir = "desc".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(size, 1);
        int offset = (safePage - 1) * safeSize;

        StringBuilder whereSql = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();

        if (systemId != null) {
            whereSql.append(" AND m.system_id = :systemId ");
            params.put("systemId", systemId);
        }
        if (menuName != null && !menuName.isBlank()) {
            whereSql.append(" AND LOWER(m.name) LIKE :menuName ");
            params.put("menuName", "%" + menuName.trim().toLowerCase() + "%");
        }
        if (visible != null) {
            whereSql.append(" AND m.visible = :visible ");
            params.put("visible", visible);
        }

        String countSql = "SELECT COUNT(1) FROM sys_menu m " + whereSql;
        Query countQuery = entityManager.createNativeQuery(countSql);
        setParams(countQuery, params);
        long total = ((Number) countQuery.getSingleResult()).longValue();

        String dataSql = """
                SELECT m.id, m.system_id, s.system_code, s.system_name,
                       m.parent_id, m.path, m.name, m.component, m.sort_no, m.visible
                FROM sys_menu m
                JOIN sys_system s ON s.id = m.system_id
                """ + whereSql + " ORDER BY " + safeSortBy + " " + safeSortDir;

        Query dataQuery = entityManager.createNativeQuery(dataSql)
                .setFirstResult(offset)
                .setMaxResults(safeSize);
        setParams(dataQuery, params);
        List<?> rows = dataQuery.getResultList();

        List<MenuAdminItem> items = new ArrayList<>();
        for (Object row : rows) {
            Object[] c = (Object[]) row;
            items.add(new MenuAdminItem(
                    toLong(c[0]), toLong(c[1]), toStringValue(c[2]), toStringValue(c[3]),
                    toLong(c[4]), toStringValue(c[5]), toStringValue(c[6]), toStringValue(c[7]),
                    toInteger(c[8]), toInteger(c[9])
            ));
        }
        return new AdminPageResult<>(items, total, safePage, safeSize);
    }

    public AdminPageResult<ProjectAdminItem> findProjectItemsPage(Long systemId,
                                                                   String projectCode,
                                                                   String projectName,
                                                                   Integer status,
                                                                   int page,
                                                                   int size,
                                                                   String sortBy,
                                                                   String sortDir) {
        String safeSortBy = safeProjectSortColumn(sortBy);
        String safeSortDir = "desc".equalsIgnoreCase(sortDir) ? "DESC" : "ASC";
        int safePage = Math.max(page, 1);
        int safeSize = Math.max(size, 1);
        int offset = (safePage - 1) * safeSize;

        StringBuilder whereSql = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new HashMap<>();

        if (systemId != null) {
            whereSql.append(" AND p.system_id = :systemId ");
            params.put("systemId", systemId);
        }
        if (projectCode != null && !projectCode.isBlank()) {
            whereSql.append(" AND LOWER(p.project_code) LIKE :projectCode ");
            params.put("projectCode", "%" + projectCode.trim().toLowerCase() + "%");
        }
        if (projectName != null && !projectName.isBlank()) {
            whereSql.append(" AND LOWER(p.project_name) LIKE :projectName ");
            params.put("projectName", "%" + projectName.trim().toLowerCase() + "%");
        }
        if (status != null) {
            whereSql.append(" AND p.status = :status ");
            params.put("status", status);
        }

        String countSql = "SELECT COUNT(1) FROM sys_project p " + whereSql;
        Query countQuery = entityManager.createNativeQuery(countSql);
        setParams(countQuery, params);
        long total = ((Number) countQuery.getSingleResult()).longValue();

        String dataSql = """
                SELECT p.id, p.system_id, s.system_code, s.system_name,
                       p.project_code, p.project_name, p.owner_user_id, p.status
                FROM sys_project p
                JOIN sys_system s ON s.id = p.system_id
                """ + whereSql + " ORDER BY " + safeSortBy + " " + safeSortDir;

        Query dataQuery = entityManager.createNativeQuery(dataSql)
                .setFirstResult(offset)
                .setMaxResults(safeSize);
        setParams(dataQuery, params);
        List<?> rows = dataQuery.getResultList();

        List<ProjectAdminItem> items = new ArrayList<>();
        for (Object row : rows) {
            Object[] c = (Object[]) row;
            items.add(new ProjectAdminItem(
                    toLong(c[0]), toLong(c[1]), toStringValue(c[2]), toStringValue(c[3]),
                    toStringValue(c[4]), toStringValue(c[5]), toLong(c[6]), toInteger(c[7])
            ));
        }
        return new AdminPageResult<>(items, total, safePage, safeSize);
    }

    public Long findPrimaryRoleIdByUserId(Long userId) {
        if (userId == null) {
            return null;
        }
        String sql = "SELECT role_id FROM sys_user_role WHERE user_id = :userId LIMIT 1";
        List<?> rows = entityManager.createNativeQuery(sql)
                .setParameter("userId", userId)
                .getResultList();
        if (rows.isEmpty()) {
            return null;
        }
        return toLong(rows.get(0));
    }

    public void upsertUserRole(Long userId, Long roleId) {
        if (userId == null) {
            return;
        }
        entityManager.createNativeQuery("DELETE FROM sys_user_role WHERE user_id = :userId")
                .setParameter("userId", userId)
                .executeUpdate();

        if (roleId != null) {
            entityManager.createNativeQuery("INSERT INTO sys_user_role(user_id, role_id) VALUES (:userId, :roleId)")
                    .setParameter("userId", userId)
                    .setParameter("roleId", roleId)
                    .executeUpdate();
        }
    }

    public void replaceUserRoles(Long userId, List<Long> roleIds) {
        if (userId == null) {
            return;
        }
        entityManager.createNativeQuery("DELETE FROM sys_user_role WHERE user_id = :userId")
                .setParameter("userId", userId)
                .executeUpdate();

        if (roleIds != null && !roleIds.isEmpty()) {
            for (Long roleId : roleIds) {
                entityManager.createNativeQuery("INSERT INTO sys_user_role(user_id, role_id) VALUES (:userId, :roleId)")
                        .setParameter("userId", userId)
                        .setParameter("roleId", roleId)
                        .executeUpdate();
            }
        }
    }

    public void deleteUserRoles(Long userId) {
        if (userId == null) {
            return;
        }
        entityManager.createNativeQuery("DELETE FROM sys_user_system_role WHERE user_id = :userId")
                .setParameter("userId", userId)
                .executeUpdate();
        entityManager.createNativeQuery("DELETE FROM sys_user_role WHERE user_id = :userId")
                .setParameter("userId", userId)
                .executeUpdate();
        entityManager.createNativeQuery("DELETE FROM sys_user_profile WHERE user_id = :userId")
                .setParameter("userId", userId)
                .executeUpdate();
    }

    public void deleteRolePermissions(Long roleId) {
        entityManager.createNativeQuery("DELETE FROM sys_role_permission WHERE role_id = :roleId")
                .setParameter("roleId", roleId)
                .executeUpdate();
    }

    public void insertRolePermission(Long roleId, Long permissionId) {
        entityManager.createNativeQuery("INSERT INTO sys_role_permission(role_id, permission_id) VALUES (:roleId, :permissionId)")
                .setParameter("roleId", roleId)
                .setParameter("permissionId", permissionId)
                .executeUpdate();
    }

    public List<Long> findMenuIdsByRoleIdAndSystemId(Long roleId, Long systemId) {
        String sql = """
                SELECT DISTINCT m.id
                FROM sys_role_permission rp
                JOIN sys_menu_permission mp ON mp.permission_id = rp.permission_id
                JOIN sys_menu m ON m.id = mp.menu_id
                WHERE rp.role_id = :roleId AND m.system_id = :systemId
                ORDER BY m.id ASC
                """;
        List<?> rows = entityManager.createNativeQuery(sql)
                .setParameter("roleId", roleId)
                .setParameter("systemId", systemId)
                .getResultList();
        List<Long> ids = new ArrayList<>();
        for (Object row : rows) {
            ids.add(toLong(row));
        }
        return ids;
    }

    public long countUserSystemRolesByRoleId(Long roleId) {
        String sql = "SELECT COUNT(1) FROM sys_user_system_role WHERE role_id = :roleId";
        Object value = entityManager.createNativeQuery(sql)
                .setParameter("roleId", roleId)
                .getSingleResult();
        return ((Number) value).longValue();
    }

    public long countUserSystemRolesBySystemId(Long systemId) {
        String sql = "SELECT COUNT(1) FROM sys_user_system_role WHERE system_id = :systemId";
        Object value = entityManager.createNativeQuery(sql)
                .setParameter("systemId", systemId)
                .getSingleResult();
        return ((Number) value).longValue();
    }

    public long countUserProfilesBySystemId(Long systemId) {
        String sql = "SELECT COUNT(1) FROM sys_user_profile WHERE system_id = :systemId";
        Object value = entityManager.createNativeQuery(sql)
                .setParameter("systemId", systemId)
                .getSingleResult();
        return ((Number) value).longValue();
    }

    public long countUsersByRoleId(Long roleId) {
        String sql = "SELECT COUNT(1) FROM sys_user_role WHERE role_id = :roleId";
        Object value = entityManager.createNativeQuery(sql)
                .setParameter("roleId", roleId)
                .getSingleResult();
        return ((Number) value).longValue();
    }

    public boolean existsMenuPathExcludeId(String path, Long excludeId) {
        String sql = "SELECT COUNT(1) FROM sys_menu WHERE path = :path";
        if (excludeId != null) {
            sql += " AND id <> :excludeId";
        }
        Query query = entityManager.createNativeQuery(sql).setParameter("path", path);
        if (excludeId != null) {
            query.setParameter("excludeId", excludeId);
        }
        long count = ((Number) query.getSingleResult()).longValue();
        return count > 0;
    }

    public boolean existsProjectCodeExcludeId(String projectCode, Long excludeId) {
        String sql = "SELECT COUNT(1) FROM sys_project WHERE project_code = :projectCode";
        if (excludeId != null) {
            sql += " AND id <> :excludeId";
        }
        Query query = entityManager.createNativeQuery(sql).setParameter("projectCode", projectCode);
        if (excludeId != null) {
            query.setParameter("excludeId", excludeId);
        }
        long count = ((Number) query.getSingleResult()).longValue();
        return count > 0;
    }

    public long countChildrenMenus(Long parentId) {
        String sql = "SELECT COUNT(1) FROM sys_menu WHERE parent_id = :parentId";
        Object value = entityManager.createNativeQuery(sql)
                .setParameter("parentId", parentId)
                .getSingleResult();
        return ((Number) value).longValue();
    }

    public long countMenuPermissions(Long menuId) {
        String sql = "SELECT COUNT(1) FROM sys_menu_permission WHERE menu_id = :menuId";
        Object value = entityManager.createNativeQuery(sql)
                .setParameter("menuId", menuId)
                .getSingleResult();
        return ((Number) value).longValue();
    }

    public long countProjectsBySystemId(Long systemId) {
        String sql = "SELECT COUNT(1) FROM sys_project WHERE system_id = :systemId";
        Object value = entityManager.createNativeQuery(sql)
                .setParameter("systemId", systemId)
                .getSingleResult();
        return ((Number) value).longValue();
    }

    @Transactional
    public void replaceUserSystemRoles(Long userId, Long systemId, List<Long> roleIds) {
        entityManager.createNativeQuery("DELETE FROM sys_user_system_role WHERE user_id = :userId AND system_id = :systemId")
                .setParameter("userId", userId)
                .setParameter("systemId", systemId)
                .executeUpdate();
        for (Long roleId : roleIds) {
            entityManager.createNativeQuery("INSERT INTO sys_user_system_role(user_id, system_id, role_id) VALUES (:userId, :systemId, :roleId)")
                    .setParameter("userId", userId)
                    .setParameter("systemId", systemId)
                    .setParameter("roleId", roleId)
                    .executeUpdate();
        }
    }

    private List<UserAdminItem> mapUserItems(List<?> rows) {
        // 按用户ID分组，支持多角色
        Map<Long, UserAdminItem> userMap = new HashMap<>();
        for (Object row : rows) {
            Object[] c = (Object[]) row;
            Long userId = toLong(c[0]);
            Long roleId = toLong(c[4]);
            String roleCode = toStringValue(c[5]);
            String roleName = toStringValue(c[6]);

            UserAdminItem item = userMap.get(userId);
            if (item == null) {
                item = new UserAdminItem();
                item.setId(userId);
                item.setUsername(toStringValue(c[1]));
                item.setNickname(toStringValue(c[2]));
                item.setStatus(toInteger(c[3]));
                item.setRoleIds(new ArrayList<>());
                userMap.put(userId, item);
            }

            // 添加角色（去重）
            if (roleId != null && !item.getRoleIds().contains(roleId)) {
                item.getRoleIds().add(roleId);
            }
            // 保留第一个角色的 roleCode 和 roleName 用于兼容
            if (roleCode != null && item.getRoleCode() == null) {
                item.setRoleCode(roleCode);
                item.setRoleName(roleName);
            }
        }
        return new ArrayList<>(userMap.values());
    }

    private void setParams(Query query, Map<String, Object> params) {
        for (Map.Entry<String, Object> entry : params.entrySet()) {
            query.setParameter(entry.getKey(), entry.getValue());
        }
    }

    private String safeUserSortColumn(String sortBy) {
        if ("username".equalsIgnoreCase(sortBy)) return "u.username";
        if ("nickname".equalsIgnoreCase(sortBy)) return "u.nickname";
        if ("status".equalsIgnoreCase(sortBy)) return "u.status";
        return "u.id";
    }

    private String safeRoleSortColumn(String sortBy) {
        if ("roleCode".equalsIgnoreCase(sortBy)) return "r.role_code";
        if ("roleName".equalsIgnoreCase(sortBy)) return "r.role_name";
        if ("status".equalsIgnoreCase(sortBy)) return "r.status";
        return "r.id";
    }

    private String safeSystemSortColumn(String sortBy) {
        if ("systemCode".equalsIgnoreCase(sortBy)) return "s.system_code";
        if ("systemName".equalsIgnoreCase(sortBy)) return "s.system_name";
        if ("status".equalsIgnoreCase(sortBy)) return "s.status";
        return "s.id";
    }

    private String safeMenuSortColumn(String sortBy) {
        if ("name".equalsIgnoreCase(sortBy)) return "m.name";
        if ("path".equalsIgnoreCase(sortBy)) return "m.path";
        if ("sortNo".equalsIgnoreCase(sortBy)) return "m.sort_no";
        if ("visible".equalsIgnoreCase(sortBy)) return "m.visible";
        return "m.id";
    }

    private String safeProjectSortColumn(String sortBy) {
        if ("projectCode".equalsIgnoreCase(sortBy)) return "p.project_code";
        if ("projectName".equalsIgnoreCase(sortBy)) return "p.project_name";
        if ("status".equalsIgnoreCase(sortBy)) return "p.status";
        return "p.id";
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        return ((Number) value).longValue();
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        return ((Number) value).intValue();
    }

    private String toStringValue(Object value) {
        return value == null ? null : value.toString();
    }
}
