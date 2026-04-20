CREATE TABLE IF NOT EXISTS sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
  username VARCHAR(64) NOT NULL UNIQUE COMMENT '登录名',
  password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希',
  nickname VARCHAR(64) NOT NULL COMMENT '昵称',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

CREATE TABLE IF NOT EXISTS sys_system (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '系统ID',
  system_code VARCHAR(64) NOT NULL UNIQUE COMMENT '系统编码',
  system_name VARCHAR(128) NOT NULL COMMENT '系统名称',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统表';

CREATE TABLE IF NOT EXISTS sys_project (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '项目ID',
  system_id BIGINT NOT NULL COMMENT '归属系统ID',
  project_code VARCHAR(64) NOT NULL UNIQUE COMMENT '项目编码',
  project_name VARCHAR(128) NOT NULL COMMENT '项目名称',
  owner_user_id BIGINT NULL COMMENT '项目负责人用户ID',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_project_system_id (system_id),
  CONSTRAINT fk_project_system FOREIGN KEY (system_id) REFERENCES sys_system(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目表';

CREATE TABLE IF NOT EXISTS sys_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '角色ID',
  role_code VARCHAR(64) NOT NULL UNIQUE COMMENT '角色编码',
  role_name VARCHAR(64) NOT NULL COMMENT '角色名称',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE IF NOT EXISTS sys_permission (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '权限ID',
  perm_code VARCHAR(128) NOT NULL UNIQUE COMMENT '权限编码',
  perm_name VARCHAR(128) NOT NULL COMMENT '权限名称',
  resource_type VARCHAR(32) NOT NULL DEFAULT 'API' COMMENT 'API/MENU/BUTTON',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权限表';

CREATE TABLE IF NOT EXISTS sys_menu (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '菜单ID',
  system_id BIGINT NOT NULL COMMENT '所属系统ID',
  parent_id BIGINT NOT NULL DEFAULT 0 COMMENT '父菜单ID',
  path VARCHAR(128) NOT NULL UNIQUE COMMENT '前端路由path',
  name VARCHAR(64) NOT NULL COMMENT '前端路由name',
  component VARCHAR(128) NOT NULL COMMENT '前端组件名',
  sort_no INT NOT NULL DEFAULT 0 COMMENT '排序',
  visible TINYINT NOT NULL DEFAULT 1 COMMENT '1显示 0隐藏',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_menu_system_id (system_id),
  CONSTRAINT fk_menu_system FOREIGN KEY (system_id) REFERENCES sys_system(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单表';

CREATE TABLE IF NOT EXISTS sys_user_role (
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, role_id),
  KEY idx_ur_role_id (role_id),
  CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联(兼容旧逻辑)';

CREATE TABLE IF NOT EXISTS sys_user_system_role (
  user_id BIGINT NOT NULL,
  system_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, system_id, role_id),
  KEY idx_usr_system (system_id),
  KEY idx_usr_role (role_id),
  CONSTRAINT fk_usr_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT fk_usr_system FOREIGN KEY (system_id) REFERENCES sys_system(id),
  CONSTRAINT fk_usr_role FOREIGN KEY (role_id) REFERENCES sys_role(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户-系统-角色关联';

CREATE TABLE IF NOT EXISTS sys_role_permission (
  role_id BIGINT NOT NULL,
  permission_id BIGINT NOT NULL,
  PRIMARY KEY (role_id, permission_id),
  KEY idx_rp_perm_id (permission_id),
  CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role(id),
  CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES sys_permission(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色权限关联';

CREATE TABLE IF NOT EXISTS sys_menu_permission (
  menu_id BIGINT NOT NULL,
  permission_id BIGINT NOT NULL,
  PRIMARY KEY (menu_id, permission_id),
  KEY idx_mp_perm_id (permission_id),
  CONSTRAINT fk_mp_menu FOREIGN KEY (menu_id) REFERENCES sys_menu(id),
  CONSTRAINT fk_mp_perm FOREIGN KEY (permission_id) REFERENCES sys_permission(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单权限关联';

CREATE TABLE IF NOT EXISTS sys_user_profile (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  system_id BIGINT NOT NULL,
  display_name VARCHAR(128) NULL,
  email VARCHAR(128) NULL,
  phone VARCHAR(32) NULL,
  ext_json JSON NULL,
  status TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_profile_user_system (user_id, system_id),
  CONSTRAINT fk_user_profile_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT fk_user_profile_system FOREIGN KEY (system_id) REFERENCES sys_system(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户在不同系统下的扩展信息';

-- ===== 兼容旧库结构（已存在旧表时自动补字段） =====
ALTER TABLE sys_menu
  ADD COLUMN IF NOT EXISTS system_id BIGINT NOT NULL DEFAULT 1 AFTER id;

ALTER TABLE sys_menu
  ADD COLUMN IF NOT EXISTS parent_id BIGINT NOT NULL DEFAULT 0 AFTER system_id;

ALTER TABLE sys_menu
  ADD COLUMN IF NOT EXISTS sort_no INT NOT NULL DEFAULT 0 AFTER component;

ALTER TABLE sys_menu
  ADD COLUMN IF NOT EXISTS visible TINYINT NOT NULL DEFAULT 1 AFTER sort_no;

ALTER TABLE sys_project
  ADD COLUMN IF NOT EXISTS system_id BIGINT NOT NULL DEFAULT 1 AFTER id;

ALTER TABLE sys_project
  ADD COLUMN IF NOT EXISTS owner_user_id BIGINT NULL AFTER project_name;

-- ===== 最小中心认证模型（兼容现有功能，新增不替换） =====
CREATE TABLE IF NOT EXISTS auth_client (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  client_id VARCHAR(64) NOT NULL UNIQUE COMMENT '客户端ID',
  client_secret VARCHAR(255) NOT NULL COMMENT '客户端密钥(建议存哈希)',
  client_name VARCHAR(128) NOT NULL COMMENT '客户端名称',
  redirect_uris TEXT NOT NULL COMMENT '回调地址，逗号分隔',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='中心认证客户端表';

CREATE TABLE IF NOT EXISTS auth_authorization_code (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  code VARCHAR(128) NOT NULL UNIQUE COMMENT '授权码',
  client_id VARCHAR(64) NOT NULL COMMENT '客户端ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  redirect_uri VARCHAR(512) NOT NULL COMMENT '回调地址',
  expires_at DATETIME NOT NULL COMMENT '过期时间',
  consumed TINYINT NOT NULL DEFAULT 0 COMMENT '是否已消费',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_auth_code_client (client_id),
  KEY idx_auth_code_user (user_id),
  CONSTRAINT fk_auth_code_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='授权码表';

CREATE TABLE IF NOT EXISTS auth_token (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  access_token VARCHAR(256) NOT NULL UNIQUE COMMENT '访问令牌',
  refresh_token VARCHAR(256) NOT NULL UNIQUE COMMENT '刷新令牌',
  client_id VARCHAR(64) NOT NULL COMMENT '客户端ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  access_expires_at DATETIME NOT NULL COMMENT 'access过期时间',
  refresh_expires_at DATETIME NOT NULL COMMENT 'refresh过期时间',
  revoked TINYINT NOT NULL DEFAULT 0 COMMENT '1已失效',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_auth_token_client (client_id),
  KEY idx_auth_token_user (user_id),
  CONSTRAINT fk_auth_token_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='中心认证令牌表';

CREATE TABLE IF NOT EXISTS ai_chat_session (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '会话ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  title VARCHAR(128) NOT NULL COMMENT '会话标题',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_ai_chat_session_user_id (user_id),
  CONSTRAINT fk_ai_chat_session_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI会话表';

CREATE TABLE IF NOT EXISTS ai_chat_message (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '消息ID',
  session_id BIGINT NOT NULL COMMENT '会话ID',
  role VARCHAR(16) NOT NULL COMMENT 'user/assistant',
  content TEXT NOT NULL COMMENT '消息内容',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_ai_chat_message_session_id (session_id),
  CONSTRAINT fk_ai_chat_message_session FOREIGN KEY (session_id) REFERENCES ai_chat_session(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI消息表';
