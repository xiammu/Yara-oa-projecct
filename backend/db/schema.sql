-- 嫣然·政企协同与智慧工地中台 初始化库表
-- 默认 MySQL 方言，可根据需要改写为达梦 SQL

CREATE DATABASE IF NOT EXISTS yanran_oa DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE yanran_oa;

-- 租户表
CREATE TABLE IF NOT EXISTS sys_tenant (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    name         VARCHAR(100) NOT NULL COMMENT '租户名称',
    code         VARCHAR(64)  NOT NULL UNIQUE COMMENT '租户编码',
    contact_name VARCHAR(50),
    contact_mobile VARCHAR(20),
    enabled      TINYINT(1)   NOT NULL DEFAULT 1,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT='租户表';

-- 部门/组织
CREATE TABLE IF NOT EXISTS sys_dept (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT       NOT NULL,
    parent_id   BIGINT       DEFAULT 0,
    name        VARCHAR(100) NOT NULL,
    sort        INT          DEFAULT 0,
    enabled     TINYINT(1)   NOT NULL DEFAULT 1,
    deleted     TINYINT(1)   NOT NULL DEFAULT 0,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_tenant (tenant_id)
) COMMENT='部门表';

-- 用户
CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT       NOT NULL,
    username    VARCHAR(64)  NOT NULL UNIQUE,
    real_name   VARCHAR(64),
    password    VARCHAR(255) NOT NULL,
    mobile      VARCHAR(20),
    email       VARCHAR(100),
    dept_id     BIGINT,
    enabled     TINYINT(1)   NOT NULL DEFAULT 1,
    deleted     TINYINT(1)   NOT NULL DEFAULT 0,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_tenant (tenant_id),
    INDEX idx_dept (dept_id)
) COMMENT='系统用户';

-- 角色
CREATE TABLE IF NOT EXISTS sys_role (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT       NOT NULL,
    code        VARCHAR(64)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    data_scope  VARCHAR(32)  DEFAULT 'SELF',
    enabled     TINYINT(1)   NOT NULL DEFAULT 1,
    deleted     TINYINT(1)   NOT NULL DEFAULT 0,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE idx_tenant_code (tenant_id, code)
) COMMENT='角色表';

-- 用户角色关联
CREATE TABLE IF NOT EXISTS sys_user_role (
    id        BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    user_id   BIGINT NOT NULL,
    role_id   BIGINT NOT NULL,
    create_by BIGINT,
    create_by_name VARCHAR(64),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE idx_user_role (tenant_id, user_id, role_id)
) COMMENT='用户角色关联';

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

-- 菜单（后续和前端路由关联）
CREATE TABLE IF NOT EXISTS sys_menu (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT       NOT NULL,
    parent_id   BIGINT       DEFAULT 0,
    name        VARCHAR(100) NOT NULL,
    path        VARCHAR(255),
    component   VARCHAR(255),
    perms       VARCHAR(255),
    type        TINYINT      NOT NULL DEFAULT 1 COMMENT '1:菜单 2:按钮',
    icon        VARCHAR(64),
    sort        INT          DEFAULT 0,
    enabled     TINYINT(1)   NOT NULL DEFAULT 1,
    deleted     TINYINT(1)   NOT NULL DEFAULT 0,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT='菜单权限表';

CREATE TABLE IF NOT EXISTS sys_role_menu (
    id        BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    role_id   BIGINT NOT NULL,
    menu_id   BIGINT NOT NULL,
    UNIQUE idx_role_menu (tenant_id, role_id, menu_id)
) COMMENT='角色菜单关联';

CREATE TABLE IF NOT EXISTS sys_role_dept (
    id        BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    role_id   BIGINT NOT NULL,
    dept_id   BIGINT NOT NULL,
    UNIQUE idx_role_dept (tenant_id, role_id, dept_id)
) COMMENT='角色部门数据权限关联';

CREATE TABLE IF NOT EXISTS sys_role_field_permission (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT      NOT NULL,
    role_id     BIGINT      NOT NULL,
    module_code VARCHAR(64) NOT NULL,
    field_key   VARCHAR(64) NOT NULL,
    visible     TINYINT(1)  NOT NULL DEFAULT 1,
    editable    TINYINT(1)  NOT NULL DEFAULT 1,
    UNIQUE idx_role_field_permission (tenant_id, role_id, module_code, field_key)
) COMMENT='角色字段权限关联';

-- 消息中心：消息表（站内信/小程序/短信的统一抽象）
CREATE TABLE IF NOT EXISTS msg_message (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id    BIGINT       NOT NULL,
    type         VARCHAR(32)  NOT NULL COMMENT 'INBOX/WECHAT/SMS',
    title        VARCHAR(200) NOT NULL,
    content      TEXT         NOT NULL,
    biz_type     VARCHAR(64),
    biz_id       VARCHAR(64),
    create_user  BIGINT,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT='统一消息表';

-- 消息接收记录
CREATE TABLE IF NOT EXISTS msg_receive (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id    BIGINT     NOT NULL,
    message_id   BIGINT     NOT NULL,
    receiver_id  BIGINT     NOT NULL,
    read_flag    TINYINT(1) NOT NULL DEFAULT 0,
    read_time    DATETIME   NULL
) COMMENT='消息接收表';

-- 智慧工地：项目
CREATE TABLE IF NOT EXISTS scm_project (
    id             BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id      BIGINT       NOT NULL,
    dept_id        BIGINT,
    name           VARCHAR(200) NOT NULL,
    short_name     VARCHAR(100),
    code           VARCHAR(64)  NOT NULL,
    location       VARCHAR(255),
    customer_name  VARCHAR(120),
    project_type   VARCHAR(64),
    region         VARCHAR(120),
    manager_id     BIGINT,
    status         VARCHAR(32)  NOT NULL DEFAULT 'ONGOING',
    stage          VARCHAR(32)  NOT NULL DEFAULT 'PLAN',
    progress_percent INT        NOT NULL DEFAULT 0,
    risk_level     VARCHAR(32)  NOT NULL DEFAULT 'LOW',
    overview       TEXT,
    contract_amount DECIMAL(16,2) NOT NULL DEFAULT 0,
    construction_unit VARCHAR(200),
    supervision_unit VARCHAR(200),
    builder_unit   VARCHAR(200),
    start_date     DATE,
    planned_end_date DATE,
    actual_end_date DATE,
    safe_days      INT          NOT NULL DEFAULT 0,
    cover_image    VARCHAR(255),
    related_form_ids_json LONGTEXT,
    related_process_ids_json LONGTEXT,
    deleted        TINYINT(1)   NOT NULL DEFAULT 0,
    create_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE idx_tenant_code (tenant_id, code, deleted)
) COMMENT='工地项目';

SET @ddl = IF(
    (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = 'scm_project' AND column_name = 'dept_id') = 0,
    'ALTER TABLE scm_project ADD COLUMN dept_id BIGINT NULL AFTER tenant_id',
    'SELECT 1'
);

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
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id     BIGINT       NOT NULL,
    project_id    BIGINT       NOT NULL,
    user_id       BIGINT       NOT NULL,
    member_role   VARCHAR(64)  NOT NULL,
    duty_desc     VARCHAR(255),
    joined_on     DATE,
    mobile        VARCHAR(20),
    sort          INT          NOT NULL DEFAULT 0,
    deleted       TINYINT(1)   NOT NULL DEFAULT 0,
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_scm_project_member (tenant_id, project_id, user_id, deleted)
) COMMENT='项目成员表';

CREATE TABLE IF NOT EXISTS scm_project_progress (
    id               BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id        BIGINT       NOT NULL,
    project_id       BIGINT       NOT NULL,
    progress_date    DATE         NOT NULL,
    progress_percent INT          NOT NULL DEFAULT 0,
    stage            VARCHAR(32)  NOT NULL,
    summary          TEXT         NOT NULL,
    risk_level       VARCHAR(32)  NOT NULL DEFAULT 'LOW',
    issue_count      INT          NOT NULL DEFAULT 0,
    created_by       BIGINT,
    created_by_name  VARCHAR(64),
    create_time      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT='项目进度更新记录';

CREATE TABLE IF NOT EXISTS scm_project_log (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id     BIGINT       NOT NULL,
    project_id    BIGINT       NOT NULL,
    action_type   VARCHAR(64)  NOT NULL,
    action_label  VARCHAR(100) NOT NULL,
    content       TEXT         NOT NULL,
    operator_id   BIGINT,
    operator_name VARCHAR(64),
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT='项目操作日志表';

-- 巡查记录
CREATE TABLE IF NOT EXISTS scm_inspection (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id    BIGINT      NOT NULL,
    project_id   BIGINT      NOT NULL,
    inspector_id BIGINT      NOT NULL,
    inspect_time DATETIME    NOT NULL,
    result       VARCHAR(32) NOT NULL COMMENT 'PASS/FAIL',
    remark       TEXT,
    create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT='巡查记录';

-- 隐患 & 整改闭环
CREATE TABLE IF NOT EXISTS scm_hazard (
    id              BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id       BIGINT       NOT NULL,
    project_id      BIGINT       NOT NULL,
    title           VARCHAR(200) NOT NULL,
    level           VARCHAR(32)  NOT NULL,
    status          VARCHAR(32)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/PROCESSING/CLOSED',
    found_time      DATETIME     NOT NULL,
    dead_line       DATETIME,
    create_user_id  BIGINT       NOT NULL,
    responsible_id  BIGINT,
    remark          TEXT,
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT='隐患记录';

CREATE TABLE IF NOT EXISTS scm_hazard_rectify (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id   BIGINT    NOT NULL,
    hazard_id   BIGINT    NOT NULL,
    action_desc TEXT      NOT NULL,
    action_time DATETIME  NOT NULL,
    action_user BIGINT    NOT NULL
) COMMENT='隐患整改记录';

CREATE TABLE IF NOT EXISTS wf_form_definition (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id    BIGINT       NOT NULL,
    name         VARCHAR(100) NOT NULL,
    code         VARCHAR(64)  NOT NULL,
    biz_type     VARCHAR(32)  NOT NULL DEFAULT 'GENERAL',
    render_mode  VARCHAR(32)  NOT NULL DEFAULT 'FORM',
    category     VARCHAR(64),
    approval_enabled TINYINT(1) NOT NULL DEFAULT 0,
    process_id   BIGINT,
    manager_id   BIGINT,
    manager_name VARCHAR(64),
    visible_member_ids_json LONGTEXT,
    description  VARCHAR(500),
    schema_json  LONGTEXT     NOT NULL,
    enabled      TINYINT(1)   NOT NULL DEFAULT 1,
    deleted      TINYINT(1)   NOT NULL DEFAULT 0,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wf_form_definition_tenant_code (tenant_id, code, deleted),
    INDEX idx_wf_form_definition_tenant (tenant_id)
) COMMENT='动态表单定义';

CREATE TABLE IF NOT EXISTS wf_form_record (
    id                  BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id           BIGINT       NOT NULL,
    form_id             BIGINT       NOT NULL,
    process_id          BIGINT,
    process_instance_id BIGINT,
    title               VARCHAR(120) NOT NULL,
    biz_type            VARCHAR(32)  NOT NULL DEFAULT 'GENERAL',
    status              VARCHAR(32)  NOT NULL DEFAULT 'SUBMITTED',
    data_json           LONGTEXT     NOT NULL,
    created_by          BIGINT,
    created_by_name     VARCHAR(64),
    create_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_wf_form_record_tenant_form (tenant_id, form_id),
    INDEX idx_wf_form_record_instance (process_instance_id)
) COMMENT='表单提交记录';

CREATE TABLE IF NOT EXISTS wf_process_definition (
    id           BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id    BIGINT       NOT NULL,
    form_id      BIGINT       NOT NULL,
    name         VARCHAR(100) NOT NULL,
    code         VARCHAR(64)  NOT NULL,
    biz_type     VARCHAR(32)  NOT NULL DEFAULT 'GENERAL',
    description  VARCHAR(500),
    design_json  LONGTEXT     NOT NULL,
    enabled      TINYINT(1)   NOT NULL DEFAULT 1,
    deleted      TINYINT(1)   NOT NULL DEFAULT 0,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wf_process_definition_tenant_code (tenant_id, code, deleted),
    INDEX idx_wf_process_definition_tenant_form (tenant_id, form_id)
) COMMENT='流程定义';

CREATE TABLE IF NOT EXISTS wf_process_instance (
    id                BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id         BIGINT       NOT NULL,
    process_id        BIGINT       NOT NULL,
    form_id           BIGINT       NOT NULL,
    form_record_id    BIGINT       NOT NULL,
    serial_no         VARCHAR(64)  NOT NULL,
    title             VARCHAR(120) NOT NULL,
    biz_type          VARCHAR(32)  NOT NULL DEFAULT 'GENERAL',
    status            VARCHAR(32)  NOT NULL DEFAULT 'IN_PROGRESS',
    current_node_key  VARCHAR(64),
    current_node_name VARCHAR(100),
    starter_id        BIGINT,
    starter_name      VARCHAR(64),
    start_time        DATETIME,
    finish_time       DATETIME,
    data_json         LONGTEXT,
    create_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_wf_process_instance_serial (serial_no),
    INDEX idx_wf_process_instance_tenant_process (tenant_id, process_id),
    INDEX idx_wf_process_instance_starter (tenant_id, starter_id)
) COMMENT='流程实例';

CREATE TABLE IF NOT EXISTS wf_process_task (
    id                 BIGINT PRIMARY KEY AUTO_INCREMENT,
    tenant_id          BIGINT       NOT NULL,
    instance_id        BIGINT       NOT NULL,
    process_id         BIGINT       NOT NULL,
    node_key           VARCHAR(64)  NOT NULL,
    node_name          VARCHAR(100) NOT NULL,
    assignee_type      VARCHAR(32)  NOT NULL,
    assignee_user_id   BIGINT,
    assignee_user_name VARCHAR(64),
    assignee_role_id   BIGINT,
    assignee_role_name VARCHAR(64),
    status             VARCHAR(32)  NOT NULL DEFAULT 'PENDING',
    action             VARCHAR(32)  NOT NULL DEFAULT 'PENDING',
    comment            VARCHAR(255),
    handled_by         BIGINT,
    handled_by_name    VARCHAR(64),
    handled_time       DATETIME,
    sort               INT          NOT NULL DEFAULT 0,
    create_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_wf_process_task_tenant_user (tenant_id, assignee_user_id, status),
    INDEX idx_wf_process_task_instance (instance_id, node_key)
) COMMENT='流程任务';
