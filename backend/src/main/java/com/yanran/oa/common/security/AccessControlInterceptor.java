package com.yanran.oa.common.security;

import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.system.support.AccessControlService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AccessControlInterceptor implements HandlerInterceptor {
    private final AccessControlService accessControlService;

    public AccessControlInterceptor(AccessControlService accessControlService) {
        this.accessControlService = accessControlService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        Long tenantId = TenantContext.getTenantId();
        AccessControlContext.setProfile(accessControlService.resolveAccessProfile(tenantId));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AccessControlContext.clear();
    }
}
