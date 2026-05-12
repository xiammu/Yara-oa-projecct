package com.yanran.oa.modules.workflow.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.workflow.entity.WfFormRecord;
import com.yanran.oa.modules.workflow.mapper.WfFormRecordMapper;
import com.yanran.oa.modules.workflow.service.WfFormRecordService;
import org.springframework.stereotype.Service;

@Service
public class WfFormRecordServiceImpl extends ServiceImpl<WfFormRecordMapper, WfFormRecord> implements WfFormRecordService {
}
