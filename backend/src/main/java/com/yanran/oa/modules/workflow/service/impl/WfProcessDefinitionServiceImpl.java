package com.yanran.oa.modules.workflow.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.workflow.entity.WfProcessDefinition;
import com.yanran.oa.modules.workflow.mapper.WfProcessDefinitionMapper;
import com.yanran.oa.modules.workflow.service.WfProcessDefinitionService;
import org.springframework.stereotype.Service;

@Service
public class WfProcessDefinitionServiceImpl extends ServiceImpl<WfProcessDefinitionMapper, WfProcessDefinition>
        implements WfProcessDefinitionService {
}
