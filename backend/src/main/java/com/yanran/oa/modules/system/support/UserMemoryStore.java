package com.yanran.oa.modules.system.support;

import com.yanran.oa.modules.system.entity.SysUser;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class UserMemoryStore {
    public static final String DEFAULT_PASSWORD = "123456";
    private static final Long PLATFORM_TENANT_ID = AccessControlService.DEFAULT_PLATFORM_TENANT_ID;

    private static final AtomicLong ID_SEQ = new AtomicLong(1000);
    private static final Map<Long, SysUser> USERS = new ConcurrentHashMap<>();

    static {
        put(seedUser(1L, "admin", "系统管理员", "13800000000", true));
        put(seedUser(2L, "demo", "演示账号", "13800000001", true));
        ID_SEQ.set(1000L);
    }

    private UserMemoryStore() {
    }

    public static List<SysUser> list() {
        return USERS.values().stream()
                .sorted(Comparator.comparing(SysUser::getId, Comparator.nullsLast(Long::compareTo)))
                .map(UserMemoryStore::copyOf)
                .toList();
    }

    public static SysUser get(Long id) {
        SysUser user = USERS.get(id);
        return user == null ? null : copyOf(user);
    }

    public static void put(SysUser user) {
        if (user == null || user.getId() == null) {
            return;
        }
        USERS.put(user.getId(), copyOf(user));
        ID_SEQ.updateAndGet(current -> Math.max(current, user.getId()));
    }

    public static void remove(Long id) {
        USERS.remove(id);
    }

    public static Long nextId() {
        return ID_SEQ.incrementAndGet();
    }

    public static SysUser findByUsernameAndPassword(String username, String password) {
        if (username == null || password == null) {
            return null;
        }
        return USERS.values().stream()
                .filter(user -> username.equals(user.getUsername()))
                .filter(user -> password.equals(user.getPassword()))
                .findFirst()
                .map(UserMemoryStore::copyOf)
                .orElse(null);
    }

    public static SysUser findByMobileAndPassword(String mobile, String password) {
        if (mobile == null || password == null) {
            return null;
        }
        return USERS.values().stream()
                .filter(user -> mobile.equals(user.getMobile()))
                .filter(user -> password.equals(user.getPassword()))
                .findFirst()
                .map(UserMemoryStore::copyOf)
                .orElse(null);
    }

    public static SysUser findByMobile(String mobile) {
        if (mobile == null) {
            return null;
        }
        return USERS.values().stream()
                .filter(user -> mobile.equals(user.getMobile()))
                .findFirst()
                .map(UserMemoryStore::copyOf)
                .orElse(null);
    }

    private static SysUser seedUser(Long id, String username, String realName, String mobile, boolean enabled) {
        SysUser user = new SysUser();
        user.setId(id);
        user.setTenantId(PLATFORM_TENANT_ID);
        user.setUsername(username);
        user.setRealName(realName);
        user.setMobile(mobile);
        user.setPassword(DEFAULT_PASSWORD);
        user.setEnabled(enabled);
        user.setLoginEnabled(true);
        user.setMobileOwnerUserId(id);
        user.setDeleted(0);
        return user;
    }

    private static SysUser copyOf(SysUser source) {
        SysUser target = new SysUser();
        target.setId(source.getId());
        target.setTenantId(source.getTenantId());
        target.setUsername(source.getUsername());
        target.setRealName(source.getRealName());
        target.setPassword(source.getPassword());
        target.setMobile(source.getMobile());
        target.setMobileOwnerUserId(source.getMobileOwnerUserId());
        target.setLoginEnabled(source.getLoginEnabled());
        target.setEmail(source.getEmail());
        target.setDeptId(source.getDeptId());
        target.setEnabled(source.getEnabled());
        target.setDeleted(source.getDeleted());
        target.setCreateTime(source.getCreateTime());
        target.setUpdateTime(source.getUpdateTime());
        return target;
    }
}
