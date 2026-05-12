package com.yanran.oa.modules.project.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.project.entity.ScmProjectMember;
import com.yanran.oa.modules.project.mapper.ScmProjectMemberMapper;
import com.yanran.oa.modules.project.service.ScmProjectMemberService;
import org.springframework.stereotype.Service;

@Service
public class ScmProjectMemberServiceImpl extends ServiceImpl<ScmProjectMemberMapper, ScmProjectMember> implements ScmProjectMemberService {
}
