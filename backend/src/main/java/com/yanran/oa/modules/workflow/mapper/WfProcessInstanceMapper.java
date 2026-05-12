package com.yanran.oa.modules.workflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yanran.oa.modules.workflow.entity.WfProcessInstance;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface WfProcessInstanceMapper extends BaseMapper<WfProcessInstance> {
}
