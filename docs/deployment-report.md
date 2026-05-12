# 套餐闭环上线说明

## 本次上线范围
1. 注册试用闭环
2. 套餐模板管理
3. 订单与模拟支付
4. 发票申请与敏感字段加密
5. 会话级套餐快照和升级提示
6. 表单/流程模块套餐能力拦截

## 部署步骤

### 后端
1. 导入 `backend/src/main/resources/schema.sql`
2. 导入 `backend/src/main/resources/data.sql`
3. 执行：

```bash
cd backend
mvn -q -DskipTests compile
mvn spring-boot:run
```

### 前端
1. 执行：

```bash
cd frontend
npm run build
```

2. 部署静态产物目录：
- `frontend/dist`

## 产物位置
- 后端运行代码：`backend/target/classes`
- 前端部署包：`frontend/dist`

## 上线检查项
1. `sys_package`、`sys_package_permission` 是否已生成并有初始化数据。
2. 平台管理员是否能看到“平台管理 / 套餐管理”菜单。
3. 租户管理员是否能进入套餐中心查看订单与发票。
4. `/api/system/session` 是否返回 `tenantPackage.featureCodes`。
5. 表单、流程、项目提交接口是否按套餐能力与额度正确拦截。

## 安全与合规说明
1. 套餐数据模板与租户数据继续分层，避免跨租户污染。
2. 发票敏感数据采用加密存储。
3. 操作审计、越权防护、三员分立能力保持兼容。
4. 真实支付渠道、小程序登录和国密增强接口均保留扩展位。
