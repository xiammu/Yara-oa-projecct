# 套餐闭环测试报告

## 测试日期
- 2026-04-16

## 已完成验证

### 编译验证
- 后端：`mvn -q -DskipTests compile` 通过
- 前端：`npm run build` 通过

### 数据库验证
- `sys_package` 已写入 4 条套餐模板
- `sys_package_permission` 已写入 36 条能力映射
- `sys_payment_order` 已写入 1 条示例订单
- `sys_invoice_record` 已写入 1 条示例发票
- `sys_tenant` 已同步 `current_package_id`、`package_status`、`expire_time`

### 运行验证
- 本地 Spring Boot 已重新启动，端口 `8080`
- `/api/system/session` 已返回新的 `tenantPackage` 快照字段：
  - `packageId`
  - `packageStatus`
  - `expireTime`
  - `featureCodes`
  - `daysLeft`
  - `alertMessage`

### 前端验证
- 新增套餐中心页面已打包成功
- 路由 `/system/packages` 已生效
- 租户管理页面已支持套餐模板联动和到期时间编辑
- 顶部升级提示组件已接入布局页

## 发现并处理的问题
1. 新增套餐/订单相关控制器存在 `List<LinkedHashMap>` 泛型编译错误，已修复。
2. 租户 SQL 未包含套餐闭环字段，已补齐。
3. `sys_package`、`sys_package_permission` 未加入租户插件忽略表，已修复。
4. 初始化数据执行时出现字符集比对报错，已通过显式 `COLLATE` 处理。

## 尚未做的自动化
- 真实支付渠道联调未接入，当前为模拟支付。
- 注册试用的短信链路仍为模拟验证码接口。
- 当前没有补专门的自动化测试类，本次以编译、建库、会话接口和页面打包为主。
