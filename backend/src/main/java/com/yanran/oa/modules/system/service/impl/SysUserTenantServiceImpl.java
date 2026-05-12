package com.yanran.oa.modules.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.system.entity.SysUserTenant;
import com.yanran.oa.modules.system.mapper.SysUserTenantMapper;
import com.yanran.oa.modules.system.service.SysUserTenantService;
import org.springframework.stereotype.Service;

@Service
public class SysUserTenantServiceImpl extends ServiceImpl<SysUserTenantMapper, SysUserTenant> implements SysUserTenantService {
}
