package com.yanran.oa.modules.workflow.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.workflow.entity.WfProcessCcRecord;
import com.yanran.oa.modules.workflow.mapper.WfProcessCcRecordMapper;
import com.yanran.oa.modules.workflow.service.WfProcessCcRecordService;
import org.springframework.stereotype.Service;

@Service
public class WfProcessCcRecordServiceImpl extends ServiceImpl<WfProcessCcRecordMapper, WfProcessCcRecord>
        implements WfProcessCcRecordService {
}
