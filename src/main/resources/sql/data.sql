INSERT INTO sys_user (id, username, password_hash, nickname, status) VALUES
  (1, 'admin', '123456', '超级管理员', 1),
  (2, 'editor', '123456', '内容编辑', 1)
ON DUPLICATE KEY UPDATE nickname = VALUES(nickname), status = VALUES(status);

INSERT INTO sys_system (id, system_code, system_name, status) VALUES
  (1, 'MAIN', '主控系统', 1),
  (2, 'OPS', '运维系统', 1),
  (3, 'WULIU', '物流管理', 1)
ON DUPLICATE KEY UPDATE system_name = VALUES(system_name), status = VALUES(status);

INSERT INTO sys_project (id, system_id, project_code, project_name, owner_user_id, status) VALUES
  (1, 1, 'KETI-CORE', 'Keti核心平台', 1, 1),
  (2, 2, 'KETI-OPS', 'Keti运维平台', 1, 1),
  (3, 3, 'KETI-WULIU', 'Keti物流平台', 1, 1)
ON DUPLICATE KEY UPDATE project_name = VALUES(project_name), status = VALUES(status);

INSERT INTO sys_role (id, role_code, role_name, status) VALUES
  (1, 'ADMIN', '管理员', 1),
  (2, 'EDITOR', '编辑', 1),
  (3, 'SYSTEM_ADMIN', '系统管理员', 1),
  (4, 'MENU_ADMIN', '菜单管理员', 1)
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name), status = VALUES(status);

INSERT INTO sys_permission (id, perm_code, perm_name, resource_type) VALUES
  (1, 'dashboard:view', '查看仪表盘', 'API'),
  (2, 'sys:user:view', '查看用户', 'API'),
  (3, 'sys:user:edit', '编辑用户', 'API'),
  (4, 'sys:role:view', '查看角色', 'API'),
  (5, 'sys:role:edit', '编辑角色', 'API'),
  (6, 'sys:admin:view', '查看超级管理员页', 'API'),
  (7, 'sys:system:view', '查看系统管理', 'API'),
  (8, 'sys:system:edit', '编辑系统管理', 'API'),
  (9, 'sys:menu:view', '查看菜单管理', 'API'),
  (10, 'sys:menu:edit', '编辑菜单管理', 'API'),
  (11, 'sys:project:view', '查看项目管理', 'API'),
  (12, 'sys:project:edit', '编辑项目管理', 'API')
ON DUPLICATE KEY UPDATE perm_name = VALUES(perm_name), resource_type = VALUES(resource_type);

INSERT INTO sys_menu (id, system_id, parent_id, path, name, component, sort_no, visible) VALUES
  -- MAIN: 平台管理菜单
  (1, 1, 0, '/dashboard', '仪表盘', 'DashboardView', 1, 1),
  (2, 1, 0, '/system/users', '用户管理', 'UserManageView', 2, 1),
  (3, 1, 0, '/system/roles', '角色管理', 'RoleManageView', 3, 1),
  (4, 1, 0, '/system/super-admin', '超级管理', 'SuperAdminView', 4, 1),
  (5, 1, 0, '/system/menus', '菜单管理', 'MenuManageView', 5, 1),
  (6, 1, 0, '/system/systems', '系统管理', 'SystemManageView', 6, 1),
  (7, 1, 0, '/system/projects', '项目管理', 'ProjectManageView', 7, 1),

  -- OPS: 运维系统菜单（与 MAIN/WULIU 区分）
  (8, 2, 0, '/ops', '运维中心', 'LayoutView', 1, 1),
  (9, 2, 8, '/ops/alerts', '告警看板', 'DashboardView', 2, 1),
  (10, 2, 8, '/ops/workorders', '工单处理', 'ProjectManageView', 3, 1),

  -- WULIU: 物流管理菜单（与 OPS 区分）
  (11, 3, 0, '/wul', '物流中心', 'LayoutView', 1, 1),
  (12, 3, 11, '/wul/transport', '运输调度', 'ProjectManageView', 2, 1),
  (13, 3, 11, '/wul/warehouse', '仓储管理', 'MenuManageView', 3, 1)
ON DUPLICATE KEY UPDATE name = VALUES(name), component = VALUES(component), sort_no = VALUES(sort_no), visible = VALUES(visible);

INSERT INTO sys_user_role (user_id, role_id) VALUES
  (1, 1),
  (2, 2)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

INSERT INTO sys_user_system_role (user_id, system_id, role_id) VALUES
  (1, 1, 1),
  (1, 1, 3),
  (1, 1, 4),
  (2, 1, 2)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

INSERT INTO sys_role_permission (role_id, permission_id) VALUES
  (1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6),
  (1, 7), (1, 8), (1, 9), (1, 10), (1, 11), (1, 12),
  (2, 1), (2, 2),
  (3, 7), (3, 8),
  (4, 9), (4, 10)
ON DUPLICATE KEY UPDATE permission_id = VALUES(permission_id);

INSERT INTO sys_menu_permission (menu_id, permission_id) VALUES
  (1, 1),
  (2, 2),
  (3, 4),
  (4, 6),
  (5, 9),
  (6, 7),
  (7, 11),
  (8, 1),
  (9, 1),
  (10, 11),
  (11, 1),
  (12, 11),
  (13, 9)
ON DUPLICATE KEY UPDATE permission_id = VALUES(permission_id);

INSERT INTO sys_user_profile (id, user_id, system_id, display_name, email, phone, status) VALUES
  (1, 1, 1, '超级管理员-MAIN', 'admin@keti.local', '13800000001', 1),
  (2, 2, 1, '编辑-MAIN', 'editor@keti.local', '13800000002', 1)
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name), email = VALUES(email), phone = VALUES(phone), status = VALUES(status);

-- ===== 最小中心认证初始化数据 =====
INSERT INTO auth_client (id, client_id, client_secret, client_name, redirect_uris, status) VALUES
  (1, 'crm-web', 'crm-web-secret-dev', 'CRM前端系统', 'http://localhost:5173/sso/callback', 1),
  (2, 'ops-web', 'ops-web-secret-dev', 'OPS前端系统', 'http://localhost:5174/sso/callback', 1)
ON DUPLICATE KEY UPDATE
  client_secret = VALUES(client_secret),
  client_name = VALUES(client_name),
  redirect_uris = VALUES(redirect_uris),
  status = VALUES(status);
