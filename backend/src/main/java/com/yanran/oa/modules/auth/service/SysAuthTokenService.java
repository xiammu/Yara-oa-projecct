package com.yanran.oa.modules.auth.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yanran.oa.modules.auth.entity.SysAuthToken;

import java.util.Optional;

public interface SysAuthTokenService extends IService<SysAuthToken> {
    Optional<SysAuthToken> resolveActiveToken(String token);

    void touch(Long tokenId);

    void invalidate(String token);

    boolean switchTenant(String token, Long tenantId);
}
