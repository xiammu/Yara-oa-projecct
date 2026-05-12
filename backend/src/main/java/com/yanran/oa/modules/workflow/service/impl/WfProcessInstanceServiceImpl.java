package com.yanran.oa.modules.workflow.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.workflow.entity.WfProcessInstance;
import com.yanran.oa.modules.workflow.mapper.WfProcessInstanceMapper;
import com.yanran.oa.modules.workflow.service.WfProcessInstanceService;
import org.springframework.stereotype.Service;

@Service
public class WfProcessInstanceServiceImpl extends ServiceImpl<WfProcessInstanceMapper, WfProcessInstance>
        implements WfProcessInstanceService {
}
