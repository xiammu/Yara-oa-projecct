package com.yanran.oa.modules.system.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.system.entity.SysPaymentOrder;
import com.yanran.oa.modules.system.mapper.SysPaymentOrderMapper;
import com.yanran.oa.modules.system.service.SysPaymentOrderService;
import org.springframework.stereotype.Service;

@Service
public class SysPaymentOrderServiceImpl extends ServiceImpl<SysPaymentOrderMapper, SysPaymentOrder> implements SysPaymentOrderService {
}
