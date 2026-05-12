INSERT IGNORE INTO sys_tenant (id, tenant_id, name, code, contact_name, contact_mobile, enabled)
VALUES
    (1, 156203, '默认租户', 'default', '平台管理员', '13800000000', 1),
    (2, 284917, '华东建设集团', 'east-build', '李经理', '13800000002', 1),
    (3, 731468, '西南项目公司', 'southwest-site', '王经理', '13800000003', 1);

INSERT IGNORE INTO sys_dept (id, tenant_id, parent_id, org_category, org_type, name, sort, enabled, deleted)
VALUES
    (1, 156203, 0, 'INTERNAL', 'GROUP', '总经办', 1, 1, 0),
    (2, 156203, 1, 'INTERNAL', 'FUNCTIONAL_DEPT', '工程中心', 2, 1, 0),
    (3, 156203, 2, 'INTERNAL', 'PROJECT_TEAM', '安全巡检组', 1, 1, 0),
    (4, 284917, 0, 'INTERNAL', 'GROUP', '项目总部', 1, 1, 0),
    (5, 284917, 4, 'INTERNAL', 'PROJECT_TEAM', '一号工地', 1, 1, 0),
    (6, 731468, 0, 'INTERNAL', 'GROUP', '区域公司', 1, 1, 0);

INSERT IGNORE INTO sys_role (id, tenant_id, code, name, role_code, role_name, data_scope, enabled, deleted)
VALUES
    (1, 156203, 'SUPER_ADMIN', '超级管理员', 'SUPER_ADMIN', '超级管理员', 'ALL', 1, 0),
    (2, 156203, 'SAFETY_MANAGER', '安全经理', 'SAFETY_MANAGER', '安全经理', 'DEPT_AND_CHILD', 1, 0),
    (3, 284917, 'PROJECT_MANAGER', '项目经理', 'PROJECT_MANAGER', '项目经理', 'CUSTOM', 1, 0),
    (4, 731468, 'TENANT_ADMIN', '租户管理员', 'TENANT_ADMIN', '租户管理员', 'TENANT', 1, 0);

INSERT IGNORE INTO sys_menu (id, tenant_id, parent_id, name, menu_name, path, component, perms, type, menu_type, icon, sort, visible, enabled, deleted)
VALUES
    (1, 156203, 0, '工作台', '工作台', '/system/dashboard', 'dashboard/index', 'dashboard:view', 1, 1, 'HomeFilled', 1, 1, 1, 0),
    (2, 156203, 0, '项目管理', '项目管理', '/system/projects', 'project/index', 'project:view', 1, 1, 'OfficeBuilding', 2, 1, 1, 0),
    (3, 156203, 0, '系统管理', '系统管理', '/system', 'Layout', 'system:view', 1, 1, 'Setting', 4, 1, 1, 0),
    (4, 156203, 12, '租户管理', '租户管理', '/system/tenants', 'system/TenantList', 'tenant:manage', 1, 1, 'DataBoard', 1, 1, 1, 0),
    (5, 156203, 3, '部门管理', '部门管理', '/system/depts', 'system/DeptList', 'dept:manage', 1, 1, 'Connection', 1, 1, 1, 0),
    (6, 156203, 3, '角色管理', '角色管理', '/system/roles', 'system/RoleList', 'role:manage', 1, 1, 'Key', 2, 1, 1, 0),
    (7, 156203, 3, '用户管理', '用户管理', '/system/users', 'system/UserList', 'user:manage', 1, 1, 'UserFilled', 3, 1, 1, 0),
    (8, 156203, 3, '系统设置', '系统设置', '', '', 'setting:view', 1, 1, 'Tools', 4, 1, 1, 0),
    (81, 156203, 8, '系统字典', '系统字典', '/system/setting', 'system/setting/index', 'setting:view', 1, 1, 'Tools', 1, 1, 1, 0),
    (82, 156203, 8, '安全治理', '安全治理', '/system/setting/security', 'system/setting/security', 'setting:view', 1, 1, 'Lock', 2, 1, 1, 0),
    (83, 156203, 8, '操作审计', '操作审计', '/system/setting/audit', 'system/setting/audit', 'setting:view', 1, 1, 'Document', 3, 1, 1, 0),
    (12, 156203, 0, '平台管理', '平台管理', '', '', 'platform:view', 1, 1, 'Monitor', 3, 1, 1, 0),
    (15, 156203, 12, '平台参数配置', '平台参数配置', '/system/platform-config', 'system/PlatformConfig', 'platform:view', 1, 1, 'Setting', 4, 1, 1, 0),
    (13, 156203, 12, '菜单管理', '菜单管理', '/system/menus', 'system/MenuList', 'menu:manage', 1, 1, 'Menu', 2, 1, 1, 0),
    (101, 156203, 4, '新增租户', '新增租户', '', '', 'tenant:create', 2, 2, '', 1, 1, 1, 0),
    (102, 156203, 4, '编辑租户', '编辑租户', '', '', 'tenant:update', 2, 2, '', 2, 1, 1, 0),
    (103, 156203, 4, '租户启停', '租户启停', '', '', 'tenant:status', 2, 2, '', 3, 1, 1, 0),
    (201, 156203, 5, '新增部门', '新增部门', '', '', 'dept:create', 2, 2, '', 1, 1, 1, 0),
    (202, 156203, 5, '编辑部门', '编辑部门', '', '', 'dept:update', 2, 2, '', 2, 1, 1, 0),
    (203, 156203, 5, '部门启停', '部门启停', '', '', 'dept:status', 2, 2, '', 3, 1, 1, 0),
    (204, 156203, 5, '删除部门', '删除部门', '', '', 'dept:delete', 2, 2, '', 4, 1, 1, 0),
    (301, 156203, 6, '新增角色', '新增角色', '', '', 'role:create', 2, 2, '', 1, 1, 1, 0),
    (302, 156203, 6, '编辑角色', '编辑角色', '', '', 'role:update', 2, 2, '', 2, 1, 1, 0),
    (303, 156203, 6, '角色启停', '角色启停', '', '', 'role:status', 2, 2, '', 3, 1, 1, 0),
    (304, 156203, 6, '删除角色', '删除角色', '', '', 'role:delete', 2, 2, '', 4, 1, 1, 0),
    (305, 156203, 6, '角色成员', '角色成员', '', '', 'role:member:view', 2, 2, '', 5, 1, 1, 0),
    (1301, 156203, 13, '新增菜单', '新增菜单', '', '', 'menu:create', 2, 2, '', 1, 1, 1, 0),
    (1302, 156203, 13, '编辑菜单', '编辑菜单', '', '', 'menu:update', 2, 2, '', 2, 1, 1, 0),
    (1303, 156203, 13, '菜单启停', '菜单启停', '', '', 'menu:status', 2, 2, '', 3, 1, 1, 0),
    (1304, 156203, 13, '删除菜单', '删除菜单', '', '', 'menu:delete', 2, 2, '', 4, 1, 1, 0),
    (1305, 156203, 13, '菜单排序', '菜单排序', '', '', 'menu:sort', 2, 2, '', 5, 1, 1, 0),
    (401, 156203, 7, '新增用户', '新增用户', '', '', 'user:create', 2, 2, '', 1, 1, 1, 0),
    (402, 156203, 7, '编辑用户', '编辑用户', '', '', 'user:update', 2, 2, '', 2, 1, 1, 0),
    (403, 156203, 7, '用户启停', '用户启停', '', '', 'user:status', 2, 2, '', 3, 1, 1, 0),
    (404, 156203, 7, '重置密码', '重置密码', '', '', 'user:reset-password', 2, 2, '', 4, 1, 1, 0),
    (405, 156203, 7, '删除用户', '删除用户', '', '', 'user:delete', 2, 2, '', 5, 1, 1, 0),
    (801, 156203, 8, '字典维护', '字典维护', '', '', 'setting:update', 2, 2, '', 1, 1, 1, 0);

INSERT IGNORE INTO sys_user (id, tenant_id, username, real_name, password, mobile, email, dept_id, enabled, deleted)
VALUES
    (1, 156203, 'superadmin', '系统管理员', '123456', '13800000000', 'admin@example.com', 1, 1, 0),
    (2, 156203, 'sys_admin_audit', '审计管理员', '123456', '13800000001', 'audit@example.com', 3, 1, 0),
    (3, 284917, 'east_pm', '华东项目经理', '123456', '13800000002', 'east@example.com', 5, 1, 0),
    (4, 731468, 'south_admin', '西南管理员', '123456', '13800000003', 'south@example.com', 6, 1, 0);

INSERT IGNORE INTO sys_user_role (id, tenant_id, user_id, role_id, create_by, create_by_name)
VALUES
    (1, 156203, 1, 1, 1, '系统管理员'),
    (2, 156203, 2, 2, 1, '系统管理员'),
    (3, 284917, 3, 3, 3, '华东项目经理'),
    (4, 731468, 4, 4, 4, '西南管理员');

INSERT IGNORE INTO sys_user_tenant (tenant_id, user_id, enabled, relation_type)
VALUES
    (156203, 1, 1, 'PERMANENT'),
    (156203, 2, 1, 'PERMANENT'),
    (284917, 3, 1, 'PERMANENT'),
    (731468, 4, 1, 'PERMANENT');

INSERT IGNORE INTO sys_role_menu (id, tenant_id, role_id, menu_id)
VALUES
    (1, 156203, 1, 1),
    (2, 156203, 1, 2),
    (3, 156203, 1, 3),
    (19, 156203, 1, 12),
    (21, 156203, 1, 15),
    (4, 156203, 1, 4),
    (20, 156203, 1, 13),
    (5, 156203, 1, 5),
    (6, 156203, 1, 6),
    (7, 156203, 1, 7),
    (8, 156203, 1, 8),
    (9, 156203, 2, 1),
    (10, 156203, 2, 2),
    (11, 156203, 2, 5),
    (12, 156203, 2, 7),
    (13, 284917, 3, 1),
    (14, 284917, 3, 2),
    (15, 284917, 3, 7),
    (16, 731468, 4, 1),
    (17, 731468, 4, 2),
    (18, 731468, 4, 7),
    (101, 156203, 1, 101),
    (102, 156203, 1, 102),
    (103, 156203, 1, 103),
    (104, 156203, 1, 201),
    (105, 156203, 1, 202),
    (106, 156203, 1, 203),
    (107, 156203, 1, 204),
    (108, 156203, 1, 301),
    (109, 156203, 1, 302),
    (110, 156203, 1, 303),
    (111, 156203, 1, 304),
    (130, 156203, 1, 305),
    (131, 156203, 1, 1301),
    (132, 156203, 1, 1302),
    (133, 156203, 1, 1303),
    (134, 156203, 1, 1304),
    (135, 156203, 1, 1305),
    (112, 156203, 1, 401),
    (113, 156203, 1, 402),
    (114, 156203, 1, 403),
    (115, 156203, 1, 404),
    (116, 156203, 1, 405),
    (117, 156203, 2, 201),
    (118, 156203, 2, 202),
    (119, 156203, 2, 401),
    (120, 156203, 2, 402),
    (121, 156203, 2, 403),
    (122, 156203, 2, 404),
    (129, 156203, 1, 801),
    (123, 284917, 3, 401),
    (124, 284917, 3, 402),
    (125, 284917, 3, 403),
    (126, 731468, 4, 401),
    (127, 731468, 4, 402),
    (128, 731468, 4, 403);

INSERT IGNORE INTO sys_tenant_menu_permission (tenant_id, menu_id, permission_code)
SELECT t.tenant_id, m.id, COALESCE(m.perms, '')
FROM sys_tenant t
JOIN sys_menu m ON m.tenant_id = 156203 AND m.deleted = 0;

DELETE FROM sys_menu WHERE id = 905 AND perms = 'menu:sort';

INSERT IGNORE INTO sys_role_dept (id, tenant_id, role_id, dept_id)
VALUES
    (1, 284917, 3, 4),
    (2, 284917, 3, 5);

INSERT IGNORE INTO sys_role_field_permission (tenant_id, role_id, module_code, field_key, visible, editable)
VALUES
    (156203, 1, 'project', 'name', 1, 1),
    (156203, 1, 'project', 'code', 1, 1),
    (156203, 1, 'project', 'deptId', 1, 1),
    (156203, 1, 'project', 'managerId', 1, 1),
    (156203, 1, 'project', 'progressPercent', 1, 1),
    (156203, 1, 'project_progress', 'progressPercent', 1, 1),
    (156203, 1, 'project_member', 'userId', 1, 1),
    (156203, 1, 'user', 'username', 1, 1),
    (156203, 1, 'user', 'roleIds', 1, 1),
    (156203, 2, 'project', 'contractAmount', 1, 0),
    (156203, 2, 'project', 'customerName', 1, 1),
    (156203, 2, 'project', 'progressPercent', 1, 1),
    (156203, 2, 'project_progress', 'summary', 1, 1),
    (156203, 2, 'user', 'password', 0, 0),
    (284917, 3, 'project', 'name', 1, 1),
    (284917, 3, 'project', 'code', 1, 1),
    (284917, 3, 'project', 'deptId', 1, 1),
    (284917, 3, 'project_member', 'userId', 1, 1),
    (284917, 3, 'user', 'username', 1, 1),
    (731468, 4, 'project', 'name', 1, 1),
    (731468, 4, 'project', 'code', 1, 1),
    (731468, 4, 'project', 'deptId', 1, 1),
    (731468, 4, 'user', 'username', 1, 1),
    (731468, 4, 'user', 'roleIds', 1, 1);

INSERT IGNORE INTO sys_menu (id, tenant_id, parent_id, name, menu_name, path, component, perms, type, menu_type, icon, sort, visible, enabled, deleted)
VALUES
    (210, 156203, 2, '新增项目', '新增项目', '', '', 'project:create', 2, 2, '', 1, 1, 1, 0),
    (211, 156203, 2, '编辑项目', '编辑项目', '', '', 'project:update', 2, 2, '', 2, 1, 1, 0),
    (212, 156203, 2, '更新进度', '更新进度', '', '', 'project:progress:update', 2, 2, '', 3, 1, 1, 0),
    (213, 156203, 2, '查看成员', '查看成员', '', '', 'project:member:view', 2, 2, '', 4, 1, 1, 0),
    (214, 156203, 2, '新增成员', '新增成员', '', '', 'project:member:add', 2, 2, '', 5, 1, 1, 0),
    (215, 156203, 2, '移除成员', '移除成员', '', '', 'project:member:remove', 2, 2, '', 6, 1, 1, 0),
    (216, 156203, 2, '查看日志', '查看日志', '', '', 'project:log:view', 2, 2, '', 7, 1, 1, 0),
    (217, 156203, 2, '删除项目', '删除项目', '', '', 'project:delete', 2, 2, '', 8, 1, 1, 0);

INSERT IGNORE INTO sys_role_menu (id, tenant_id, role_id, menu_id)
VALUES
    (210, 156203, 1, 210),
    (211, 156203, 1, 211),
    (212, 156203, 1, 212),
    (213, 156203, 1, 213),
    (214, 156203, 1, 214),
    (215, 156203, 1, 215),
    (216, 156203, 1, 216),
    (217, 156203, 1, 217),
    (218, 156203, 2, 213),
    (219, 156203, 2, 216),
    (220, 284917, 3, 210),
    (221, 284917, 3, 211),
    (222, 284917, 3, 212),
    (223, 284917, 3, 213),
    (224, 284917, 3, 214),
    (225, 284917, 3, 215),
    (226, 284917, 3, 216),
    (227, 284917, 3, 217),
    (228, 731468, 4, 210),
    (229, 731468, 4, 211),
    (230, 731468, 4, 212),
    (231, 731468, 4, 213),
    (232, 731468, 4, 214),
    (233, 731468, 4, 215),
    (234, 731468, 4, 216),
    (235, 731468, 4, 217);

INSERT IGNORE INTO sys_menu (id, tenant_id, parent_id, name, menu_name, path, component, perms, type, menu_type, icon, sort, visible, enabled, deleted)
VALUES
    (9, 156203, 0, '表单引擎', '表单引擎', '/system/forms', 'form/index', 'form:manage', 1, 1, 'Tickets', 4, 1, 1, 0),
    (10, 156203, 0, '流程引擎', '流程引擎', '/system/workflow', 'workflow/index', 'workflow:manage', 1, 1, 'Share', 5, 1, 1, 0),
    (11, 156203, 0, '审批中心', '审批中心', '/system/approvals', 'workflow/approvals', 'workflow:start', 1, 1, 'Promotion', 6, 1, 1, 0),
    (901, 156203, 9, '新增表单', '新增表单', '', '', 'form:create', 2, 2, '', 1, 1, 1, 0),
    (902, 156203, 9, '编辑表单', '编辑表单', '', '', 'form:update', 2, 2, '', 2, 1, 1, 0),
    (903, 156203, 9, '删除表单', '删除表单', '', '', 'form:delete', 2, 2, '', 3, 1, 1, 0),
    (904, 156203, 9, '查看记录', '查看记录', '', '', 'form:record:view', 2, 2, '', 4, 1, 1, 0),
    (1001, 156203, 10, '新增流程', '新增流程', '', '', 'workflow:create', 2, 2, '', 1, 1, 1, 0),
    (1002, 156203, 10, '编辑流程', '编辑流程', '', '', 'workflow:update', 2, 2, '', 2, 1, 1, 0),
    (1003, 156203, 10, '删除流程', '删除流程', '', '', 'workflow:delete', 2, 2, '', 3, 1, 1, 0),
    (1004, 156203, 10, '发起流程', '发起流程', '', '', 'workflow:start', 2, 2, '', 4, 1, 1, 0),
    (1005, 156203, 10, '查看任务', '查看任务', '', '', 'workflow:task:view', 2, 2, '', 5, 1, 1, 0),
    (1006, 156203, 10, '审批通过', '审批通过', '', '', 'workflow:task:approve', 2, 2, '', 6, 1, 1, 0),
    (1007, 156203, 10, '审批驳回', '审批驳回', '', '', 'workflow:task:reject', 2, 2, '', 7, 1, 1, 0),
    (1008, 156203, 10, '查看实例', '查看实例', '', '', 'workflow:instance:view', 2, 2, '', 8, 1, 1, 0);

INSERT IGNORE INTO sys_role_menu (id, tenant_id, role_id, menu_id)
VALUES
    (901, 156203, 1, 9),
    (902, 156203, 1, 10),
    (903, 156203, 1, 11),
    (904, 156203, 1, 901),
    (905, 156203, 1, 902),
    (906, 156203, 1, 903),
    (907, 156203, 1, 904),
    (908, 156203, 1, 1001),
    (909, 156203, 1, 1002),
    (910, 156203, 1, 1003),
    (911, 156203, 1, 1004),
    (912, 156203, 1, 1005),
    (913, 156203, 1, 1006),
    (914, 156203, 1, 1007),
    (915, 156203, 1, 1008),
    (916, 156203, 2, 11),
    (917, 156203, 2, 1004),
    (918, 156203, 2, 1005),
    (919, 156203, 2, 1006),
    (920, 156203, 2, 1007),
    (921, 156203, 2, 1008),
    (922, 284917, 3, 11),
    (923, 284917, 3, 1004),
    (924, 284917, 3, 1005),
    (925, 284917, 3, 1006),
    (926, 284917, 3, 1007),
    (927, 284917, 3, 1008),
    (928, 731468, 4, 11),
    (929, 731468, 4, 1004),
    (930, 731468, 4, 1005),
    (931, 731468, 4, 1006),
    (932, 731468, 4, 1007),
    (933, 731468, 4, 1008);

INSERT IGNORE INTO sys_option (id, type_code, type_name, item_value, item_label, sort, enabled, remark)
VALUES
    (1, 'project_status', '项目状态', 'PLAN', '筹备中', 1, 1, '项目尚处于筹备或立项阶段'),
    (2, 'project_status', '项目状态', 'ONGOING', '进行中', 2, 1, '项目正在实施推进'),
    (3, 'project_status', '项目状态', 'COMPLETED', '已完成', 3, 1, '项目已验收完成'),
    (4, 'project_status', '项目状态', 'PAUSED', '已暂停', 4, 1, '项目因外部因素暂停'),
    (11, 'project_stage', '项目阶段', 'PLAN', '计划阶段', 1, 1, '项目计划与准备'),
    (12, 'project_stage', '项目阶段', 'DESIGN', '设计深化', 2, 1, '设计方案深化与评审'),
    (13, 'project_stage', '项目阶段', 'FOUNDATION', '基础施工', 3, 1, '基础与土建作业'),
    (14, 'project_stage', '项目阶段', 'CONSTRUCTION', '主体施工', 4, 1, '主体结构与安装施工'),
    (15, 'project_stage', '项目阶段', 'DELIVERY', '交付验收', 5, 1, '竣工交付与验收'),
    (21, 'project_risk_level', '风险等级', 'LOW', '低风险', 1, 1, '风险可控'),
    (22, 'project_risk_level', '风险等级', 'MEDIUM', '中风险', 2, 1, '存在需关注事项'),
    (23, 'project_risk_level', '风险等级', 'HIGH', '高风险', 3, 1, '需要重点干预'),
    (31, 'project_type', '项目类型', 'GENERAL', '一般项目', 1, 1, '标准实施项目'),
    (32, 'project_type', '项目类型', 'TECHNICAL', '技术项目', 2, 1, '带技术集成属性的项目'),
    (33, 'project_type', '项目类型', 'MUNICIPAL', '市政工程', 3, 1, '市政基础设施类项目'),
    (34, 'project_type', '项目类型', 'PARK', '园林景观', 4, 1, '园林与景观建设项目'),
    (35, 'project_type', '项目类型', 'RENOVATION', '装饰装修', 5, 1, '装修改造类项目'),
    (36, 'project_type', '项目类型', 'OTHER', '其他', 6, 1, '其他类型项目'),
    (101, 'leave_type', '假期类型', 'ANNUAL', '年假', 1, 1, '员工年休假'),
    (102, 'leave_type', '假期类型', 'PERSONAL', '事假', 2, 1, '个人事务请假'),
    (103, 'leave_type', '假期类型', 'SICK', '病假', 3, 1, '病假审批'),
    (111, 'expense_type', '费用科目', 'TRAVEL', '差旅费', 1, 1, '差旅交通住宿等报销'),
    (112, 'expense_type', '费用科目', 'MEAL', '餐饮费', 2, 1, '业务接待或工作餐'),
    (113, 'expense_type', '费用科目', 'OFFICE', '办公费', 3, 1, '办公耗材与办公支出');

INSERT IGNORE INTO sys_option (id, type_code, type_name, item_value, item_label, sort, enabled, remark)
VALUES
    (10001, 'platform_config', '平台参数', 'system_name', 'Yara ERP', 1, 1, '全局系统名称');

INSERT IGNORE INTO scm_project (
    id, tenant_id, dept_id, name, short_name, code, location, customer_name, project_type, region, manager_id, status, stage, progress_percent,
    risk_level, overview, contract_amount, construction_unit, supervision_unit, builder_unit, start_date, planned_end_date, actual_end_date, safe_days, cover_image, deleted
)
VALUES
    (1001, 156203, 2, '南兴九年制学校（小学部）', '南兴小学', 'nxjnzxx001', '浙江省杭州市临平区示范路 88 号', '杭州信宇城市建设集团有限公司', 'GENERAL', '浙江省-杭州市-临平区', 1, 'ONGOING', 'CONSTRUCTION', 35, 'MEDIUM',
     '聚焦校园建设场景的进度协同、安全治理与成员分工闭环。', 5000000.00, '浙江中兴建设集团有限公司', '大学士工程管理有限公司', '杭州信宇城市建设集团有限公司', '2026-01-01', '2026-12-31', NULL, 126, '', 0),
    (1002, 284917, 4, '美丽花园建设项目2', '美丽花园2', 'KDX2', '江苏省苏州市工业园区星湖街 88 号', '中南建设集团有限公司', 'TECHNICAL', '江苏省-苏州市-工业园区', 3, 'ONGOING', 'FOUNDATION', 80, 'LOW',
     '华东区域重点项目，当前推进基础施工与材料协同。', 8600000.00, '华东建设集团施工总包', '华东监理有限公司', '中南建设集团有限公司', '2026-03-07', '2026-11-20', NULL, 98, '', 0),
    (1003, 731468, 6, '中南建设河湖文化广场建设项目', '河湖文化广场', '20260303001', '成都市高新区天府大道 1888 号', '中南建设集团有限公司', 'TECHNICAL', '四川省-成都市-高新区', 4, 'ONGOING', 'PLAN', 23, 'MEDIUM',
     '围绕办公区改造、施工计划与安全预控进行统筹推进。', 5200000.00, '西南建设工程有限公司', '蜀建监理有限公司', '中南建设集团有限公司', '2026-03-03', '2026-12-15', NULL, 14, '', 0);

INSERT IGNORE INTO scm_project_member (id, tenant_id, project_id, user_id, member_role, duty_desc, joined_on, mobile, sort, deleted)
VALUES
    (1, 156203, 1001, 1, '项目负责人', '统筹项目推进与跨部门协调', '2026-01-15', '13800000000', 1, 0),
    (2, 156203, 1001, 2, '安全负责人', '负责安全巡检闭环和问题督办', '2026-01-20', '13800000001', 2, 0),
    (3, 284917, 1002, 3, '项目经理', '现场施工组织与资源协调', '2026-02-10', '13800000002', 1, 0),
    (4, 731468, 1003, 4, '租户管理员', '项目筹备期协调与审批推进', '2026-04-02', '13800000003', 1, 0);

INSERT IGNORE INTO scm_project_progress (id, tenant_id, project_id, progress_date, progress_percent, stage, summary, risk_level, issue_count, created_by, created_by_name)
VALUES
    (1, 156203, 1001, '2026-02-05', 22, 'DESIGN', '完成方案深化与施工图复核，材料下单进入准备阶段。', 'LOW', 0, 1, '系统管理员'),
    (2, 156203, 1001, '2026-03-18', 46, 'CONSTRUCTION', '现场主体施工启动，完成首轮安全交底与设备进场。', 'LOW', 1, 2, '演示账号'),
    (3, 156203, 1001, '2026-04-10', 68, 'CONSTRUCTION', '本周完成塔吊验收与楼层样板段施工，待跟进两项整改。', 'MEDIUM', 2, 2, '演示账号'),
    (4, 284917, 1002, '2026-03-28', 42, 'FOUNDATION', '基础施工按计划推进，材料到场率达到 90%。', 'LOW', 0, 3, '华东项目经理'),
    (5, 731468, 1003, '2026-04-12', 15, 'PLAN', '完成项目启动会，正在梳理里程碑计划与关键审批。', 'MEDIUM', 1, 4, '西南管理员');

INSERT IGNORE INTO scm_project_log (id, tenant_id, project_id, action_type, action_label, content, operator_id, operator_name)
VALUES
    (1, 156203, 1001, 'PROJECT_CREATED', '创建项目', '初始化项目基础档案与责任人配置。', 1, '系统管理员'),
    (2, 156203, 1001, 'MEMBER_ADDED', '新增成员', '已将演示账号加入项目团队，角色为安全负责人。', 1, '系统管理员'),
    (3, 156203, 1001, 'PROGRESS_UPDATED', '更新进度', '项目进度更新至 68%，并同步两项待整改问题。', 2, '演示账号'),
    (4, 284917, 1002, 'PROJECT_CREATED', '创建项目', '已创建华东建设集团数字工地项目档案。', 3, '华东项目经理'),
    (5, 284917, 1002, 'PROGRESS_UPDATED', '更新进度', '基础施工完成率达到 42%，当前无新增风险。', 3, '华东项目经理'),
    (6, 731468, 1003, 'PROJECT_CREATED', '创建项目', '项目筹备启动，已同步年度目标与关键节点。', 4, '西南管理员'),
    (7, 731468, 1003, 'PROGRESS_UPDATED', '更新进度', '完成启动会和计划梳理，进入审批排期阶段。', 4, '西南管理员');

INSERT IGNORE INTO sys_package (
    id, code, name, package_type, price, duration_days, trial_package, description, sort, enabled,
    max_user_count, max_role_count, max_form_count, max_process_count, max_project_count,
    approval_center_enabled, project_enabled, operation_audit_enabled, three_member_separation_enabled, privilege_guard_enabled, crypto_mode
)
VALUES
    (1, 'TRIAL', '试用版', 'TRIAL', 0.00, 15, 1, '注册默认开通的试用套餐，适用于新企业体验闭环流程。', 1, 1, 20, 5, 10, 10, 10, 1, 1, 1, 1, 1, 'STANDARD'),
    (2, 'BASIC', '基础版', 'STANDARD', 1999.00, 365, 0, '适合中小型工地团队，覆盖项目、表单、流程和审批基础能力。', 2, 1, 200, 20, 50, 50, 100, 1, 1, 1, 1, 1, 'STANDARD'),
    (3, 'PRO', '专业版', 'STANDARD', 4999.00, 365, 0, '适合多项目并行企业，提供更高额度和完整安全治理能力。', 3, 1, 1000, 100, 300, 300, 500, 1, 1, 1, 1, 1, 'STANDARD'),
    (4, 'ENTERPRISE', '旗舰版', 'ENTERPRISE', 9999.00, 365, 0, '适合集团级租户，预留国密和高等级合规扩展。', 4, 1, 5000, 500, 1000, 1000, 3000, 1, 1, 1, 1, 1, 'GM');

INSERT IGNORE INTO sys_package_permission (id, package_id, feature_code, feature_name, enabled, quota_limit, remark)
VALUES
    (1, 1, 'PROJECT', '项目管理', 1, 10, '试用版开放项目模块'),
    (2, 1, 'FORM_ENGINE', '表单引擎', 1, 10, '试用版开放表单能力'),
    (3, 1, 'WORKFLOW_ENGINE', '流程引擎', 1, 10, '试用版开放流程能力'),
    (4, 1, 'APPROVAL_CENTER', '审批中心', 1, 10, '试用版开放审批中心'),
    (5, 1, 'PACKAGE_CENTER', '套餐中心', 1, NULL, '允许试用租户查看升级入口'),
    (6, 1, 'BILLING', '计费中心', 1, NULL, '允许试用租户自助下单'),
    (7, 1, 'OPERATION_AUDIT', '操作审计', 1, NULL, '保留审计能力'),
    (8, 1, 'PRIVILEGE_GUARD', '越权防护', 1, NULL, '保留越权防护'),
    (9, 1, 'THREE_MEMBER_SEPARATION', '三员分立', 1, NULL, '保留三员分立'),
    (21, 2, 'PROJECT', '项目管理', 1, 100, '基础版项目管理'),
    (22, 2, 'FORM_ENGINE', '表单引擎', 1, 50, '基础版表单引擎'),
    (23, 2, 'WORKFLOW_ENGINE', '流程引擎', 1, 50, '基础版流程引擎'),
    (24, 2, 'APPROVAL_CENTER', '审批中心', 1, 50, '基础版审批中心'),
    (25, 2, 'PACKAGE_CENTER', '套餐中心', 1, NULL, '基础版套餐中心'),
    (26, 2, 'BILLING', '计费中心', 1, NULL, '基础版计费中心'),
    (27, 2, 'OPERATION_AUDIT', '操作审计', 1, NULL, '基础版审计'),
    (28, 2, 'PRIVILEGE_GUARD', '越权防护', 1, NULL, '基础版越权防护'),
    (29, 2, 'THREE_MEMBER_SEPARATION', '三员分立', 1, NULL, '基础版三员分立'),
    (41, 3, 'PROJECT', '项目管理', 1, 500, '专业版项目管理'),
    (42, 3, 'FORM_ENGINE', '表单引擎', 1, 300, '专业版表单引擎'),
    (43, 3, 'WORKFLOW_ENGINE', '流程引擎', 1, 300, '专业版流程引擎'),
    (44, 3, 'APPROVAL_CENTER', '审批中心', 1, 300, '专业版审批中心'),
    (45, 3, 'PACKAGE_CENTER', '套餐中心', 1, NULL, '专业版套餐中心'),
    (46, 3, 'BILLING', '计费中心', 1, NULL, '专业版计费中心'),
    (47, 3, 'OPERATION_AUDIT', '操作审计', 1, NULL, '专业版审计'),
    (48, 3, 'PRIVILEGE_GUARD', '越权防护', 1, NULL, '专业版越权防护'),
    (49, 3, 'THREE_MEMBER_SEPARATION', '三员分立', 1, NULL, '专业版三员分立'),
    (61, 4, 'PROJECT', '项目管理', 1, 3000, '旗舰版项目管理'),
    (62, 4, 'FORM_ENGINE', '表单引擎', 1, 1000, '旗舰版表单引擎'),
    (63, 4, 'WORKFLOW_ENGINE', '流程引擎', 1, 1000, '旗舰版流程引擎'),
    (64, 4, 'APPROVAL_CENTER', '审批中心', 1, 1000, '旗舰版审批中心'),
    (65, 4, 'PACKAGE_CENTER', '套餐中心', 1, NULL, '旗舰版套餐中心'),
    (66, 4, 'BILLING', '计费中心', 1, NULL, '旗舰版计费中心'),
    (67, 4, 'OPERATION_AUDIT', '操作审计', 1, NULL, '旗舰版审计'),
    (68, 4, 'PRIVILEGE_GUARD', '越权防护', 1, NULL, '旗舰版越权防护'),
    (69, 4, 'THREE_MEMBER_SEPARATION', '三员分立', 1, NULL, '旗舰版三员分立');

UPDATE sys_tenant t
LEFT JOIN sys_package p ON p.code COLLATE utf8mb4_general_ci = t.package_code
SET t.current_package_id = COALESCE(t.current_package_id, p.id),
    t.package_name = COALESCE(NULLIF(t.package_name, ''), p.name),
    t.package_status = COALESCE(NULLIF(t.package_status, ''), 'ACTIVE'),
    t.max_user_count = CASE WHEN p.id IS NULL THEN t.max_user_count ELSE p.max_user_count END,
    t.max_role_count = CASE WHEN p.id IS NULL THEN t.max_role_count ELSE p.max_role_count END,
    t.max_form_count = CASE WHEN p.id IS NULL THEN t.max_form_count ELSE p.max_form_count END,
    t.max_process_count = CASE WHEN p.id IS NULL THEN t.max_process_count ELSE p.max_process_count END,
    t.max_project_count = CASE WHEN p.id IS NULL THEN t.max_project_count ELSE p.max_project_count END,
    t.approval_center_enabled = CASE WHEN p.id IS NULL THEN t.approval_center_enabled ELSE p.approval_center_enabled END,
    t.project_enabled = CASE WHEN p.id IS NULL THEN t.project_enabled ELSE p.project_enabled END,
    t.operation_audit_enabled = CASE WHEN p.id IS NULL THEN t.operation_audit_enabled ELSE p.operation_audit_enabled END,
    t.three_member_separation_enabled = CASE WHEN p.id IS NULL THEN t.three_member_separation_enabled ELSE p.three_member_separation_enabled END,
    t.privilege_guard_enabled = CASE WHEN p.id IS NULL THEN t.privilege_guard_enabled ELSE p.privilege_guard_enabled END,
    t.crypto_mode = CASE WHEN p.id IS NULL THEN t.crypto_mode ELSE p.crypto_mode END,
    t.expire_time = COALESCE(t.expire_time, DATE_ADD(NOW(), INTERVAL 365 DAY)),
    t.last_paid_time = COALESCE(t.last_paid_time, NOW())
WHERE t.id IN (1, 2, 3);

INSERT IGNORE INTO sys_menu (id, tenant_id, parent_id, name, menu_name, path, component, perms, type, menu_type, icon, sort, visible, enabled, deleted)
VALUES
    (14, 156203, 12, '套餐管理', '套餐管理', '/system/packages', 'system/PackageList', 'package:view', 1, 1, 'Tickets', 3, 1, 1, 0),
    (1401, 156203, 14, '新增套餐', '新增套餐', '', '', 'package:create', 2, 2, '', 1, 1, 1, 0),
    (1402, 156203, 14, '编辑套餐', '编辑套餐', '', '', 'package:update', 2, 2, '', 2, 1, 1, 0),
    (1403, 156203, 14, '套餐启停', '套餐启停', '', '', 'package:status', 2, 2, '', 3, 1, 1, 0),
    (1404, 156203, 14, '创建订单', '创建订单', '', '', 'billing:order:create', 2, 2, '', 4, 1, 1, 0),
    (1405, 156203, 14, '查看订单', '查看订单', '', '', 'billing:order:view', 2, 2, '', 5, 1, 1, 0),
    (1406, 156203, 14, '支付订单', '支付订单', '', '', 'billing:order:pay', 2, 2, '', 6, 1, 1, 0),
    (1407, 156203, 14, '申请发票', '申请发票', '', '', 'billing:invoice:create', 2, 2, '', 7, 1, 1, 0),
    (1408, 156203, 14, '查看发票', '查看发票', '', '', 'billing:invoice:view', 2, 2, '', 8, 1, 1, 0);

INSERT IGNORE INTO sys_role_menu (id, tenant_id, role_id, menu_id)
VALUES
    (1401, 156203, 1, 14),
    (1402, 156203, 1, 1401),
    (1403, 156203, 1, 1402),
    (1404, 156203, 1, 1403),
    (1405, 156203, 1, 1404),
    (1406, 156203, 1, 1405),
    (1407, 156203, 1, 1406),
    (1408, 156203, 1, 1407),
    (1409, 156203, 1, 1408),
    (1410, 731468, 4, 14),
    (1411, 731468, 4, 1404),
    (1412, 731468, 4, 1405),
    (1413, 731468, 4, 1406),
    (1414, 731468, 4, 1407),
    (1415, 731468, 4, 1408);

INSERT IGNORE INTO sys_payment_order (
    id, tenant_id, package_id, package_code, package_name, order_no, order_type, order_status, amount, duration_days,
    current_expire_time, target_expire_time, pay_channel, paid_time, external_trade_no, remark, create_by, create_by_name
)
VALUES
    (1, 156203, 2, 'BASIC', '基础版', 'PO202604160001', 'RENEW', 'PAID', 1999.00, 365,
     DATE_ADD(NOW(), INTERVAL -10 DAY), DATE_ADD(NOW(), INTERVAL 355 DAY), 'MOCK', NOW(), 'MOCKTRADE202604160001', '初始化续费订单示例', 1, '系统管理员');

INSERT IGNORE INTO sys_invoice_record (
    id, tenant_id, order_id, order_no, title, tax_no_encrypted, amount, email_encrypted, contact_name, status, remark, create_by, create_by_name
)
VALUES
    (1, 156203, 1, 'PO202604160001', '默认租户信息化服务费', 'MTIzNDU2Nzg5MDEyMzQ1', 1999.00, 'YWRtaW5AZXhhbXBsZS5jb20=', '系统管理员', 'APPLIED', '初始化发票示例', 1, '系统管理员');
