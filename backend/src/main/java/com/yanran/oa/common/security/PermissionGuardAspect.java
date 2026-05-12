package com.yanran.oa.common.security;

import com.yanran.oa.modules.system.support.AccessControlService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Aspect
@Component
public class PermissionGuardAspect {
    private final AccessControlService accessControlService;

    public PermissionGuardAspect(AccessControlService accessControlService) {
        this.accessControlService = accessControlService;
    }

    @Around("@annotation(requirePermission)")
    public Object around(ProceedingJoinPoint joinPoint, RequirePermission requirePermission) throws Throwable {
        List<String> permissions = List.of(requirePermission.value());
        boolean allowed = requirePermission.any()
                ? accessControlService.hasAnyPermission(permissions)
                : accessControlService.hasAllPermissions(permissions);
        if (allowed) {
            return joinPoint.proceed();
        }

        String message = requirePermission.message();
        if (message == null || message.isBlank()) {
            message = "无权限执行该操作";
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", 403);
        body.put("msg", message);
        body.put("data", Map.of());
        return body;
    }
}
