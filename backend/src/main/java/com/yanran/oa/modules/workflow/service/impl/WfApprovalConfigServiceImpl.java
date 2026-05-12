package com.yanran.oa.modules.workflow.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.workflow.entity.WfApprovalConfig;
import com.yanran.oa.modules.workflow.mapper.WfApprovalConfigMapper;
import com.yanran.oa.modules.workflow.service.WfApprovalConfigService;
import org.springframework.stereotype.Service;

@Service
public class WfApprovalConfigServiceImpl extends ServiceImpl<WfApprovalConfigMapper, WfApprovalConfig> implements WfApprovalConfigService {
}
