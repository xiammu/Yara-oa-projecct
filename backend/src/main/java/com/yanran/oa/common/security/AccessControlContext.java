package com.yanran.oa.common.security;

import com.yanran.oa.modules.system.support.AccessControlService;

public final class AccessControlContext {
    private static final ThreadLocal<AccessControlService.AccessProfile> HOLDER = new ThreadLocal<>();

    private AccessControlContext() {
    }

    public static AccessControlService.AccessProfile getProfile() {
        return HOLDER.get();
    }

    public static void setProfile(AccessControlService.AccessProfile profile) {
        HOLDER.set(profile);
    }

    public static void clear() {
        HOLDER.remove();
    }
}
