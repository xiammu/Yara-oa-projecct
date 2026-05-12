package com.yanran.oa.modules.project.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.project.entity.ScmProjectLog;
import com.yanran.oa.modules.project.mapper.ScmProjectLogMapper;
import com.yanran.oa.modules.project.service.ScmProjectLogService;
import org.springframework.stereotype.Service;

@Service
public class ScmProjectLogServiceImpl extends ServiceImpl<ScmProjectLogMapper, ScmProjectLog> implements ScmProjectLogService {
}
