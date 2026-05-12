CREATE TABLE IF NOT EXISTS sys_tenant (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(64) NOT NULL,
    contact_name VARCHAR(50),
    contact_mobile VARCHAR(20),
    package_code VARCHAR(32) NOT NULL DEFAULT 'BASIC',
    package_name VARCHAR(64) NOT NULL DEFAULT '基础版',
    max_user_count INT NOT NULL DEFAULT 200,
    max_role_count INT NOT NULL DEFAULT 20,
    max_form_count INT NOT NULL DEFAULT 50,
    max_process_count INT NOT NULL DEFAULT 50,
    max_project_count INT NOT NULL DEFAULT 100,
    approval_center_enabled TINYINT(1) NOT NULL DEFAULT 1,
    project_enabled TINYINT(1) NOT NULL DEFAULT 1,
    operation_audit_enabled TINYINT(1) NOT NULL DEFAULT 1,
    three_member_separation_enabled TINYINT(1) NOT NULL DEFAULT 1,
    privilege_guard_enabled TINYINT(1) NOT NULL DEFAULT 1,
    crypto_mode VARCHAR(16) NOT NULL DEFAULT 'STANDARD',
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_tenant_code (code),
    UNIQUE KEY uk_sys_tenant_tenant_id (tenant_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND index_name = 'uk_sys_tenant_tenant_id') = 0,
    'ALTER TABLE sys_tenant ADD UNIQUE INDEX uk_sys_tenant_tenant_id (tenant_id)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_tenant MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_dept (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    parent_id BIGINT NOT NULL DEFAULT 0,
    org_category VARCHAR(16) NOT NULL DEFAULT 'INTERNAL',
    org_type VARCHAR(32) NOT NULL DEFAULT 'FUNCTIONAL_DEPT',
    name VARCHAR(100) NOT NULL,
    leader_user_id BIGINT NULL,
    external_contact_name VARCHAR(64) NULL,
    external_contact_phone VARCHAR(32) NULL,
    credit_code VARCHAR(64) NULL,
    qualification_level VARCHAR(64) NULL,
    sort INT NOT NULL DEFAULT 0,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sys_dept_tenant (tenant_id),
    INDEX idx_sys_dept_parent (parent_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_dept' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_dept MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_dept' AND column_name = 'leader_user_id') = 0,
    'ALTER TABLE sys_dept ADD COLUMN leader_user_id BIGINT NULL AFTER name',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_dept' AND column_name = 'org_category') = 0,
    'ALTER TABLE sys_dept ADD COLUMN org_category VARCHAR(16) NOT NULL DEFAULT ''INTERNAL'' AFTER parent_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_dept' AND column_name = 'org_type') = 0,
    'ALTER TABLE sys_dept ADD COLUMN org_type VARCHAR(32) NOT NULL DEFAULT ''FUNCTIONAL_DEPT'' AFTER org_category',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_dept' AND column_name = 'external_contact_name') = 0,
    'ALTER TABLE sys_dept ADD COLUMN external_contact_name VARCHAR(64) NULL AFTER leader_user_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_dept' AND column_name = 'external_contact_phone') = 0,
    'ALTER TABLE sys_dept ADD COLUMN external_contact_phone VARCHAR(32) NULL AFTER external_contact_name',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_dept' AND column_name = 'credit_code') = 0,
    'ALTER TABLE sys_dept ADD COLUMN credit_code VARCHAR(64) NULL AFTER external_contact_phone',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_dept' AND column_name = 'qualification_level') = 0,
    'ALTER TABLE sys_dept ADD COLUMN qualification_level VARCHAR(64) NULL AFTER credit_code',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(100) NOT NULL,
    role_code VARCHAR(64) NOT NULL DEFAULT '',
    role_name VARCHAR(64) NOT NULL DEFAULT '',
    access_level VARCHAR(32) NOT NULL DEFAULT 'TENANT_USER',
    data_scope VARCHAR(32) NOT NULL DEFAULT 'SELF',
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_role_tenant_code (tenant_id, code, deleted)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_role' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_role MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_menu (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL DEFAULT '156203',
    parent_id BIGINT NOT NULL DEFAULT 0,
    name VARCHAR(100) NOT NULL,
    menu_name VARCHAR(100) NOT NULL DEFAULT '',
    path VARCHAR(255),
    component VARCHAR(255),
    perms VARCHAR(255),
    type TINYINT NOT NULL DEFAULT 1,
    menu_type TINYINT NOT NULL DEFAULT 1,
    icon VARCHAR(64),
    sort INT NOT NULL DEFAULT 0,
    visible TINYINT(1) NOT NULL DEFAULT 1,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sys_menu_tenant (tenant_id),
    INDEX idx_sys_menu_parent (parent_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_menu' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_menu MODIFY tenant_id CHAR(6) NOT NULL DEFAULT ''156203''',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    username VARCHAR(64) NOT NULL,
    real_name VARCHAR(64),
    password VARCHAR(255) NOT NULL,
    mobile VARCHAR(20),
    mobile_owner_user_id BIGINT,
    login_enabled TINYINT(1) NOT NULL DEFAULT 1,
    email VARCHAR(100),
    archived TINYINT(1) NOT NULL DEFAULT 0,
    archive_reason VARCHAR(255),
    archived_at DATETIME NULL,
    avatar VARCHAR(255),
    dept_id BIGINT,
    status TINYINT(1) NOT NULL DEFAULT 1,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_user_tenant_username (tenant_id, username, deleted),
    INDEX idx_sys_user_tenant (tenant_id),
    INDEX idx_sys_user_dept (dept_id),
    INDEX idx_sys_user_mobile_owner (mobile_owner_user_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_user MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'status') = 0,
    'ALTER TABLE sys_user ADD COLUMN status TINYINT(1) NOT NULL DEFAULT 1 AFTER dept_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND index_name = 'idx_sys_user_mobile') = 0,
    'ALTER TABLE sys_user ADD INDEX idx_sys_user_mobile (mobile)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND index_name = 'idx_sys_user_tenant_mobile') = 0,
    'ALTER TABLE sys_user ADD INDEX idx_sys_user_tenant_mobile (tenant_id, mobile)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'mobile_owner_user_id') = 0,
    'ALTER TABLE sys_user ADD COLUMN mobile_owner_user_id BIGINT NULL AFTER mobile',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'login_enabled') = 0,
    'ALTER TABLE sys_user ADD COLUMN login_enabled TINYINT(1) NOT NULL DEFAULT 1 AFTER mobile_owner_user_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'archived') = 0,
    'ALTER TABLE sys_user ADD COLUMN archived TINYINT(1) NOT NULL DEFAULT 0 AFTER email',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'archive_reason') = 0,
    'ALTER TABLE sys_user ADD COLUMN archive_reason VARCHAR(255) NULL AFTER archived',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND column_name = 'archived_at') = 0,
    'ALTER TABLE sys_user ADD COLUMN archived_at DATETIME NULL AFTER archive_reason',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE sys_user
SET mobile_owner_user_id = id
WHERE mobile_owner_user_id IS NULL;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_user' AND index_name = 'idx_sys_user_mobile_owner') = 0,
    'ALTER TABLE sys_user ADD INDEX idx_sys_user_mobile_owner (mobile_owner_user_id)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    create_by BIGINT,
    create_by_name VARCHAR(64),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_user_role (tenant_id, user_id, role_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user_role' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_user_role MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_user_tenant (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    user_id BIGINT NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    relation_type VARCHAR(16) NOT NULL DEFAULT 'PERMANENT',
    expire_time DATETIME NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_user_tenant (tenant_id, user_id),
    INDEX idx_sys_user_tenant_user (user_id),
    INDEX idx_sys_user_tenant_tenant (tenant_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user_tenant' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_user_tenant MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_tenant_menu_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    menu_id BIGINT NOT NULL,
    permission_code VARCHAR(255) NOT NULL DEFAULT '',
    UNIQUE KEY uk_sys_tenant_menu_permission (tenant_id, menu_id),
    INDEX idx_sys_tenant_menu_permission_tenant (tenant_id),
    INDEX idx_sys_tenant_menu_permission_menu (menu_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant_menu_permission' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_tenant_menu_permission MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_auth_code (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL DEFAULT '000000',
    mobile VARCHAR(20) NOT NULL,
    biz_type VARCHAR(32) NOT NULL DEFAULT 'COMMON',
    code VARCHAR(10) NOT NULL,
    scene VARCHAR(64),
    expire_time DATETIME NOT NULL,
    used TINYINT(1) NOT NULL DEFAULT 0,
    used_time DATETIME NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sys_auth_code_mobile (mobile),
    INDEX idx_sys_auth_code_mobile_code (mobile, code),
    INDEX idx_sys_auth_code_expire (expire_time)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_auth_code' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_auth_code MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_auth_token (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    user_id BIGINT NOT NULL,
    mobile_owner_user_id BIGINT,
    mobile VARCHAR(20),
    username VARCHAR(64) NOT NULL DEFAULT '',
    token VARCHAR(128) NOT NULL,
    expire_time DATETIME NOT NULL,
    last_access_time DATETIME NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_auth_token_token (token),
    INDEX idx_sys_auth_token_user (user_id),
    INDEX idx_sys_auth_token_mobile_owner (mobile_owner_user_id),
    INDEX idx_sys_auth_token_expire (expire_time)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_auth_token' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_auth_token MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_auth_token' AND column_name = 'mobile_owner_user_id') = 0,
    'ALTER TABLE sys_auth_token ADD COLUMN mobile_owner_user_id BIGINT NULL AFTER user_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_auth_token' AND column_name = 'mobile') = 0,
    'ALTER TABLE sys_auth_token ADD COLUMN mobile VARCHAR(20) NULL AFTER mobile_owner_user_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema = DATABASE() AND table_name = 'sys_auth_token' AND index_name = 'idx_sys_auth_token_mobile_owner') = 0,
    'ALTER TABLE sys_auth_token ADD INDEX idx_sys_auth_token_mobile_owner (mobile_owner_user_id)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_wechat_binding (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    mobile_owner_user_id BIGINT NOT NULL,
    mobile VARCHAR(20) NOT NULL,
    union_id VARCHAR(128),
    open_id VARCHAR(128),
    app_id VARCHAR(64),
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_sys_wechat_binding_owner (mobile_owner_user_id),
    INDEX idx_sys_wechat_binding_mobile (mobile),
    UNIQUE KEY uk_sys_wechat_binding_union_id (union_id),
    UNIQUE KEY uk_sys_wechat_binding_open_id (app_id, open_id)
);

CREATE TABLE IF NOT EXISTS sys_tenant_invite (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    mobile VARCHAR(20) NOT NULL,
    real_name VARCHAR(64),
    dept_id BIGINT NULL,
    role_ids VARCHAR(255) NOT NULL DEFAULT '',
    invite_code VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    invited_by BIGINT NULL,
    invited_by_name VARCHAR(64),
    accepted_user_id BIGINT NULL,
    accepted_time DATETIME NULL,
    expire_time DATETIME NULL,
    remark VARCHAR(255),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_tenant_invite_code (invite_code),
    INDEX idx_sys_tenant_invite_tenant_mobile (tenant_id, mobile),
    INDEX idx_sys_tenant_invite_mobile_status (mobile, status)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant_invite' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_tenant_invite MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user_role' AND column_name = 'create_by') = 0,
    'ALTER TABLE sys_user_role ADD COLUMN create_by BIGINT NULL AFTER role_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user_role' AND column_name = 'create_by_name') = 0,
    'ALTER TABLE sys_user_role ADD COLUMN create_by_name VARCHAR(64) NULL AFTER create_by',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_user_role' AND column_name = 'create_time') = 0,
    'ALTER TABLE sys_user_role ADD COLUMN create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP AFTER create_by_name',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'package_code') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN package_code VARCHAR(32) NOT NULL DEFAULT ''BASIC'' AFTER contact_mobile',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'menu_permission_configured') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN menu_permission_configured TINYINT(1) NOT NULL DEFAULT 0 AFTER crypto_mode',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'package_name') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN package_name VARCHAR(64) NOT NULL DEFAULT ''基础版'' AFTER package_code',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'max_user_count') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN max_user_count INT NOT NULL DEFAULT 200 AFTER package_name',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'max_role_count') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN max_role_count INT NOT NULL DEFAULT 20 AFTER max_user_count',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'max_form_count') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN max_form_count INT NOT NULL DEFAULT 50 AFTER max_role_count',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'max_process_count') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN max_process_count INT NOT NULL DEFAULT 50 AFTER max_form_count',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'max_project_count') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN max_project_count INT NOT NULL DEFAULT 100 AFTER max_process_count',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'approval_center_enabled') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN approval_center_enabled TINYINT(1) NOT NULL DEFAULT 1 AFTER max_project_count',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'project_enabled') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN project_enabled TINYINT(1) NOT NULL DEFAULT 1 AFTER approval_center_enabled',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'operation_audit_enabled') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN operation_audit_enabled TINYINT(1) NOT NULL DEFAULT 1 AFTER project_enabled',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'three_member_separation_enabled') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN three_member_separation_enabled TINYINT(1) NOT NULL DEFAULT 1 AFTER operation_audit_enabled',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'privilege_guard_enabled') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN privilege_guard_enabled TINYINT(1) NOT NULL DEFAULT 1 AFTER three_member_separation_enabled',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'crypto_mode') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN crypto_mode VARCHAR(16) NOT NULL DEFAULT ''STANDARD'' AFTER privilege_guard_enabled',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_role' AND column_name = 'access_level') = 0,
    'ALTER TABLE sys_role ADD COLUMN access_level VARCHAR(32) NOT NULL DEFAULT ''TENANT_USER'' AFTER role_name',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_role_menu (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    role_id BIGINT NOT NULL,
    menu_id BIGINT NOT NULL,
    UNIQUE KEY uk_sys_role_menu (tenant_id, role_id, menu_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_role_menu' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_role_menu MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_role_dept (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    role_id BIGINT NOT NULL,
    dept_id BIGINT NOT NULL,
    UNIQUE KEY uk_sys_role_dept (tenant_id, role_id, dept_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_role_dept' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_role_dept MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_role_field_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    role_id BIGINT NOT NULL,
    module_code VARCHAR(64) NOT NULL,
    field_key VARCHAR(64) NOT NULL,
    visible TINYINT(1) NOT NULL DEFAULT 1,
    editable TINYINT(1) NOT NULL DEFAULT 1,
    UNIQUE KEY uk_sys_role_field_permission (tenant_id, role_id, module_code, field_key)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_role_field_permission' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_role_field_permission MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS scm_project (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    dept_id BIGINT,
    name VARCHAR(200) NOT NULL,
    short_name VARCHAR(100),
    code VARCHAR(64) NOT NULL,
    location VARCHAR(255),
    customer_name VARCHAR(120),
    project_type VARCHAR(64),
    region VARCHAR(120),
    manager_id BIGINT,
    status VARCHAR(32) NOT NULL DEFAULT 'ONGOING',
    stage VARCHAR(32) NOT NULL DEFAULT 'PLAN',
    progress_percent INT NOT NULL DEFAULT 0,
    risk_level VARCHAR(32) NOT NULL DEFAULT 'LOW',
    overview TEXT,
    contract_amount DECIMAL(16,2) NOT NULL DEFAULT 0,
    construction_unit VARCHAR(200),
    supervision_unit VARCHAR(200),
    builder_unit VARCHAR(200),
    start_date DATE,
    planned_end_date DATE,
    actual_end_date DATE,
    safe_days INT NOT NULL DEFAULT 0,
    cover_image VARCHAR(255),
    related_form_ids_json LONGTEXT,
    related_process_ids_json LONGTEXT,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_scm_project_tenant_code (tenant_id, code, deleted)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE scm_project MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_option (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    type_code VARCHAR(64) NOT NULL,
    type_name VARCHAR(100) NOT NULL,
    item_value VARCHAR(64) NOT NULL,
    item_label VARCHAR(120) NOT NULL,
    sort INT NOT NULL DEFAULT 0,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    remark VARCHAR(255),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_option_type_value (type_code, item_value)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'dept_id') = 0,
    'ALTER TABLE scm_project ADD COLUMN dept_id BIGINT NULL AFTER tenant_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'short_name') = 0,
    'ALTER TABLE scm_project ADD COLUMN short_name VARCHAR(100) NULL AFTER name',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'customer_name') = 0,
    'ALTER TABLE scm_project ADD COLUMN customer_name VARCHAR(120) NULL AFTER location',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'project_type') = 0,
    'ALTER TABLE scm_project ADD COLUMN project_type VARCHAR(64) NULL AFTER customer_name',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'region') = 0,
    'ALTER TABLE scm_project ADD COLUMN region VARCHAR(120) NULL AFTER project_type',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'stage') = 0,
    'ALTER TABLE scm_project ADD COLUMN stage VARCHAR(32) NOT NULL DEFAULT ''PLAN'' AFTER status',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'progress_percent') = 0,
    'ALTER TABLE scm_project ADD COLUMN progress_percent INT NOT NULL DEFAULT 0 AFTER stage',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'risk_level') = 0,
    'ALTER TABLE scm_project ADD COLUMN risk_level VARCHAR(32) NOT NULL DEFAULT ''LOW'' AFTER progress_percent',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'overview') = 0,
    'ALTER TABLE scm_project ADD COLUMN overview TEXT NULL AFTER risk_level',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'contract_amount') = 0,
    'ALTER TABLE scm_project ADD COLUMN contract_amount DECIMAL(16,2) NOT NULL DEFAULT 0 AFTER overview',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'construction_unit') = 0,
    'ALTER TABLE scm_project ADD COLUMN construction_unit VARCHAR(200) NULL AFTER contract_amount',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'supervision_unit') = 0,
    'ALTER TABLE scm_project ADD COLUMN supervision_unit VARCHAR(200) NULL AFTER construction_unit',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'builder_unit') = 0,
    'ALTER TABLE scm_project ADD COLUMN builder_unit VARCHAR(200) NULL AFTER supervision_unit',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'planned_end_date') = 0,
    'ALTER TABLE scm_project ADD COLUMN planned_end_date DATE NULL AFTER start_date',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'actual_end_date') = 0,
    'ALTER TABLE scm_project ADD COLUMN actual_end_date DATE NULL AFTER planned_end_date',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'safe_days') = 0,
    'ALTER TABLE scm_project ADD COLUMN safe_days INT NOT NULL DEFAULT 0 AFTER actual_end_date',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'cover_image') = 0,
    'ALTER TABLE scm_project ADD COLUMN cover_image VARCHAR(255) NULL AFTER safe_days',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'related_form_ids_json') = 0,
    'ALTER TABLE scm_project ADD COLUMN related_form_ids_json LONGTEXT NULL AFTER cover_image',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'related_process_ids_json') = 0,
    'ALTER TABLE scm_project ADD COLUMN related_process_ids_json LONGTEXT NULL AFTER related_form_ids_json',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS scm_project_member (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    project_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    member_role VARCHAR(64) NOT NULL,
    duty_desc VARCHAR(255),
    joined_on DATE,
    mobile VARCHAR(20),
    sort INT NOT NULL DEFAULT 0,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_scm_project_member (tenant_id, project_id, user_id, deleted)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project_member' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE scm_project_member MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS scm_project_progress (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    project_id BIGINT NOT NULL,
    progress_date DATE NOT NULL,
    progress_percent INT NOT NULL DEFAULT 0,
    stage VARCHAR(32) NOT NULL,
    summary TEXT NOT NULL,
    risk_level VARCHAR(32) NOT NULL DEFAULT 'LOW',
    issue_count INT NOT NULL DEFAULT 0,
    created_by BIGINT,
    created_by_name VARCHAR(64),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project_progress' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE scm_project_progress MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS scm_project_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    project_id BIGINT NOT NULL,
    action_type VARCHAR(64) NOT NULL,
    action_label VARCHAR(100) NOT NULL,
    content TEXT NOT NULL,
    operator_id BIGINT,
    operator_name VARCHAR(64),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project_log' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE scm_project_log MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS wf_form_definition (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(64) NOT NULL,
    biz_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    render_mode VARCHAR(32) NOT NULL DEFAULT 'FORM',
    category VARCHAR(64),
    approval_enabled TINYINT(1) NOT NULL DEFAULT 0,
    process_id BIGINT,
    manager_id BIGINT,
    manager_name VARCHAR(64),
    visible_member_ids_json LONGTEXT,
    description VARCHAR(500),
    schema_json LONGTEXT NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wf_form_definition_tenant_code (tenant_id, code, deleted),
    INDEX idx_wf_form_definition_tenant (tenant_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_form_definition' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE wf_form_definition MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_form_definition' AND column_name = 'category') = 0,
    'ALTER TABLE wf_form_definition ADD COLUMN category VARCHAR(64) NULL AFTER render_mode',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_form_definition' AND column_name = 'manager_id') = 0,
    'ALTER TABLE wf_form_definition ADD COLUMN manager_id BIGINT NULL AFTER category',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_form_definition' AND column_name = 'manager_name') = 0,
    'ALTER TABLE wf_form_definition ADD COLUMN manager_name VARCHAR(64) NULL AFTER manager_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_form_definition' AND column_name = 'visible_member_ids_json') = 0,
    'ALTER TABLE wf_form_definition ADD COLUMN visible_member_ids_json LONGTEXT NULL AFTER manager_name',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_form_definition' AND column_name = 'approval_enabled') = 0,
    'ALTER TABLE wf_form_definition ADD COLUMN approval_enabled TINYINT(1) NOT NULL DEFAULT 0 AFTER category',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_form_definition' AND column_name = 'process_id') = 0,
    'ALTER TABLE wf_form_definition ADD COLUMN process_id BIGINT NULL AFTER approval_enabled',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS wf_form_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    form_id BIGINT NOT NULL,
    process_id BIGINT,
    process_instance_id BIGINT,
    title VARCHAR(120) NOT NULL,
    biz_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    status VARCHAR(32) NOT NULL DEFAULT 'SUBMITTED',
    schema_json LONGTEXT,
    data_json LONGTEXT NOT NULL,
    created_by BIGINT,
    created_by_name VARCHAR(64),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_wf_form_record_tenant_form (tenant_id, form_id),
    INDEX idx_wf_form_record_instance (process_instance_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_form_record' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE wf_form_record MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS wf_process_definition (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    form_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    code VARCHAR(64) NOT NULL,
    biz_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    description VARCHAR(500),
    design_json LONGTEXT NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    deleted TINYINT(1) NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wf_process_definition_tenant_code (tenant_id, code, deleted),
    INDEX idx_wf_process_definition_tenant_form (tenant_id, form_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_process_definition' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE wf_process_definition MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS wf_process_instance (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    process_id BIGINT NOT NULL,
    form_id BIGINT NOT NULL,
    form_record_id BIGINT NOT NULL,
    serial_no VARCHAR(64) NOT NULL,
    title VARCHAR(120) NOT NULL,
    biz_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    status VARCHAR(32) NOT NULL DEFAULT 'IN_PROGRESS',
    current_node_key VARCHAR(64),
    current_node_name VARCHAR(100),
    starter_id BIGINT,
    starter_name VARCHAR(64),
    start_time DATETIME,
    finish_time DATETIME,
    form_schema_json LONGTEXT,
    process_design_json LONGTEXT,
    data_json LONGTEXT,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wf_process_instance_serial (serial_no),
    INDEX idx_wf_process_instance_tenant_process (tenant_id, process_id),
    INDEX idx_wf_process_instance_starter (tenant_id, starter_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_process_instance' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE wf_process_instance MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS wf_process_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    instance_id BIGINT NOT NULL,
    process_id BIGINT NOT NULL,
    node_key VARCHAR(64) NOT NULL,
    node_name VARCHAR(100) NOT NULL,
    assignee_type VARCHAR(32) NOT NULL,
    assignee_user_id BIGINT,
    assignee_user_name VARCHAR(64),
    assignee_role_id BIGINT,
    assignee_role_name VARCHAR(64),
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    action VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    comment VARCHAR(255),
    handled_by BIGINT,
    handled_by_name VARCHAR(64),
    handled_time DATETIME,
    sort INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_wf_process_task_tenant_user (tenant_id, assignee_user_id, status),
    INDEX idx_wf_process_task_instance (instance_id, node_key)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_process_task' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE wf_process_task MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_form_record' AND column_name = 'schema_json') = 0,
    'ALTER TABLE wf_form_record ADD COLUMN schema_json LONGTEXT NULL AFTER status',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_process_instance' AND column_name = 'form_schema_json') = 0,
    'ALTER TABLE wf_process_instance ADD COLUMN form_schema_json LONGTEXT NULL AFTER finish_time',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_process_instance' AND column_name = 'process_design_json') = 0,
    'ALTER TABLE wf_process_instance ADD COLUMN process_design_json LONGTEXT NULL AFTER form_schema_json',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS wf_process_cc_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    instance_id BIGINT NOT NULL,
    process_id BIGINT NOT NULL,
    node_key VARCHAR(64) NOT NULL,
    node_name VARCHAR(100) NOT NULL,
    recipient_user_id BIGINT NOT NULL,
    recipient_user_name VARCHAR(64) NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    source_id BIGINT,
    source_name VARCHAR(100),
    status VARCHAR(32) NOT NULL DEFAULT 'NOTIFIED',
    notified_time DATETIME,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_wf_process_cc_record_instance (instance_id, node_key),
    INDEX idx_wf_process_cc_record_user (tenant_id, recipient_user_id, status)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_process_cc_record' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE wf_process_cc_record MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS wf_approval_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    name VARCHAR(128) NOT NULL DEFAULT '',
    code VARCHAR(64) NOT NULL DEFAULT '',
    description VARCHAR(255),
    module_code VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    form_id BIGINT NOT NULL,
    process_id BIGINT NOT NULL,
    related_form_ids_json LONGTEXT,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    visible_role_ids_json LONGTEXT,
    visible_scope_json LONGTEXT,
    manage_scope_json LONGTEXT,
    field_permission_json LONGTEXT,
    submit_scope_json LONGTEXT,
    edit_scope_json LONGTEXT,
    sort INT NOT NULL DEFAULT 0,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wf_approval_config_tenant_process (tenant_id, process_id),
    INDEX idx_wf_approval_config_tenant_form (tenant_id, form_id),
    INDEX idx_wf_approval_config_tenant_code (tenant_id, code)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE wf_approval_config MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'name') = 0,
    'ALTER TABLE wf_approval_config ADD COLUMN name VARCHAR(128) NOT NULL DEFAULT '''' AFTER tenant_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'code') = 0,
    'ALTER TABLE wf_approval_config ADD COLUMN code VARCHAR(64) NOT NULL DEFAULT '''' AFTER name',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'description') = 0,
    'ALTER TABLE wf_approval_config ADD COLUMN description VARCHAR(255) NULL AFTER code',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'module_code') = 0,
    'ALTER TABLE wf_approval_config ADD COLUMN module_code VARCHAR(32) NOT NULL DEFAULT ''GENERAL'' AFTER description',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'related_form_ids_json') = 0,
    'ALTER TABLE wf_approval_config ADD COLUMN related_form_ids_json LONGTEXT NULL AFTER process_id',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'visible_scope_json') = 0,
    'ALTER TABLE wf_approval_config ADD COLUMN visible_scope_json LONGTEXT NULL AFTER visible_role_ids_json',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'manage_scope_json') = 0,
    'ALTER TABLE wf_approval_config ADD COLUMN manage_scope_json LONGTEXT NULL AFTER visible_scope_json',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'field_permission_json') = 0,
    'ALTER TABLE wf_approval_config ADD COLUMN field_permission_json LONGTEXT NULL AFTER manage_scope_json',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'submit_scope_json') = 0,
    'ALTER TABLE wf_approval_config ADD COLUMN submit_scope_json LONGTEXT NULL AFTER field_permission_json',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'wf_approval_config' AND column_name = 'edit_scope_json') = 0,
    'ALTER TABLE wf_approval_config ADD COLUMN edit_scope_json LONGTEXT NULL AFTER submit_scope_json',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    operator_id BIGINT,
    operator_name VARCHAR(64),
    module_code VARCHAR(64) NOT NULL,
    action_code VARCHAR(64) NOT NULL,
    action_name VARCHAR(120) NOT NULL,
    biz_type VARCHAR(64),
    biz_id VARCHAR(64),
    permission_key VARCHAR(255),
    request_method VARCHAR(16),
    request_path VARCHAR(255),
    ip_address VARCHAR(64),
    success TINYINT(1) NOT NULL DEFAULT 1,
    detail TEXT,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_sys_operation_log_tenant_time (tenant_id, create_time),
    INDEX idx_sys_operation_log_module (tenant_id, module_code, create_time)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_operation_log' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_operation_log MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'current_package_id') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN current_package_id BIGINT NULL AFTER contact_mobile',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'package_status') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN package_status VARCHAR(32) NOT NULL DEFAULT ''ACTIVE'' AFTER package_name',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'trial_start_time') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN trial_start_time DATETIME NULL AFTER crypto_mode',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'trial_end_time') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN trial_end_time DATETIME NULL AFTER trial_start_time',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'expire_time') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN expire_time DATETIME NULL AFTER trial_end_time',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_tenant' AND column_name = 'last_paid_time') = 0,
    'ALTER TABLE sys_tenant ADD COLUMN last_paid_time DATETIME NULL AFTER expire_time',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_package (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(100) NOT NULL,
    package_type VARCHAR(32) NOT NULL DEFAULT 'STANDARD',
    price DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    duration_days INT NOT NULL DEFAULT 365,
    trial_package TINYINT(1) NOT NULL DEFAULT 0,
    description VARCHAR(500),
    sort INT NOT NULL DEFAULT 0,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    max_user_count INT NOT NULL DEFAULT 0,
    max_role_count INT NOT NULL DEFAULT 0,
    max_form_count INT NOT NULL DEFAULT 0,
    max_process_count INT NOT NULL DEFAULT 0,
    max_project_count INT NOT NULL DEFAULT 0,
    approval_center_enabled TINYINT(1) NOT NULL DEFAULT 1,
    project_enabled TINYINT(1) NOT NULL DEFAULT 1,
    operation_audit_enabled TINYINT(1) NOT NULL DEFAULT 1,
    three_member_separation_enabled TINYINT(1) NOT NULL DEFAULT 1,
    privilege_guard_enabled TINYINT(1) NOT NULL DEFAULT 1,
    crypto_mode VARCHAR(16) NOT NULL DEFAULT 'STANDARD',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_package_code (code)
);

CREATE TABLE IF NOT EXISTS sys_package_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    package_id BIGINT NOT NULL,
    feature_code VARCHAR(64) NOT NULL,
    feature_name VARCHAR(100) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    quota_limit INT NULL,
    remark VARCHAR(255),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_package_permission_code (package_id, feature_code),
    INDEX idx_sys_package_permission_package (package_id)
);

CREATE TABLE IF NOT EXISTS sys_payment_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    package_id BIGINT NOT NULL,
    package_code VARCHAR(64) NOT NULL,
    package_name VARCHAR(100) NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    order_type VARCHAR(32) NOT NULL DEFAULT 'UPGRADE',
    order_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    duration_days INT NOT NULL DEFAULT 0,
    current_expire_time DATETIME NULL,
    target_expire_time DATETIME NULL,
    pay_channel VARCHAR(32),
    paid_time DATETIME NULL,
    external_trade_no VARCHAR(64),
    remark VARCHAR(255),
    create_by BIGINT NULL,
    create_by_name VARCHAR(64),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_payment_order_no (order_no),
    INDEX idx_sys_payment_order_tenant (tenant_id),
    INDEX idx_sys_payment_order_status (order_status)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_payment_order' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_payment_order MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_invoice_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id CHAR(6) NOT NULL,
    order_id BIGINT NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    title VARCHAR(120) NOT NULL,
    tax_no_encrypted VARCHAR(255) NOT NULL,
    amount DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    email_encrypted VARCHAR(255) NOT NULL,
    contact_name VARCHAR(64) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'APPLIED',
    remark VARCHAR(255),
    create_by BIGINT NULL,
    create_by_name VARCHAR(64),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_invoice_record_order (order_id),
    INDEX idx_sys_invoice_record_tenant (tenant_id)
);

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'sys_invoice_record' AND column_name = 'tenant_id' AND data_type <> 'char') > 0,
    'ALTER TABLE sys_invoice_record MODIFY tenant_id CHAR(6) NOT NULL',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE sys_tenant
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_dept
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_role
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_menu
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_user
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_user_role
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_user_tenant
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_tenant_menu_permission
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_role_menu
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_role_dept
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_role_field_permission
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE scm_project
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE scm_project_member
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE scm_project_progress
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE scm_project_log
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE wf_form_definition
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE wf_form_record
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE wf_process_definition
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE wf_process_instance
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE wf_process_task
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE wf_process_cc_record
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE wf_approval_config
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_operation_log
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_payment_order
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');

UPDATE sys_invoice_record
SET tenant_id = CASE tenant_id
    WHEN '1' THEN '156203'
    WHEN '2' THEN '284917'
    WHEN '3' THEN '731468'
    ELSE tenant_id
END
WHERE tenant_id IN ('1', '2', '3');
