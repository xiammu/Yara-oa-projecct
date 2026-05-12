package com.yanran.oa.modules.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.system.entity.SysRole;
import com.yanran.oa.modules.system.mapper.SysRoleMapper;
import com.yanran.oa.modules.system.service.SysRoleService;
import org.springframework.stereotype.Service;

@Service
public class SysRoleServiceImpl extends ServiceImpl<SysRoleMapper, SysRole> implements SysRoleService {
}
