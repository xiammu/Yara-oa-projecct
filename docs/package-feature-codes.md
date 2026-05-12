# 套餐与闭环功能码清单

## 说明
本次扩展统一使用“模块功能码 + 关键接口功能码”方式管理套餐能力、注册试用、计费支付和后台管控。套餐表 `sys_package_permission` 中保存的是模块级能力开关，接口清单则用于平台侧对照、审计和后续付费扩展。

## 模块级能力

| 功能码 | 模块 | 说明 |
| --- | --- | --- |
| `PROJECT` | 项目管理 | 项目列表、详情、成员、日志等 |
| `FORM_ENGINE` | 表单引擎 | 动态表单设计、渲染、记录 |
| `WORKFLOW_ENGINE` | 流程引擎 | 流程设计、流程模板、任务处理 |
| `APPROVAL_CENTER` | 审批中心 | 发起审批、审批中心配置、审批详情 |
| `PACKAGE_CENTER` | 套餐中心 | 套餐页、升级入口、套餐视图 |
| `BILLING` | 计费中心 | 订单、支付、发票 |
| `OPERATION_AUDIT` | 安全治理 | 操作日志、审计追溯 |
| `PRIVILEGE_GUARD` | 安全治理 | 越权防护、接口拦截 |
| `THREE_MEMBER_SEPARATION` | 安全治理 | 三员分立相关能力 |

## 接口级能力

| 功能码 | 模块 | 方法 | 接口 | 说明 |
| --- | --- | --- | --- | --- |
| `AUTH_REGISTER_TRIAL` | 认证中心 | `POST` | `/api/auth/register` | 注册试用并自动创建租户 |
| `AUTH_SMS_SEND` | 认证中心 | `POST` | `/api/auth/sms/send` | 发送短信验证码 |
| `PROJECT_CREATE` | 项目管理 | `POST` | `/api/projects` | 创建项目 |
| `PROJECT_UPDATE` | 项目管理 | `PUT` | `/api/projects/{id}` | 编辑项目 |
| `FORM_CREATE` | 表单引擎 | `POST` | `/api/forms` | 创建表单 |
| `FORM_UPDATE` | 表单引擎 | `PUT` | `/api/forms/{id}` | 编辑表单 |
| `PROCESS_CREATE` | 流程引擎 | `POST` | `/api/processes` | 创建流程 |
| `PROCESS_UPDATE` | 流程引擎 | `PUT` | `/api/processes/{id}` | 编辑流程 |
| `PROCESS_START` | 审批中心 | `POST` | `/api/processes/{id}/start` | 发起审批 |
| `PROCESS_APPROVE` | 审批中心 | `PUT` | `/api/workflow/tasks/{id}/approve` | 审批通过 |
| `PROCESS_REJECT` | 审批中心 | `PUT` | `/api/workflow/tasks/{id}/reject` | 审批驳回 |
| `TENANT_MANAGE` | 平台管理 | `GET` | `/api/system/tenants` | 租户管理 |
| `MENU_MANAGE` | 平台管理 | `GET` | `/api/system/menus` | 菜单管理 |
| `USER_MANAGE` | 系统管理 | `GET` | `/api/system/users` | 用户管理 |
| `ROLE_MANAGE` | 系统管理 | `GET` | `/api/system/roles` | 角色管理 |
| `PACKAGE_CREATE` | 套餐中心 | `POST` | `/api/system/packages` | 创建套餐模板 |
| `PACKAGE_UPDATE` | 套餐中心 | `PUT` | `/api/system/packages/{id}` | 编辑套餐模板 |
| `PACKAGE_STATUS` | 套餐中心 | `PUT` | `/api/system/packages/{id}/status` | 启停套餐 |
| `BILLING_ORDER_PREVIEW` | 计费中心 | `POST` | `/api/billing/orders/preview` | 额度预览 |
| `BILLING_ORDER_CREATE` | 计费中心 | `POST` | `/api/billing/orders` | 创建订单 |
| `BILLING_ORDER_PAY` | 计费中心 | `POST` | `/api/billing/orders/{id}/mock-pay` | 模拟支付 |
| `BILLING_INVOICE_APPLY` | 计费中心 | `POST` | `/api/billing/invoices` | 申请发票 |

## 菜单/按钮权限键

| 权限键 | 说明 |
| --- | --- |
| `package:view` | 进入套餐中心 |
| `package:create` | 新增套餐 |
| `package:update` | 编辑套餐 |
| `package:status` | 启停套餐 |
| `billing:order:create` | 创建订单 |
| `billing:order:view` | 查看订单 |
| `billing:order:pay` | 模拟支付 |
| `billing:invoice:create` | 申请发票 |
| `billing:invoice:view` | 查看发票 |

## 套餐权限同步规则
1. `sys_package_permission` 保存平台标准套餐能力。
2. 订单支付完成后，`TenantSubscriptionService` 会把套餐能力、额度和安全配置同步下沉到 `sys_tenant`。
3. `AccessControlService` 优先读取租户同步后的快照，再补充校验功能码、额度、到期状态。
