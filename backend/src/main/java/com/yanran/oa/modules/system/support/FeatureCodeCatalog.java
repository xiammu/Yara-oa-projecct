package com.yanran.oa.modules.system.support;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public final class FeatureCodeCatalog {
    public static final String FEATURE_PROJECT = "PROJECT";
    public static final String FEATURE_FORM_ENGINE = "FORM_ENGINE";
    public static final String FEATURE_WORKFLOW_ENGINE = "WORKFLOW_ENGINE";
    public static final String FEATURE_APPROVAL_CENTER = "APPROVAL_CENTER";
    public static final String FEATURE_PACKAGE_CENTER = "PACKAGE_CENTER";
    public static final String FEATURE_BILLING = "BILLING";
    public static final String FEATURE_OPERATION_AUDIT = "OPERATION_AUDIT";
    public static final String FEATURE_PRIVILEGE_GUARD = "PRIVILEGE_GUARD";
    public static final String FEATURE_THREE_MEMBER_SEPARATION = "THREE_MEMBER_SEPARATION";

    public record FeatureCodeItem(
            String code,
            String module,
            String endpoint,
            String method,
            String description
    ) {
    }

    private static final List<FeatureCodeItem> ITEMS = List.of(
            new FeatureCodeItem("AUTH_REGISTER_TRIAL", "认证中心", "/api/auth/register", "POST", "注册试用并创建租户"),
            new FeatureCodeItem("AUTH_SMS_SEND", "认证中心", "/api/auth/sms/send", "POST", "发送短信验证码"),
            new FeatureCodeItem(FEATURE_PROJECT, "项目管理", "/api/projects", "MODULE", "项目模块访问"),
            new FeatureCodeItem("PROJECT_CREATE", "项目管理", "/api/projects", "POST", "创建项目"),
            new FeatureCodeItem("PROJECT_UPDATE", "项目管理", "/api/projects/{id}", "PUT", "编辑项目"),
            new FeatureCodeItem(FEATURE_FORM_ENGINE, "表单引擎", "/api/forms", "MODULE", "表单引擎访问"),
            new FeatureCodeItem("FORM_CREATE", "表单引擎", "/api/forms", "POST", "创建表单"),
            new FeatureCodeItem("FORM_UPDATE", "表单引擎", "/api/forms/{id}", "PUT", "编辑表单"),
            new FeatureCodeItem(FEATURE_WORKFLOW_ENGINE, "流程引擎", "/api/processes", "MODULE", "流程设计与任务模块"),
            new FeatureCodeItem("PROCESS_CREATE", "流程引擎", "/api/processes", "POST", "创建流程"),
            new FeatureCodeItem("PROCESS_UPDATE", "流程引擎", "/api/processes/{id}", "PUT", "编辑流程"),
            new FeatureCodeItem(FEATURE_APPROVAL_CENTER, "审批中心", "/api/approvals/catalog", "MODULE", "审批中心访问"),
            new FeatureCodeItem("PROCESS_START", "审批中心", "/api/processes/{id}/start", "POST", "发起审批"),
            new FeatureCodeItem("PROCESS_APPROVE", "审批中心", "/api/workflow/tasks/{id}/approve", "PUT", "审批通过"),
            new FeatureCodeItem("PROCESS_REJECT", "审批中心", "/api/workflow/tasks/{id}/reject", "PUT", "审批驳回"),
            new FeatureCodeItem("TENANT_MANAGE", "平台管理", "/api/system/tenants", "GET", "租户管理"),
            new FeatureCodeItem("MENU_MANAGE", "平台管理", "/api/system/menus", "GET", "菜单管理"),
            new FeatureCodeItem("USER_MANAGE", "系统管理", "/api/system/users", "GET", "用户管理"),
            new FeatureCodeItem("ROLE_MANAGE", "系统管理", "/api/system/roles", "GET", "角色管理"),
            new FeatureCodeItem(FEATURE_PACKAGE_CENTER, "套餐中心", "/api/system/packages", "MODULE", "套餐中心访问"),
            new FeatureCodeItem("PACKAGE_CREATE", "套餐中心", "/api/system/packages", "POST", "创建套餐"),
            new FeatureCodeItem("PACKAGE_UPDATE", "套餐中心", "/api/system/packages/{id}", "PUT", "编辑套餐"),
            new FeatureCodeItem("PACKAGE_STATUS", "套餐中心", "/api/system/packages/{id}/status", "PUT", "变更套餐状态"),
            new FeatureCodeItem(FEATURE_BILLING, "计费中心", "/api/billing/orders", "MODULE", "订购与续费中心"),
            new FeatureCodeItem("BILLING_ORDER_PREVIEW", "计费中心", "/api/billing/orders/preview", "POST", "下单前额度预览"),
            new FeatureCodeItem("BILLING_ORDER_CREATE", "计费中心", "/api/billing/orders", "POST", "创建升级续费订单"),
            new FeatureCodeItem("BILLING_ORDER_PAY", "计费中心", "/api/billing/orders/{id}/mock-pay", "POST", "模拟支付并生效套餐"),
            new FeatureCodeItem("BILLING_INVOICE_APPLY", "计费中心", "/api/billing/invoices", "POST", "申请开票"),
            new FeatureCodeItem(FEATURE_OPERATION_AUDIT, "安全治理", "/api/system/audit/logs", "MODULE", "操作审计"),
            new FeatureCodeItem(FEATURE_PRIVILEGE_GUARD, "安全治理", "/api/system/session", "MODULE", "越权防护"),
            new FeatureCodeItem(FEATURE_THREE_MEMBER_SEPARATION, "安全治理", "/api/system/roles", "MODULE", "三员分立")
    );

    private FeatureCodeCatalog() {
    }

    public static List<FeatureCodeItem> items() {
        return ITEMS;
    }

    public static Set<String> codes() {
        return ITEMS.stream().map(FeatureCodeItem::code).collect(Collectors.toUnmodifiableSet());
    }
}
