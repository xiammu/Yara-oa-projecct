package com.yanran.oa.common.security;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.CodeSignature;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Aspect
@Component
public class FieldPermissionGuardAspect {
    private final FieldPermissionSupportService fieldPermissionSupportService;

    public FieldPermissionGuardAspect(FieldPermissionSupportService fieldPermissionSupportService) {
        this.fieldPermissionSupportService = fieldPermissionSupportService;
    }

    @Around("@annotation(fieldPermissionCheck)")
    public Object around(ProceedingJoinPoint joinPoint, FieldPermissionCheck fieldPermissionCheck) throws Throwable {
        Object payload = requestBodyArg(joinPoint.getArgs());
        Long entityId = entityId(joinPoint, fieldPermissionCheck.idParam());
        String message = fieldPermissionSupportService.deniedMessage(List.of(fieldPermissionCheck.value()), payload, entityId);
        if (message == null || message.isBlank()) {
            return joinPoint.proceed();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("code", 403);
        body.put("msg", message);
        body.put("data", Map.of());
        return body;
    }

    private Long entityId(ProceedingJoinPoint joinPoint, String idParam) {
        if (idParam == null || idParam.isBlank() || !(joinPoint.getSignature() instanceof CodeSignature codeSignature)) {
            return null;
        }
        String[] names = codeSignature.getParameterNames();
        Object[] values = joinPoint.getArgs();
        for (int index = 0; index < names.length; index++) {
            if (!Objects.equals(names[index], idParam)) {
                continue;
            }
            Object value = values[index];
            if (value instanceof Number numberValue) {
                return numberValue.longValue();
            }
            if (value instanceof String stringValue && !stringValue.isBlank()) {
                try {
                    return Long.parseLong(stringValue.trim());
                } catch (NumberFormatException ignored) {
                    return null;
                }
            }
        }
        return null;
    }

    private Object requestBodyArg(Object[] args) {
        for (Object arg : args) {
            if (arg == null) {
                continue;
            }
            if (arg instanceof Number || arg instanceof CharSequence || arg instanceof Boolean || arg instanceof Map<?, ?>) {
                continue;
            }
            return arg;
        }
        return null;
    }
}
