package com.yanran.oa.modules.project.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.project.entity.ScmProjectProgress;
import com.yanran.oa.modules.project.mapper.ScmProjectProgressMapper;
import com.yanran.oa.modules.project.service.ScmProjectProgressService;
import org.springframework.stereotype.Service;

@Service
public class ScmProjectProgressServiceImpl extends ServiceImpl<ScmProjectProgressMapper, ScmProjectProgress> implements ScmProjectProgressService {
}
