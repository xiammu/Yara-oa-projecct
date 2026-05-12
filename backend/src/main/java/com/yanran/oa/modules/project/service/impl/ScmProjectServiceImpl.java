package com.yanran.oa.modules.project.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.project.entity.ScmProject;
import com.yanran.oa.modules.project.mapper.ScmProjectMapper;
import com.yanran.oa.modules.project.service.ScmProjectService;
import org.springframework.stereotype.Service;

@Service
public class ScmProjectServiceImpl extends ServiceImpl<ScmProjectMapper, ScmProject> implements ScmProjectService {
}
