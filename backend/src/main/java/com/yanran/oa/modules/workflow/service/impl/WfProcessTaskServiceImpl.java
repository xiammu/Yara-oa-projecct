package com.yanran.oa.modules.workflow.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.workflow.entity.WfProcessTask;
import com.yanran.oa.modules.workflow.mapper.WfProcessTaskMapper;
import com.yanran.oa.modules.workflow.service.WfProcessTaskService;
import org.springframework.stereotype.Service;

@Service
public class WfProcessTaskServiceImpl extends ServiceImpl<WfProcessTaskMapper, WfProcessTask> implements WfProcessTaskService {
}
