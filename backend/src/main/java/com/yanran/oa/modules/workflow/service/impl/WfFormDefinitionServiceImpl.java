package com.yanran.oa.modules.workflow.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.workflow.entity.WfFormDefinition;
import com.yanran.oa.modules.workflow.mapper.WfFormDefinitionMapper;
import com.yanran.oa.modules.workflow.service.WfFormDefinitionService;
import org.springframework.stereotype.Service;

@Service
public class WfFormDefinitionServiceImpl extends ServiceImpl<WfFormDefinitionMapper, WfFormDefinition> implements WfFormDefinitionService {
}
