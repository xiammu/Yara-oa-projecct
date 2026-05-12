package com.yanran.oa.modules.auth.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.auth.entity.SysAuthToken;
import com.yanran.oa.modules.auth.mapper.SysAuthTokenMapper;
import com.yanran.oa.modules.auth.service.SysAuthTokenService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class SysAuthTokenServiceImpl extends ServiceImpl<SysAuthTokenMapper, SysAuthToken> implements SysAuthTokenService {
    @Override
    public Optional<SysAuthToken> resolveActiveToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        LocalDateTime now = LocalDateTime.now();
        return TenantContext.callWithoutTenant(() -> Optional.ofNullable(getOne(new LambdaQueryWrapper<SysAuthToken>()
                .eq(SysAuthToken::getToken, token.trim())
                .eq(SysAuthToken::getActive, true)
                .gt(SysAuthToken::getExpireTime, now)
                .last("limit 1"))));
    }

    @Override
    public void touch(Long tokenId) {
        if (tokenId == null) {
            return;
        }
        TenantContext.runWithoutTenant(() -> update(new LambdaUpdateWrapper<SysAuthToken>()
                .eq(SysAuthToken::getId, tokenId)
                .eq(SysAuthToken::getActive, true)
                .set(SysAuthToken::getLastAccessTime, LocalDateTime.now())));
    }

    @Override
    public void invalidate(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        TenantContext.runWithoutTenant(() -> update(new LambdaUpdateWrapper<SysAuthToken>()
                .eq(SysAuthToken::getToken, token.trim())
                .set(SysAuthToken::getActive, false)));
    }

    @Override
    public boolean switchTenant(String token, Long tenantId) {
        if (token == null || token.isBlank() || tenantId == null || tenantId <= 0) {
            return false;
        }
        return TenantContext.callWithoutTenant(() -> update(new LambdaUpdateWrapper<SysAuthToken>()
                .eq(SysAuthToken::getToken, token.trim())
                .eq(SysAuthToken::getActive, true)
                .set(SysAuthToken::getTenantId, tenantId)
                .set(SysAuthToken::getLastAccessTime, LocalDateTime.now())));
    }
}
