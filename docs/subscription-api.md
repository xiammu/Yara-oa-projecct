# 套餐闭环接口说明

## 1. 注册试用

### 发送短信验证码
- `POST /api/auth/sms/send`
- 请求体示例：

```json
{
  "mobile": "13900009999",
  "bizType": "REGISTER"
}
```

### 手机号注册并创建企业
- `POST /api/auth/register`
- 行为：
  - 校验验证码
  - 创建租户
  - 自动绑定试用套餐
  - 创建默认部门、租户管理员账号

## 2. 套餐中心

### 查询套餐列表
- `GET /api/system/packages`
- 返回：
  - `platformAdmin`
  - `currentSubscription`
  - `list`

### 查询功能码清单
- `GET /api/system/feature-codes`

### 新增套餐
- `POST /api/system/packages`

### 编辑套餐
- `PUT /api/system/packages/{id}`

### 启停套餐
- `PUT /api/system/packages/{id}/status`

## 3. 订单与支付

### 额度预览
- `POST /api/billing/orders/preview`
- 请求体：

```json
{
  "tenantId": 1,
  "packageId": 3,
  "durationDays": 365
}
```

### 创建订单
- `POST /api/billing/orders`
- 请求体：

```json
{
  "tenantId": 1,
  "packageId": 3,
  "durationDays": 365,
  "orderType": "UPGRADE",
  "payChannel": "MOCK",
  "remark": "升级专业版"
}
```

### 模拟支付
- `POST /api/billing/orders/{id}/mock-pay`
- 行为：
  - 修改订单状态为 `PAID`
  - 生成模拟交易号
  - 同步套餐配置到 `sys_tenant`

### 查询订单
- `GET /api/billing/orders`

## 4. 发票

### 申请发票
- `POST /api/billing/invoices`

### 查询发票
- `GET /api/billing/invoices`

## 5. 与现有模块联动
1. 表单接口统一增加 `FORM_ENGINE` 套餐能力校验。
2. 流程接口统一增加 `WORKFLOW_ENGINE` 套餐能力校验。
3. 项目、审批、数据权限、字段权限继续沿用既有多租户体系。
4. 会话接口 `/api/system/session` 已返回 `tenantPackage` 快照，前端可直接渲染升级提示和功能可用态。
