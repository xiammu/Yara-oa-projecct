# 套餐闭环数据库说明

## 1. 租户表扩展

表：`sys_tenant`

新增字段：
- `current_package_id`：当前绑定套餐模板 ID
- `package_status`：订阅状态，支持 `ACTIVE`、`TRIAL_ACTIVE`、`EXPIRED`、`INACTIVE`
- `trial_start_time`：试用开始时间
- `trial_end_time`：试用结束时间
- `expire_time`：订阅到期时间
- `last_paid_time`：最近一次付费生效时间

说明：
- 继续保留原有 `package_code`、`package_name`、额度字段，保障旧模块兼容。
- 支付成功后，将套餐模板额度同步到租户表，避免旧逻辑失效。

## 2. 新增表

### `sys_package`
- 用途：平台套餐模板主表
- 关键字段：
  - `code`
  - `name`
  - `package_type`
  - `price`
  - `duration_days`
  - `trial_package`
  - 各模块额度与安全开关

### `sys_package_permission`
- 用途：套餐和功能码的映射表
- 关键字段：
  - `package_id`
  - `feature_code`
  - `feature_name`
  - `enabled`
  - `quota_limit`

### `sys_payment_order`
- 用途：升级、续费订单
- 关键字段：
  - `tenant_id`
  - `package_id`
  - `order_no`
  - `order_type`
  - `order_status`
  - `amount`
  - `target_expire_time`

### `sys_invoice_record`
- 用途：开票记录
- 关键字段：
  - `tenant_id`
  - `order_id`
  - `title`
  - `tax_no_encrypted`
  - `email_encrypted`
  - `status`

## 3. 初始化数据
已在 `data.sql` 中补充：
- 4 套标准套餐：`TRIAL`、`BASIC`、`PRO`、`ENTERPRISE`
- 36 条套餐功能权限映射
- 套餐中心菜单与按钮权限
- 1 条示例订单
- 1 条示例发票

## 4. 多租户与合规
1. `sys_package`、`sys_package_permission` 被加入租户插件忽略表，作为平台全局标准模板。
2. `sys_payment_order`、`sys_invoice_record` 仍按 `tenant_id` 自动隔离。
3. 发票税号与邮箱采用 `SensitiveDataCrypto` 加密存储。
4. 套餐到期后，除审计、越权防护、三员分立外，其余业务模块统一禁止继续提交。
