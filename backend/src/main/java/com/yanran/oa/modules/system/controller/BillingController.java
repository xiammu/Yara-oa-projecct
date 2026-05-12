package com.yanran.oa.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yanran.oa.common.security.AuditOperation;
import com.yanran.oa.common.security.RequirePermission;
import com.yanran.oa.common.security.SensitiveDataCrypto;
import com.yanran.oa.modules.project.service.ScmProjectService;
import com.yanran.oa.modules.system.entity.SysInvoiceRecord;
import com.yanran.oa.modules.system.entity.SysPackage;
import com.yanran.oa.modules.system.entity.SysPaymentOrder;
import com.yanran.oa.modules.system.entity.SysRole;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.entity.SysUser;
import com.yanran.oa.modules.system.service.SysInvoiceRecordService;
import com.yanran.oa.modules.system.service.SysPackageService;
import com.yanran.oa.modules.system.service.SysPaymentOrderService;
import com.yanran.oa.modules.system.service.SysRoleService;
import com.yanran.oa.modules.system.service.SysTenantService;
import com.yanran.oa.modules.system.service.SysUserService;
import com.yanran.oa.modules.system.support.AccessControlService;
import com.yanran.oa.modules.system.support.TenantIdentityService;
import com.yanran.oa.modules.system.support.TenantSubscriptionService;
import com.yanran.oa.modules.workflow.service.WfFormDefinitionService;
import com.yanran.oa.modules.workflow.service.WfProcessDefinitionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@RestController
@Validated
public class BillingController {
    private final SysPaymentOrderService paymentOrderService;
    private final SysInvoiceRecordService invoiceRecordService;
    private final SysPackageService packageService;
    private final SysTenantService tenantService;
    private final SysUserService userService;
    private final SysRoleService roleService;
    private final WfFormDefinitionService formDefinitionService;
    private final WfProcessDefinitionService processDefinitionService;
    private final ScmProjectService projectService;
    private final AccessControlService accessControlService;
    private final TenantSubscriptionService tenantSubscriptionService;
    private final TenantIdentityService tenantIdentityService;

    public BillingController(
            SysPaymentOrderService paymentOrderService,
            SysInvoiceRecordService invoiceRecordService,
            SysPackageService packageService,
            SysTenantService tenantService,
            SysUserService userService,
            SysRoleService roleService,
            WfFormDefinitionService formDefinitionService,
            WfProcessDefinitionService processDefinitionService,
            ScmProjectService projectService,
            AccessControlService accessControlService,
            TenantSubscriptionService tenantSubscriptionService,
            TenantIdentityService tenantIdentityService
    ) {
        this.paymentOrderService = paymentOrderService;
        this.invoiceRecordService = invoiceRecordService;
        this.packageService = packageService;
        this.tenantService = tenantService;
        this.userService = userService;
        this.roleService = roleService;
        this.formDefinitionService = formDefinitionService;
        this.processDefinitionService = processDefinitionService;
        this.projectService = projectService;
        this.accessControlService = accessControlService;
        this.tenantSubscriptionService = tenantSubscriptionService;
        this.tenantIdentityService = tenantIdentityService;
    }

    @PostMapping("/api/billing/orders/preview")
    @RequirePermission(value = {"billing:order:create", "package:view"}, any = true, message = "无权预览订购额度")
    public Map<String, Object> previewOrder(@Valid @RequestBody OrderPreviewReq req) {
        Long tenantId = resolveTenantId(req.tenantId());
        if (tenantId == null) {
            return fail("租户不存在或已停用");
        }
        if (!accessControlService.canManageTenant(tenantId)) {
            return fail("当前租户不可订购");
        }
        SysTenant tenant = tenantIdentityService.tenantByExternalId(tenantId);
        if (tenant == null || !Boolean.TRUE.equals(tenant.getEnabled())) {
            return fail("租户不存在或已停用");
        }
        SysPackage pkg = packageService.getById(req.packageId());
        if (pkg == null || !Boolean.TRUE.equals(pkg.getEnabled())) {
            return fail("套餐不存在或已停用");
        }
        int durationDays = req.durationDays() == null || req.durationDays() <= 0 ? number(pkg.getDurationDays(), 0) : req.durationDays();
        LocalDateTime targetExpireTime = tenantSubscriptionService.resolveExpireTime(pkg, durationDays, tenant.getExpireTime());
        return ok(Map.of(
                "tenantId", tenantId,
                "package", packageSummary(pkg),
                "currentSubscription", tenantSubscriptionService.subscriptionSnapshot(tenantId),
                "targetExpireTime", TenantSubscriptionService.format(targetExpireTime),
                "usage", quotaUsage(tenantId, pkg),
                "orderAmount", calculateAmount(pkg, durationDays)
        ));
    }

    @PostMapping("/api/billing/orders")
    @Transactional
    @RequirePermission(value = {"billing:order:create"}, message = "无权创建订购订单")
    @AuditOperation(module = "billing", action = "create-order", name = "创建套餐订单", bizType = "PAYMENT_ORDER", permission = "billing:order:create")
    public Map<String, Object> createOrder(@Valid @RequestBody OrderCreateReq req) {
        Long tenantId = resolveTenantId(req.tenantId());
        if (tenantId == null) {
            return fail("租户不存在或已停用");
        }
        if (!accessControlService.canManageTenant(tenantId)) {
            return fail("当前租户不可订购");
        }
        SysTenant tenant = tenantIdentityService.tenantByExternalId(tenantId);
        if (tenant == null || !Boolean.TRUE.equals(tenant.getEnabled())) {
            return fail("租户不存在或已停用");
        }
        SysPackage pkg = packageService.getById(req.packageId());
        if (pkg == null || !Boolean.TRUE.equals(pkg.getEnabled())) {
            return fail("套餐不存在或已停用");
        }
        int durationDays = req.durationDays() == null || req.durationDays() <= 0 ? number(pkg.getDurationDays(), 0) : req.durationDays();
        LocalDateTime targetExpireTime = tenantSubscriptionService.resolveExpireTime(pkg, durationDays, tenant.getExpireTime());
        SysPaymentOrder order = new SysPaymentOrder();
        order.setTenantId(tenantId);
        order.setPackageId(pkg.getId());
        order.setPackageCode(pkg.getCode());
        order.setPackageName(pkg.getName());
        order.setOrderNo("PO" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        order.setOrderType(req.orderType().trim().toUpperCase());
        order.setOrderStatus("PENDING");
        order.setAmount(calculateAmount(pkg, durationDays));
        order.setDurationDays(durationDays);
        order.setCurrentExpireTime(tenant.getExpireTime());
        order.setTargetExpireTime(targetExpireTime);
        order.setPayChannel(req.payChannel().trim().toUpperCase());
        order.setRemark(trimToNull(req.remark()));
        Optional<SysUser> operator = accessControlService.currentUser();
        order.setCreateBy(operator.map(SysUser::getId).orElse(0L));
        order.setCreateByName(operator.map(this::displayName).orElse("系统"));
        if (!paymentOrderService.save(order)) {
            return fail("订单创建失败");
        }
        return ok(Map.of(
                "id", order.getId(),
                "orderNo", order.getOrderNo(),
                "amount", order.getAmount(),
                "targetExpireTime", TenantSubscriptionService.format(targetExpireTime),
                "mockPayToken", "MOCK-" + order.getOrderNo()
        ));
    }

    @PostMapping("/api/billing/orders/{id}/mock-pay")
    @Transactional
    @RequirePermission(value = {"billing:order:pay"}, message = "无权执行支付确认")
    @AuditOperation(module = "billing", action = "mock-pay", name = "模拟支付套餐订单", bizType = "PAYMENT_ORDER", permission = "billing:order:pay")
    public Map<String, Object> mockPay(@PathVariable Long id, @Valid @RequestBody MockPayReq req) {
        SysPaymentOrder order = paymentOrderService.getById(id);
        if (order == null) {
            return fail("订单不存在");
        }
        if (!accessControlService.canManageTenant(order.getTenantId())) {
            return fail("当前订单不可操作");
        }
        if (!"PENDING".equalsIgnoreCase(order.getOrderStatus())) {
            return fail("订单状态不可支付");
        }
        SysTenant tenant = tenantIdentityService.tenantByExternalId(order.getTenantId());
        SysPackage pkg = packageService.getById(order.getPackageId());
        if (tenant == null || pkg == null) {
            return fail("租户或套餐不存在");
        }
        order.setOrderStatus("PAID");
        order.setPaidTime(LocalDateTime.now());
        order.setExternalTradeNo("MOCKTRADE-" + UUID.randomUUID().toString().replace("-", "").substring(0, 18).toUpperCase());
        order.setRemark(trimToNull(req.remark()));
        paymentOrderService.updateById(order);

        tenantSubscriptionService.applyPackageToTenant(tenant, pkg, order.getTargetExpireTime(), "ACTIVE");
        tenantService.updateById(tenant);
        return ok(Map.of(
                "orderId", order.getId(),
                "tenantId", tenant.getTenantId(),
                "packageCode", tenant.getPackageCode(),
                "expireTime", TenantSubscriptionService.format(tenant.getExpireTime())
        ));
    }

    @GetMapping("/api/billing/orders")
    @RequirePermission(value = {"billing:order:view", "package:view"}, any = true, message = "无权查看订单列表")
    public Map<String, Object> orders(@RequestParam(required = false) Long tenantId) {
        Long targetTenantId = accessControlService.canManageAllTenants() && tenantId != null
                ? tenantId
                : currentTenantId();
        if (targetTenantId == null) {
            return fail("租户不存在或已停用");
        }
        if (!accessControlService.canManageTenant(targetTenantId) && !accessControlService.canManageAllTenants()) {
            return fail("当前租户不可查看订单");
        }
        List<Map<String, Object>> list = paymentOrderService.list(new LambdaQueryWrapper<SysPaymentOrder>()
                        .eq(SysPaymentOrder::getTenantId, targetTenantId)
                        .orderByDesc(SysPaymentOrder::getCreateTime)
                        .orderByDesc(SysPaymentOrder::getId))
                .stream()
                .<Map<String, Object>>map(item -> {
                    LinkedHashMap<String, Object> row = new LinkedHashMap<>();
                    row.put("id", item.getId());
                    row.put("tenantId", item.getTenantId());
                    row.put("orderNo", item.getOrderNo());
                    row.put("packageCode", item.getPackageCode());
                    row.put("packageName", item.getPackageName());
                    row.put("orderType", item.getOrderType());
                    row.put("orderStatus", item.getOrderStatus());
                    row.put("amount", item.getAmount());
                    row.put("durationDays", item.getDurationDays() == null ? 0 : item.getDurationDays());
                    row.put("payChannel", safe(item.getPayChannel()));
                    row.put("paidTime", TenantSubscriptionService.format(item.getPaidTime()));
                    row.put("targetExpireTime", TenantSubscriptionService.format(item.getTargetExpireTime()));
                    row.put("remark", safe(item.getRemark()));
                    row.put("createTime", item.getCreateTime());
                    return row;
                })
                .toList();
        return ok(Map.of("list", list));
    }

    @PostMapping("/api/billing/invoices")
    @Transactional
    @RequirePermission(value = {"billing:invoice:create"}, message = "无权申请开票")
    @AuditOperation(module = "billing", action = "create-invoice", name = "申请发票", bizType = "INVOICE", permission = "billing:invoice:create")
    public Map<String, Object> createInvoice(@Valid @RequestBody InvoiceReq req) {
        SysPaymentOrder order = paymentOrderService.getById(req.orderId());
        if (order == null) {
            return fail("订单不存在");
        }
        if (!accessControlService.canManageTenant(order.getTenantId())) {
            return fail("当前订单不可开票");
        }
        if (!"PAID".equalsIgnoreCase(order.getOrderStatus())) {
            return fail("仅已支付订单可申请开票");
        }
        SysInvoiceRecord exists = invoiceRecordService.getOne(new LambdaQueryWrapper<SysInvoiceRecord>()
                .eq(SysInvoiceRecord::getOrderId, req.orderId())
                .last("limit 1"));
        if (exists != null) {
            return fail("该订单已申请发票");
        }
        Optional<SysUser> operator = accessControlService.currentUser();
        SysInvoiceRecord record = new SysInvoiceRecord();
        record.setTenantId(order.getTenantId());
        record.setOrderId(order.getId());
        record.setOrderNo(order.getOrderNo());
        record.setTitle(req.title().trim());
        record.setTaxNoEncrypted(SensitiveDataCrypto.encrypt(req.taxNo().trim()));
        record.setAmount(order.getAmount());
        record.setEmailEncrypted(SensitiveDataCrypto.encrypt(req.email().trim()));
        record.setContactName(req.contactName().trim());
        record.setStatus("APPLIED");
        record.setRemark(trimToNull(req.remark()));
        record.setCreateBy(operator.map(SysUser::getId).orElse(0L));
        record.setCreateByName(operator.map(this::displayName).orElse("系统"));
        if (!invoiceRecordService.save(record)) {
            return fail("发票申请失败");
        }
        return ok(Map.of("id", record.getId()));
    }

    @GetMapping("/api/billing/invoices")
    @RequirePermission(value = {"billing:invoice:view", "package:view"}, any = true, message = "无权查看发票")
    public Map<String, Object> invoices(@RequestParam(required = false) Long tenantId) {
        Long targetTenantId = accessControlService.canManageAllTenants() && tenantId != null
                ? tenantId
                : currentTenantId();
        if (targetTenantId == null) {
            return fail("租户不存在或已停用");
        }
        if (!accessControlService.canManageTenant(targetTenantId) && !accessControlService.canManageAllTenants()) {
            return fail("当前租户不可查看发票");
        }
        List<Map<String, Object>> list = invoiceRecordService.list(new LambdaQueryWrapper<SysInvoiceRecord>()
                        .eq(SysInvoiceRecord::getTenantId, targetTenantId)
                        .orderByDesc(SysInvoiceRecord::getCreateTime)
                        .orderByDesc(SysInvoiceRecord::getId))
                .stream()
                .<Map<String, Object>>map(item -> {
                    LinkedHashMap<String, Object> row = new LinkedHashMap<>();
                    row.put("id", item.getId());
                    row.put("tenantId", item.getTenantId());
                    row.put("orderId", item.getOrderId());
                    row.put("orderNo", item.getOrderNo());
                    row.put("title", item.getTitle());
                    row.put("taxNo", maskTaxNo(SensitiveDataCrypto.decrypt(item.getTaxNoEncrypted())));
                    row.put("email", maskEmail(SensitiveDataCrypto.decrypt(item.getEmailEncrypted())));
                    row.put("contactName", safe(item.getContactName()));
                    row.put("amount", item.getAmount());
                    row.put("status", safe(item.getStatus()));
                    row.put("remark", safe(item.getRemark()));
                    row.put("createTime", item.getCreateTime());
                    return row;
                })
                .toList();
        return ok(Map.of("list", list));
    }

    private Map<String, Object> quotaUsage(Long tenantId, SysPackage pkg) {
        return Map.of(
                "user", quotaRow(userService.count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getTenantId, tenantId)), pkg.getMaxUserCount()),
                "role", quotaRow(roleService.count(new LambdaQueryWrapper<SysRole>().eq(SysRole::getTenantId, tenantId)), pkg.getMaxRoleCount()),
                "form", quotaRow(formDefinitionService.count(new LambdaQueryWrapper<com.yanran.oa.modules.workflow.entity.WfFormDefinition>().eq(com.yanran.oa.modules.workflow.entity.WfFormDefinition::getTenantId, tenantId)), pkg.getMaxFormCount()),
                "process", quotaRow(processDefinitionService.count(new LambdaQueryWrapper<com.yanran.oa.modules.workflow.entity.WfProcessDefinition>().eq(com.yanran.oa.modules.workflow.entity.WfProcessDefinition::getTenantId, tenantId)), pkg.getMaxProcessCount()),
                "project", quotaRow(projectService.count(new LambdaQueryWrapper<com.yanran.oa.modules.project.entity.ScmProject>().eq(com.yanran.oa.modules.project.entity.ScmProject::getTenantId, tenantId)), pkg.getMaxProjectCount())
        );
    }

    private Map<String, Object> quotaRow(long current, Integer limit) {
        return Map.of(
                "current", current,
                "limit", number(limit, 0),
                "ok", number(limit, 0) <= 0 || current <= number(limit, 0)
        );
    }

    private Map<String, Object> packageSummary(SysPackage pkg) {
        return Map.of(
                "id", pkg.getId(),
                "code", safe(pkg.getCode()),
                "name", safe(pkg.getName()),
                "price", pkg.getPrice() == null ? BigDecimal.ZERO : pkg.getPrice(),
                "durationDays", number(pkg.getDurationDays(), 0),
                "packageType", safe(pkg.getPackageType()),
                "featureCodes", tenantSubscriptionService.packageFeatureRows(pkg.getId()).stream().map(item -> String.valueOf(item.get("featureCode"))).toList()
        );
    }

    private BigDecimal calculateAmount(SysPackage pkg, int durationDays) {
        BigDecimal base = pkg.getPrice() == null ? BigDecimal.ZERO : pkg.getPrice();
        int baseDays = number(pkg.getDurationDays(), 0);
        if (baseDays <= 0 || durationDays <= 0 || durationDays == baseDays) {
            return base;
        }
        return base.multiply(BigDecimal.valueOf(durationDays))
                .divide(BigDecimal.valueOf(baseDays), 2, RoundingMode.HALF_UP);
    }

    private Long resolveTenantId(Long externalTenantId) {
        if (externalTenantId == null) {
            return currentTenantId();
        }
        return tenantIdentityService.normalizeTenantIdentifier(externalTenantId);
    }

    private Long currentTenantId() {
        return accessControlService.currentUser().map(SysUser::getTenantId).orElse(AccessControlService.DEFAULT_PLATFORM_TENANT_ID);
    }

    private String displayName(SysUser user) {
        String realName = safe(user.getRealName());
        return realName.isBlank() ? safe(user.getUsername()) : realName;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private int number(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private String maskTaxNo(String value) {
        if (value == null || value.length() <= 6) {
            return value == null ? "" : value;
        }
        return value.substring(0, 3) + "******" + value.substring(value.length() - 3);
    }

    private String maskEmail(String value) {
        if (value == null || value.isBlank() || !value.contains("@")) {
            return value == null ? "" : value;
        }
        String[] parts = value.split("@", 2);
        String prefix = parts[0];
        if (prefix.length() <= 2) {
            return prefix.charAt(0) + "***@" + parts[1];
        }
        return prefix.substring(0, 2) + "***@" + parts[1];
    }

    private Map<String, Object> ok(Map<String, Object> data) {
        return Map.of("code", 200, "msg", "ok", "data", data);
    }

    private Map<String, Object> fail(String msg) {
        return Map.of("code", 400, "msg", msg, "data", Map.of());
    }

    public record OrderPreviewReq(
            Long tenantId,
            @NotNull Long packageId,
            Integer durationDays
    ) {
    }

    public record OrderCreateReq(
            Long tenantId,
            @NotNull Long packageId,
            Integer durationDays,
            @NotBlank String orderType,
            @NotBlank String payChannel,
            String remark
    ) {
    }

    public record MockPayReq(
            String remark
    ) {
    }

    public record InvoiceReq(
            @NotNull Long orderId,
            @NotBlank @Size(max = 120) String title,
            @NotBlank @Size(max = 64) String taxNo,
            @NotBlank @Pattern(regexp = "^.+@.+\\..+$", message = "邮箱格式不正确") String email,
            @NotBlank @Size(max = 64) String contactName,
            String remark
    ) {
    }
}
