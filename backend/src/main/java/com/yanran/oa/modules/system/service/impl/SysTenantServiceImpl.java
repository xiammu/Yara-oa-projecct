package com.yanran.oa.modules.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.mapper.SysTenantMapper;
import com.yanran.oa.modules.system.service.SysTenantService;
import org.springframework.stereotype.Service;

@Service
public class SysTenantServiceImpl extends ServiceImpl<SysTenantMapper, SysTenant> implements SysTenantService {
}
