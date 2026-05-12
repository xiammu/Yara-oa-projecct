package com.yanran.oa.modules.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.system.entity.SysMenu;
import com.yanran.oa.modules.system.mapper.SysMenuMapper;
import com.yanran.oa.modules.system.service.SysMenuService;
import org.springframework.stereotype.Service;

@Service
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements SysMenuService {
}
