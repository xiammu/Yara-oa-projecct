package com.yanran.oa.modules.auth.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.auth.entity.SysAuthCode;
import com.yanran.oa.modules.auth.mapper.SysAuthCodeMapper;
import com.yanran.oa.modules.auth.service.SysAuthCodeService;
import org.springframework.stereotype.Service;

@Service
public class SysAuthCodeServiceImpl extends ServiceImpl<SysAuthCodeMapper, SysAuthCode> implements SysAuthCodeService {
}
