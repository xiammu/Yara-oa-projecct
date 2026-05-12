package com.yanran.oa.common.security;

import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.system.entity.SysOperationLog;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.entity.SysUser;
import com.yanran.oa.modules.system.service.SysOperationLogService;
import com.yanran.oa.modules.system.support.AccessControlService;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.Optional;

@Aspect
@Component
public class AuditOperationAspect {
    private final SysOperationLogService operationLogService;
    private final AccessControlService accessControlService;

    public AuditOperationAspect(SysOperationLogService operationLogService, AccessControlService accessControlService) {
        this.operationLogService = operationLogService;
        this.accessControlService = accessControlService;
    }

    @Around("@annotation(auditOperation)")
    public Object around(ProceedingJoinPoint joinPoint, AuditOperation auditOperation) throws Throwable {
        Object result = null;
        Throwable error = null;
        try {
            result = joinPoint.proceed();
            return result;
        } catch (Throwable throwable) {
            error = throwable;
            throw throwable;
        } finally {
            writeAuditLog(auditOperation, result, error);
        }
    }

    private void writeAuditLog(AuditOperation auditOperation, Object result, Throwable error) {
        Long tenantId = resolveTenantId();
        boolean shouldLog = tenantId == null || tenantId <= 0 || accessControlService.isPlatformAdmin()
                || accessControlService.tenantSetting(tenantId).map(SysTenant::getOperationAuditEnabled).orElse(Boolean.TRUE);
        if (!shouldLog) {
            return;
        }

        Optional<SysUser> operator = accessControlService.currentUser();
        HttpServletRequest request = currentRequest();
        boolean success = resolveSuccess(result, error);
        String detail = error == null ? resolveMessage(result) : safe(error.getMessage());

        SysOperationLog log = new SysOperationLog();
        log.setTenantId(tenantId == null ? 0L : tenantId);
        log.setOperatorId(operator.map(SysUser::getId).orElse(0L));
        log.setOperatorName(operator.map(user -> {
            String realName = safe(user.getRealName());
            return realName.isBlank() ? safe(user.getUsername()) : realName;
        }).orElse("系统"));
        log.setModuleCode(auditOperation.module());
        log.setActionCode(auditOperation.action());
        log.setActionName(auditOperation.name());
        log.setBizType(auditOperation.bizType());
        log.setPermissionKey(auditOperation.permission());
        log.setRequestMethod(request == null ? "" : safe(request.getMethod()));
        log.setRequestPath(request == null ? "" : safe(request.getRequestURI()));
        log.setIpAddress(request == null ? "" : resolveIp(request));
        log.setSuccess(success);
        log.setDetail(detail);
        TenantContext.callWithoutTenant(() -> {
            operationLogService.save(log);
            return null;
        });
    }

    private Long resolveTenantId() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId != null) {
            return tenantId;
        }
        return accessControlService.currentUser().map(SysUser::getTenantId).orElse(0L);
    }

    private boolean resolveSuccess(Object result, Throwable error) {
        if (error != null) {
            return false;
        }
        if (result instanceof Map<?, ?> map) {
            Object code = map.get("code");
            return code == null || "200".equals(String.valueOf(code));
        }
        return true;
    }

    private String resolveMessage(Object result) {
        if (result instanceof Map<?, ?> map) {
            Object message = map.get("msg");
            return safe(message == null ? "" : String.valueOf(message));
        }
        return "";
    }

    private HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletRequestAttributes) {
            return servletRequestAttributes.getRequest();
        }
        return null;
    }

    private String resolveIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return safe(request.getRemoteAddr());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
