package com.yanran.oa.common.tenant;

import java.util.function.Supplier;

/**
 * 简单的 ThreadLocal 租户上下文，用于逻辑隔离。
 */
public final class TenantContext {

    private static final ThreadLocal<Long> TENANT_HOLDER = new ThreadLocal<>();
    private static final ThreadLocal<Integer> IGNORE_HOLDER = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setTenantId(Long tenantId) {
        TENANT_HOLDER.set(tenantId);
    }

    public static Long getTenantId() {
        return TENANT_HOLDER.get();
    }

    public static boolean isIgnoreTenant() {
        Integer depth = IGNORE_HOLDER.get();
        return depth != null && depth > 0;
    }

    public static void runWithoutTenant(Runnable runnable) {
        enterIgnoreTenant();
        try {
            runnable.run();
        } finally {
            exitIgnoreTenant();
        }
    }

    public static <T> T callWithoutTenant(Supplier<T> supplier) {
        enterIgnoreTenant();
        try {
            return supplier.get();
        } finally {
            exitIgnoreTenant();
        }
    }

    private static void enterIgnoreTenant() {
        Integer depth = IGNORE_HOLDER.get();
        IGNORE_HOLDER.set(depth == null ? 1 : depth + 1);
    }

    private static void exitIgnoreTenant() {
        Integer depth = IGNORE_HOLDER.get();
        if (depth == null || depth <= 1) {
            IGNORE_HOLDER.remove();
            return;
        }
        IGNORE_HOLDER.set(depth - 1);
    }

    public static void clear() {
        TENANT_HOLDER.remove();
        IGNORE_HOLDER.remove();
    }
}
