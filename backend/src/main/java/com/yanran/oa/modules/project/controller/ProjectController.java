package com.yanran.oa.modules.project.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yanran.oa.common.security.AuditOperation;
import com.yanran.oa.common.security.FieldPermissionCheck;
import com.yanran.oa.common.security.FieldPermissionResponse;
import com.yanran.oa.common.security.RequirePermission;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.project.entity.ScmProject;
import com.yanran.oa.modules.project.entity.ScmProjectLog;
import com.yanran.oa.modules.project.entity.ScmProjectMember;
import com.yanran.oa.modules.project.entity.ScmProjectProgress;
import com.yanran.oa.modules.project.service.ScmProjectLogService;
import com.yanran.oa.modules.project.service.ScmProjectMemberService;
import com.yanran.oa.modules.project.service.ScmProjectProgressService;
import com.yanran.oa.modules.project.service.ScmProjectService;
import com.yanran.oa.modules.system.entity.SysDept;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.entity.SysUser;
import com.yanran.oa.modules.system.service.SysDeptService;
import com.yanran.oa.modules.system.service.SysOptionService;
import com.yanran.oa.modules.system.service.SysTenantService;
import com.yanran.oa.modules.system.service.SysUserService;
import com.yanran.oa.modules.system.support.AccessControlService;
import com.yanran.oa.modules.workflow.entity.WfFormDefinition;
import com.yanran.oa.modules.workflow.entity.WfProcessDefinition;
import com.yanran.oa.modules.workflow.service.WfFormDefinitionService;
import com.yanran.oa.modules.workflow.service.WfProcessDefinitionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/projects")
@Validated
public class ProjectController {
    private static final List<Map<String, String>> STATUS_OPTIONS = List.of(
            option("PLAN", "筹备中"),
            option("ONGOING", "进行中"),
            option("COMPLETED", "已完成"),
            option("PAUSED", "已暂停")
    );
    private static final List<Map<String, String>> STAGE_OPTIONS = List.of(
            option("PLAN", "计划阶段"),
            option("DESIGN", "设计深化"),
            option("FOUNDATION", "基础施工"),
            option("CONSTRUCTION", "主体施工"),
            option("DELIVERY", "交付验收")
    );
    private static final List<Map<String, String>> RISK_OPTIONS = List.of(
            option("LOW", "低风险"),
            option("MEDIUM", "中风险"),
            option("HIGH", "高风险")
    );
    private static final List<Map<String, String>> PROJECT_TYPE_OPTIONS = List.of(
            option("GENERAL", "一般项目"),
            option("TECHNICAL", "技术项目"),
            option("MUNICIPAL", "市政工程"),
            option("PARK", "园林景观"),
            option("RENOVATION", "装饰装修"),
            option("OTHER", "其他")
    );

    private final ScmProjectService projectService;
    private final ScmProjectMemberService memberService;
    private final ScmProjectProgressService progressService;
    private final ScmProjectLogService logService;
    private final SysUserService userService;
    private final SysDeptService deptService;
    private final SysOptionService optionService;
    private final SysTenantService tenantService;
    private final AccessControlService accessControlService;
    private final WfFormDefinitionService formDefinitionService;
    private final WfProcessDefinitionService processDefinitionService;
    private final ObjectMapper objectMapper;

    public ProjectController(
            ScmProjectService projectService,
            ScmProjectMemberService memberService,
            ScmProjectProgressService progressService,
            ScmProjectLogService logService,
            SysUserService userService,
            SysDeptService deptService,
            SysOptionService optionService,
            SysTenantService tenantService,
            AccessControlService accessControlService,
            WfFormDefinitionService formDefinitionService,
            WfProcessDefinitionService processDefinitionService,
            ObjectMapper objectMapper
    ) {
        this.projectService = projectService;
        this.memberService = memberService;
        this.progressService = progressService;
        this.logService = logService;
        this.userService = userService;
        this.deptService = deptService;
        this.optionService = optionService;
        this.tenantService = tenantService;
        this.accessControlService = accessControlService;
        this.formDefinitionService = formDefinitionService;
        this.processDefinitionService = processDefinitionService;
        this.objectMapper = objectMapper;
    }

    @GetMapping
    @RequirePermission(value = {"project:view"}, message = "无权查看项目列表")
    @FieldPermissionResponse({"project"})
    public Map<String, Object> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String stage,
            @RequestParam(required = false) String projectType,
            @RequestParam(required = false) String customerName,
            @RequestParam(required = false) String manager,
            @RequestParam(required = false) String member
    ) {
        Long tenantId = currentTenantId();
        if (!ensureTenantAccessible(tenantId)) {
            return fail("当前租户不可访问");
        }
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, "PROJECT", "项目管理");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(tenantId);
        if (!dataScope.tenantAllowed()) {
            return ok(Map.of("list", List.of(), "total", 0));
        }

        List<ScmProject> projects = projectService.list(new LambdaQueryWrapper<ScmProject>()
                .orderByDesc(ScmProject::getUpdateTime)
                .orderByDesc(ScmProject::getId));
        List<Long> projectIds = projects.stream().map(ScmProject::getId).toList();
        Map<Long, List<ScmProjectMember>> membersByProject = membersByProject(projectIds);
        Map<Long, Set<Long>> memberUserIdsByProject = membersByProject.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey,
                        entry -> entry.getValue().stream()
                                .map(ScmProjectMember::getUserId)
                                .filter(Objects::nonNull)
                                .collect(Collectors.toCollection(LinkedHashSet::new))));

        LinkedHashSet<Long> userIds = new LinkedHashSet<>();
        projects.stream().map(ScmProject::getManagerId).filter(Objects::nonNull).forEach(userIds::add);
        membersByProject.values().forEach(memberList -> memberList.stream()
                .map(ScmProjectMember::getUserId)
                .filter(Objects::nonNull)
                .forEach(userIds::add));
        Map<Long, SysUser> userMap = userMapByIds(userIds);

        List<Map<String, Object>> list = projects.stream()
                .filter(project -> projectVisible(project, dataScope, memberUserIdsByProject.getOrDefault(project.getId(), Set.of())))
                .filter(project -> matchesKeyword(project, keyword))
                .filter(project -> matchesText(project.getName(), name))
                .filter(project -> matchesText(project.getCode(), code))
                .filter(project -> matchesExact(project.getStage(), stage))
                .filter(project -> matchesExact(project.getProjectType(), projectType))
                .filter(project -> matchesText(project.getCustomerName(), customerName))
                .filter(project -> matchesText(displayName(userMap.get(project.getManagerId())), manager))
                .filter(project -> matchesMemberFilter(membersByProject.getOrDefault(project.getId(), List.of()), userMap, member))
                .map(project -> toProjectRow(project, membersByProject.getOrDefault(project.getId(), List.of()), userMap))
                .toList();
        return ok(Map.of("list", list, "total", list.size()));
    }

    @GetMapping("/lookup")
    @RequirePermission(value = {"project:view"}, message = "无权查看项目基础数据")
    public Map<String, Object> lookup() {
        Long tenantId = currentTenantId();
        if (!ensureTenantAccessible(tenantId)) {
            return fail("当前租户不可访问");
        }
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, "PROJECT", "项目管理");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(tenantId);
        if (!dataScope.tenantAllowed()) {
            return ok(Map.of(
                    "depts", List.of(),
                    "users", List.of(),
                    "statuses", projectOptions("project_status", STATUS_OPTIONS),
                    "stages", projectOptions("project_stage", STAGE_OPTIONS),
                    "riskLevels", projectOptions("project_risk_level", RISK_OPTIONS),
                    "projectTypes", projectOptions("project_type", PROJECT_TYPE_OPTIONS),
                    "formTemplates", List.of(),
                    "processTemplates", List.of()
            ));
        }

        List<SysDept> depts = deptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getTenantId, tenantId)
                .orderByAsc(SysDept::getSort)
                .orderByAsc(SysDept::getId));
        if (!dataScope.tenantWide()) {
            Set<Long> visibleDeptIds = dataScope.selfOnly()
                    ? accessControlService.deptIdsWithAncestors(tenantId, dataScope.deptId() == null ? Set.of() : Set.of(dataScope.deptId()))
                    : accessControlService.deptIdsWithAncestors(tenantId, dataScope.deptIds());
            depts = depts.stream().filter(dept -> visibleDeptIds.contains(dept.getId())).toList();
        }

        Set<Long> visibleUserIds = accessControlService.visibleUserIds(tenantId);
        List<SysUser> users = userService.list(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getTenantId, tenantId)
                        .orderByAsc(SysUser::getId))
                .stream()
                .filter(user -> visibleUserIds.contains(user.getId()))
                .toList();
        Map<Long, String> deptNameMap = depts.stream().collect(Collectors.toMap(SysDept::getId, SysDept::getName));
        List<Map<String, Object>> userOptions = users.stream().<Map<String, Object>>map(user -> {
            LinkedHashMap<String, Object> item = new LinkedHashMap<>();
            item.put("id", user.getId());
            item.put("username", user.getUsername());
            item.put("realName", safe(user.getRealName()));
            item.put("displayName", displayName(user));
            item.put("deptId", user.getDeptId() == null || user.getDeptId() <= 0 ? 0L : user.getDeptId());
            item.put("deptName", user.getDeptId() == null || user.getDeptId() <= 0
                    ? tenantDirectLabel(user.getTenantId())
                    : deptNameMap.getOrDefault(user.getDeptId(), "-"));
            item.put("mobile", safe(user.getMobile()));
            return item;
        }).collect(Collectors.toList());

        return ok(Map.of(
                "depts", buildDeptTree(depts),
                "users", userOptions,
                "statuses", projectOptions("project_status", STATUS_OPTIONS),
                "stages", projectOptions("project_stage", STAGE_OPTIONS),
                "riskLevels", projectOptions("project_risk_level", RISK_OPTIONS),
                "projectTypes", projectOptions("project_type", PROJECT_TYPE_OPTIONS),
                "formTemplates", projectFormTemplates(tenantId),
                "processTemplates", projectProcessTemplates(tenantId)
        ));
    }

    @PostMapping
    @Transactional
    @RequirePermission(value = {"project:create"}, message = "无权新增项目")
    @FieldPermissionCheck({"project"})
    @AuditOperation(module = "project", action = "create", name = "新增项目", bizType = "PROJECT", permission = "project:create")
    public Map<String, Object> create(@Valid @RequestBody ProjectUpsertReq req) {
        Long tenantId = currentTenantId();
        if (!ensureTenantAccessible(tenantId)) {
            return fail("当前租户不可访问");
        }
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, "PROJECT", "项目管理");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(tenantId);
        if (!dataScope.tenantAllowed()) {
            return fail("无权在当前租户下新增项目");
        }
        String quotaMessage = accessControlService.quotaExceededMessage(
                tenantId,
                "PROJECT",
                projectService.count(new LambdaQueryWrapper<ScmProject>().eq(ScmProject::getTenantId, tenantId)) + 1
        );
        if (quotaMessage != null) {
            return fail(quotaMessage);
        }
        String validationMessage = validateProjectReq(tenantId, dataScope, req, null);
        if (validationMessage != null) {
            return fail(validationMessage);
        }

        ScmProject project = new ScmProject();
        project.setTenantId(tenantId);
        fillProject(project, req, false);
        project.setDeleted(0);
        projectService.save(project);

        syncManagerMember(project, req.managerId());
        appendLog(project, "PROJECT_CREATED", "新增项目", "创建项目：" + req.name().trim() + "。");
        return ok(Map.of("id", project.getId()));
    }

    @GetMapping("/{id}/detail")
    @RequirePermission(value = {"project:view"}, message = "无权查看项目详情")
    @FieldPermissionResponse({"project", "project_progress"})
    public Map<String, Object> detail(@PathVariable Long id) {
        String featureMessage = accessControlService.featureDisabledMessage(currentTenantId(), "PROJECT", "项目管理");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ScmProject project = projectService.getById(id);
        if (project == null) {
            return fail("项目不存在");
        }
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(project.getTenantId());
        Set<Long> memberUserIds = memberUserIdsByProject(List.of(id)).getOrDefault(id, Set.of());
        if (!projectVisible(project, dataScope, memberUserIds)) {
            return fail("无权查看该项目");
        }

        Map<Long, SysUser> userMap = userMapByIds(project.getManagerId() == null ? List.of() : List.of(project.getManagerId()));
        Map<Long, String> deptNameMap = deptService.list(new LambdaQueryWrapper<SysDept>()
                        .eq(SysDept::getTenantId, project.getTenantId()))
                .stream()
                .collect(Collectors.toMap(SysDept::getId, SysDept::getName));
        List<ScmProjectProgress> progressList = progressService.list(new LambdaQueryWrapper<ScmProjectProgress>()
                .eq(ScmProjectProgress::getProjectId, id)
                .orderByDesc(ScmProjectProgress::getProgressDate)
                .orderByDesc(ScmProjectProgress::getId));
        long memberCount = memberService.count(new LambdaQueryWrapper<ScmProjectMember>().eq(ScmProjectMember::getProjectId, id));
        long logCount = logService.count(new LambdaQueryWrapper<ScmProjectLog>().eq(ScmProjectLog::getProjectId, id));
        long progressCount = progressList.size();
        int issueCount = progressList.stream().map(ScmProjectProgress::getIssueCount).filter(Objects::nonNull).reduce(0, Integer::sum);

        LinkedHashMap<String, Object> detail = new LinkedHashMap<>();
        detail.put("id", project.getId());
        detail.put("tenantId", project.getTenantId());
        detail.put("tenantName", tenantName(project.getTenantId()));
        detail.put("deptId", project.getDeptId() == null ? 0L : project.getDeptId());
        detail.put("deptName", deptNameMap.getOrDefault(project.getDeptId(), "-"));
        detail.put("name", project.getName());
        detail.put("shortName", safe(project.getShortName()));
        detail.put("code", project.getCode());
        detail.put("location", safe(project.getLocation()));
        detail.put("customerName", safe(project.getCustomerName()));
        detail.put("projectType", safe(project.getProjectType()));
        detail.put("region", safe(project.getRegion()));
        detail.put("constructionUnit", safe(project.getConstructionUnit()));
        detail.put("supervisionUnit", safe(project.getSupervisionUnit()));
        detail.put("builderUnit", safe(project.getBuilderUnit()));
        detail.put("managerId", project.getManagerId() == null ? 0L : project.getManagerId());
        detail.put("managerName", displayName(userMap.get(project.getManagerId())));
        detail.put("status", safe(project.getStatus()));
        detail.put("stage", safe(project.getStage()));
        detail.put("progressPercent", project.getProgressPercent() == null ? 0 : project.getProgressPercent());
        detail.put("riskLevel", safe(project.getRiskLevel()));
        detail.put("overview", safe(project.getOverview()));
        detail.put("contractAmount", project.getContractAmount() == null ? BigDecimal.ZERO : project.getContractAmount());
        detail.put("startDate", project.getStartDate());
        detail.put("plannedEndDate", project.getPlannedEndDate());
        detail.put("actualEndDate", project.getActualEndDate());
        detail.put("safeDays", project.getSafeDays() == null ? 0 : project.getSafeDays());
        detail.put("coverImage", safe(project.getCoverImage()));
        detail.put("relatedFormIds", parseLongList(project.getRelatedFormIdsJson()));
        detail.put("relatedProcessIds", parseLongList(project.getRelatedProcessIdsJson()));
        detail.put("associatedForms", projectAssociatedForms(project));
        detail.put("associatedProcesses", projectAssociatedProcesses(project));
        detail.put("createTime", project.getCreateTime());
        detail.put("updateTime", project.getUpdateTime());

        LinkedHashMap<String, Object> stats = new LinkedHashMap<>();
        stats.put("memberCount", memberCount);
        stats.put("progressCount", progressCount);
        stats.put("logCount", logCount);
        stats.put("issueCount", issueCount);
        stats.put("runningDays", daysSince(project.getStartDate()));
        stats.put("daysToDeadline", daysToDeadline(project.getPlannedEndDate()));
        stats.put("completionRate", project.getProgressPercent() == null ? 0 : project.getProgressPercent());
        stats.put("safeDays", project.getSafeDays() == null ? 0 : project.getSafeDays());

        List<Map<String, Object>> progress = progressList.stream().limit(50).<Map<String, Object>>map(item -> {
            LinkedHashMap<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("progressDate", item.getProgressDate());
            row.put("progressPercent", item.getProgressPercent());
            row.put("stage", safe(item.getStage()));
            row.put("summary", safe(item.getSummary()));
            row.put("riskLevel", safe(item.getRiskLevel()));
            row.put("issueCount", item.getIssueCount() == null ? 0 : item.getIssueCount());
            row.put("createdByName", safe(item.getCreatedByName()));
            row.put("createTime", item.getCreateTime());
            return row;
        }).collect(Collectors.toList());

        List<Map<String, Object>> recentLogs = accessControlService.hasPermission("project:log:view")
                ? logService.list(new LambdaQueryWrapper<ScmProjectLog>()
                        .eq(ScmProjectLog::getProjectId, id)
                        .orderByDesc(ScmProjectLog::getCreateTime)
                        .orderByDesc(ScmProjectLog::getId)).stream().limit(12).map(this::toLogRow).toList()
                : List.of();

        return ok(Map.of(
                "detail", detail,
                "stats", stats,
                "progress", progress,
                "recentLogs", recentLogs
        ));
    }

    @PutMapping("/{id}")
    @Transactional
    @RequirePermission(value = {"project:update"}, message = "无权编辑项目")
    @FieldPermissionCheck(value = {"project"}, idParam = "id")
    @AuditOperation(module = "project", action = "update", name = "编辑项目", bizType = "PROJECT", permission = "project:update")
    public Map<String, Object> update(@PathVariable Long id, @Valid @RequestBody ProjectUpsertReq req) {
        ScmProject project = projectService.getById(id);
        if (project == null) {
            return fail("项目不存在");
        }
        if (!ensureTenantAccessible(project.getTenantId()) || !projectEditable(project)) {
            return fail("无权编辑该项目");
        }
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(project.getTenantId());
        String validationMessage = validateProjectReq(project.getTenantId(), dataScope, req, id);
        if (validationMessage != null) {
            return fail(validationMessage);
        }

        fillProject(project, req, true);
        projectService.updateById(project);
        syncManagerMember(project, req.managerId());
        appendLog(project, "PROJECT_UPDATED", "编辑项目", "更新了项目基础信息与关键指标。");
        return ok(Map.of());
    }

    @DeleteMapping("/{id}")
    @Transactional
    @RequirePermission(value = {"project:delete"}, message = "无权删除项目")
    @AuditOperation(module = "project", action = "delete", name = "删除项目", bizType = "PROJECT", permission = "project:delete")
    public Map<String, Object> delete(@PathVariable Long id) {
        ScmProject project = projectService.getById(id);
        if (project == null) {
            return fail("项目不存在");
        }
        if (!ensureTenantAccessible(project.getTenantId()) || !projectEditable(project)) {
            return fail("无权删除该项目");
        }

        memberService.remove(new LambdaQueryWrapper<ScmProjectMember>().eq(ScmProjectMember::getProjectId, id));
        progressService.remove(new LambdaQueryWrapper<ScmProjectProgress>().eq(ScmProjectProgress::getProjectId, id));
        logService.remove(new LambdaQueryWrapper<ScmProjectLog>().eq(ScmProjectLog::getProjectId, id));
        projectService.removeById(id);
        return ok(Map.of());
    }

    @PostMapping("/{id}/progress")
    @Transactional
    @RequirePermission(value = {"project:progress:update"}, message = "无权更新项目进度")
    @FieldPermissionCheck({"project_progress"})
    @AuditOperation(module = "project", action = "progress", name = "更新项目进度", bizType = "PROJECT_PROGRESS", permission = "project:progress:update")
    public Map<String, Object> createProgress(@PathVariable Long id, @Valid @RequestBody ProgressReq req) {
        ScmProject project = projectService.getById(id);
        if (project == null) {
            return fail("项目不存在");
        }
        if (!ensureTenantAccessible(project.getTenantId()) || !projectEditable(project)) {
            return fail("无权更新该项目进度");
        }
        if (!optionValues("project_stage", STAGE_OPTIONS).contains(req.stage().trim())) {
            return fail("项目阶段无效");
        }
        if (req.riskLevel() != null && !req.riskLevel().isBlank()
                && !optionValues("project_risk_level", RISK_OPTIONS).contains(req.riskLevel().trim())) {
            return fail("风险等级无效");
        }

        ScmProjectProgress progress = new ScmProjectProgress();
        progress.setTenantId(project.getTenantId());
        progress.setProjectId(id);
        progress.setProgressDate(req.progressDate() == null ? LocalDate.now() : req.progressDate());
        progress.setProgressPercent(req.progressPercent());
        progress.setStage(req.stage().trim());
        progress.setSummary(req.summary().trim());
        progress.setRiskLevel(req.riskLevel() == null || req.riskLevel().isBlank() ? defaultIfBlank(project.getRiskLevel(), "LOW") : req.riskLevel().trim());
        progress.setIssueCount(req.issueCount() == null ? 0 : req.issueCount());
        accessControlService.currentUser().ifPresent(user -> {
            progress.setCreatedBy(user.getId());
            progress.setCreatedByName(displayName(user));
        });
        progressService.save(progress);

        project.setProgressPercent(req.progressPercent());
        project.setStage(req.stage().trim());
        project.setRiskLevel(progress.getRiskLevel());
        if (req.progressPercent() >= 100 && !"COMPLETED".equalsIgnoreCase(project.getStatus())) {
            project.setStatus("COMPLETED");
            if (project.getActualEndDate() == null) {
                project.setActualEndDate(progress.getProgressDate());
            }
        } else if ("PLAN".equalsIgnoreCase(project.getStatus())) {
            project.setStatus("ONGOING");
        }
        projectService.updateById(project);

        appendLog(project, "PROGRESS_UPDATED", "更新进度", "项目进度更新至 " + req.progressPercent() + "%，阶段为 " + req.stage().trim() + "。");
        return ok(Map.of("id", progress.getId()));
    }

    @GetMapping("/{id}/members")
    @RequirePermission(value = {"project:member:view"}, message = "无权查看项目成员")
    @FieldPermissionResponse({"project_member"})
    public Map<String, Object> members(@PathVariable Long id) {
        ScmProject project = projectService.getById(id);
        if (project == null) {
            return fail("项目不存在");
        }
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(project.getTenantId());
        Set<Long> memberUserIds = memberUserIdsByProject(List.of(id)).getOrDefault(id, Set.of());
        if (!projectVisible(project, dataScope, memberUserIds)) {
            return fail("无权查看该项目成员");
        }

        List<ScmProjectMember> members = memberService.list(new LambdaQueryWrapper<ScmProjectMember>()
                .eq(ScmProjectMember::getProjectId, id)
                .orderByAsc(ScmProjectMember::getSort)
                .orderByAsc(ScmProjectMember::getId));
        Map<Long, SysUser> userMap = userMapByIds(members.stream().map(ScmProjectMember::getUserId).toList());
        Map<Long, String> deptNameMap = deptService.list(new LambdaQueryWrapper<SysDept>()
                        .eq(SysDept::getTenantId, project.getTenantId()))
                .stream()
                .collect(Collectors.toMap(SysDept::getId, SysDept::getName));

        List<Map<String, Object>> list = members.stream().<Map<String, Object>>map(member -> {
            SysUser user = userMap.get(member.getUserId());
            LinkedHashMap<String, Object> row = new LinkedHashMap<>();
            row.put("id", member.getId());
            row.put("userId", member.getUserId());
            row.put("realName", displayName(user));
            row.put("username", user == null ? "" : user.getUsername());
            row.put("deptName", user == null
                    ? "-"
                    : (user.getDeptId() == null || user.getDeptId() <= 0
                    ? tenantDirectLabel(user.getTenantId())
                    : deptNameMap.getOrDefault(user.getDeptId(), "-")));
            row.put("mobile", safe(member.getMobile()).isBlank() ? safe(user == null ? "" : user.getMobile()) : safe(member.getMobile()));
            row.put("memberRole", safe(member.getMemberRole()));
            row.put("dutyDesc", safe(member.getDutyDesc()));
            row.put("joinedOn", member.getJoinedOn());
            row.put("sort", member.getSort() == null ? 0 : member.getSort());
            return row;
        }).collect(Collectors.toList());
        return ok(Map.of("list", list));
    }

    @PostMapping("/{id}/members")
    @Transactional
    @RequirePermission(value = {"project:member:add"}, message = "无权新增项目成员")
    @FieldPermissionCheck({"project_member"})
    @AuditOperation(module = "project", action = "add-member", name = "新增项目成员", bizType = "PROJECT_MEMBER", permission = "project:member:add")
    public Map<String, Object> addMember(@PathVariable Long id, @Valid @RequestBody MemberReq req) {
        ScmProject project = projectService.getById(id);
        if (project == null) {
            return fail("项目不存在");
        }
        if (!ensureTenantAccessible(project.getTenantId()) || !projectEditable(project)) {
            return fail("无权维护该项目成员");
        }
        Set<Long> visibleUserIds = accessControlService.visibleUserIds(project.getTenantId());
        if (!visibleUserIds.contains(req.userId())) {
            return fail("目标成员不在当前可分配范围内");
        }
        if (memberService.count(new LambdaQueryWrapper<ScmProjectMember>()
                .eq(ScmProjectMember::getProjectId, id)
                .eq(ScmProjectMember::getUserId, req.userId())) > 0) {
            return fail("该成员已存在");
        }
        SysUser user = userService.getById(req.userId());
        if (user == null || !Objects.equals(user.getTenantId(), project.getTenantId())) {
            return fail("目标成员不存在");
        }

        ScmProjectMember member = new ScmProjectMember();
        member.setTenantId(project.getTenantId());
        member.setProjectId(id);
        member.setUserId(req.userId());
        member.setMemberRole(req.memberRole().trim());
        member.setDutyDesc(trimToNull(req.dutyDesc()));
        member.setJoinedOn(req.joinedOn() == null ? LocalDate.now() : req.joinedOn());
        member.setMobile(trimToNull(req.mobile()));
        member.setSort(req.sort() == null ? 0 : req.sort());
        member.setDeleted(0);
        memberService.save(member);

        appendLog(project, "MEMBER_ADDED", "新增成员", "新增项目成员：" + displayName(user) + "，角色为 " + req.memberRole().trim() + "。");
        return ok(Map.of("id", member.getId()));
    }

    @DeleteMapping("/{id}/members/{memberId}")
    @Transactional
    @RequirePermission(value = {"project:member:remove"}, message = "无权移除项目成员")
    @AuditOperation(module = "project", action = "remove-member", name = "移除项目成员", bizType = "PROJECT_MEMBER", permission = "project:member:remove")
    public Map<String, Object> removeMember(@PathVariable Long id, @PathVariable Long memberId) {
        ScmProject project = projectService.getById(id);
        if (project == null) {
            return fail("项目不存在");
        }
        if (!ensureTenantAccessible(project.getTenantId()) || !projectEditable(project)) {
            return fail("无权维护该项目成员");
        }
        ScmProjectMember member = memberService.getById(memberId);
        if (member == null || !Objects.equals(member.getProjectId(), id)) {
            return fail("成员不存在");
        }
        SysUser user = userService.getById(member.getUserId());
        memberService.removeById(memberId);
        appendLog(project, "MEMBER_REMOVED", "移除成员", "移除了项目成员：" + displayName(user) + "。");
        return ok(Map.of());
    }

    @GetMapping("/{id}/logs")
    @RequirePermission(value = {"project:log:view"}, message = "无权查看项目日志")
    public Map<String, Object> logs(
            @PathVariable Long id,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize
    ) {
        ScmProject project = projectService.getById(id);
        if (project == null) {
            return fail("项目不存在");
        }
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(project.getTenantId());
        Set<Long> memberUserIds = memberUserIdsByProject(List.of(id)).getOrDefault(id, Set.of());
        if (!projectVisible(project, dataScope, memberUserIds)) {
            return fail("无权查看该项目日志");
        }

        List<ScmProjectLog> logs = logService.list(new LambdaQueryWrapper<ScmProjectLog>()
                .eq(ScmProjectLog::getProjectId, id)
                .orderByDesc(ScmProjectLog::getCreateTime)
                .orderByDesc(ScmProjectLog::getId));
        int fromIndex = (int) Math.max(0, (page - 1) * pageSize);
        int toIndex = (int) Math.min(logs.size(), fromIndex + pageSize);
        List<Map<String, Object>> list = fromIndex >= logs.size() ? List.of() : logs.subList(fromIndex, toIndex).stream().map(this::toLogRow).toList();
        return ok(Map.of("list", list, "total", logs.size()));
    }

    private void fillProject(ScmProject project, ProjectUpsertReq req, boolean preserveAssociationsWhenMissing) {
        project.setDeptId(req.deptId());
        project.setName(req.name().trim());
        project.setShortName(trimToNull(req.shortName()));
        project.setCode(req.code().trim());
        project.setLocation(trimToNull(req.location()));
        project.setCustomerName(trimToNull(req.customerName()));
        project.setProjectType(req.projectType().trim());
        project.setRegion(trimToNull(req.region()));
        project.setManagerId(req.managerId());
        project.setStatus(req.status().trim());
        project.setStage(req.stage().trim());
        project.setProgressPercent(req.progressPercent());
        project.setRiskLevel(req.riskLevel().trim());
        project.setOverview(trimToNull(req.overview()));
        project.setContractAmount(req.contractAmount() == null ? BigDecimal.ZERO : req.contractAmount());
        project.setConstructionUnit(trimToNull(req.constructionUnit()));
        project.setSupervisionUnit(trimToNull(req.supervisionUnit()));
        project.setBuilderUnit(trimToNull(req.builderUnit()));
        project.setStartDate(req.startDate());
        project.setPlannedEndDate(req.plannedEndDate());
        project.setActualEndDate(req.actualEndDate());
        project.setSafeDays(req.safeDays() == null ? 0 : req.safeDays());
        if (req.relatedFormIds() != null || !preserveAssociationsWhenMissing) {
            project.setRelatedFormIdsJson(writeLongList(req.relatedFormIds()));
        }
        if (req.relatedProcessIds() != null || !preserveAssociationsWhenMissing) {
            project.setRelatedProcessIdsJson(writeLongList(req.relatedProcessIds()));
        }
    }

    private String validateProjectReq(Long tenantId, AccessControlService.DataScope dataScope, ProjectUpsertReq req, Long excludeId) {
        if (!assignableDeptIds(tenantId, dataScope).contains(req.deptId())) {
            return "所属部门不在当前可分配范围内";
        }
        if (req.managerId() != null && req.managerId() > 0) {
            if (accessControlService.visibleUserIds(tenantId).stream().noneMatch(userId -> Objects.equals(userId, req.managerId()))) {
                return "项目负责人不在当前可分配范围内";
            }
            SysUser managerUser = userService.getById(req.managerId());
            if (managerUser == null || !Objects.equals(managerUser.getTenantId(), tenantId)) {
                return "项目负责人不存在";
            }
        }
        LambdaQueryWrapper<ScmProject> wrapper = new LambdaQueryWrapper<ScmProject>()
                .eq(ScmProject::getCode, req.code().trim())
                .eq(ScmProject::getTenantId, tenantId);
        if (excludeId != null) {
            wrapper.ne(ScmProject::getId, excludeId);
        }
        if (projectService.count(wrapper) > 0) {
            return "项目编码已存在";
        }
        if (!optionValues("project_status", STATUS_OPTIONS).contains(req.status().trim())) {
            return "项目状态无效";
        }
        if (!optionValues("project_stage", STAGE_OPTIONS).contains(req.stage().trim())) {
            return "项目阶段无效";
        }
        if (!optionValues("project_risk_level", RISK_OPTIONS).contains(req.riskLevel().trim())) {
            return "风险等级无效";
        }
        if (!optionValues("project_type", PROJECT_TYPE_OPTIONS).contains(req.projectType().trim())) {
            return "项目类型无效";
        }
        if (req.plannedEndDate() != null && req.startDate() != null && req.plannedEndDate().isBefore(req.startDate())) {
            return "计划完工日期不能早于开工日期";
        }
        if (req.actualEndDate() != null && req.startDate() != null && req.actualEndDate().isBefore(req.startDate())) {
            return "实际完工日期不能早于开工日期";
        }
        List<Long> relatedFormIds = req.relatedFormIds() == null ? List.of() : req.relatedFormIds().stream().filter(Objects::nonNull).distinct().toList();
        if (!relatedFormIds.isEmpty()) {
            long count = formDefinitionService.count(new LambdaQueryWrapper<WfFormDefinition>()
                    .eq(WfFormDefinition::getTenantId, tenantId)
                    .eq(WfFormDefinition::getEnabled, true)
                    .in(WfFormDefinition::getId, relatedFormIds));
            if (count != relatedFormIds.size()) {
                return "关联表单模板包含无效数据";
            }
        }
        List<Long> relatedProcessIds = req.relatedProcessIds() == null ? List.of() : req.relatedProcessIds().stream().filter(Objects::nonNull).distinct().toList();
        if (!relatedProcessIds.isEmpty()) {
            long count = processDefinitionService.count(new LambdaQueryWrapper<WfProcessDefinition>()
                    .eq(WfProcessDefinition::getTenantId, tenantId)
                    .eq(WfProcessDefinition::getEnabled, true)
                    .in(WfProcessDefinition::getId, relatedProcessIds));
            if (count != relatedProcessIds.size()) {
                return "关联流程模板包含无效数据";
            }
        }
        return null;
    }

    private Set<Long> assignableDeptIds(Long tenantId, AccessControlService.DataScope dataScope) {
        if (dataScope == null || !dataScope.tenantAllowed()) {
            return Set.of();
        }
        if (dataScope.tenantWide()) {
            return deptService.list(new LambdaQueryWrapper<SysDept>()
                            .eq(SysDept::getTenantId, tenantId))
                    .stream()
                    .map(SysDept::getId)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        }
        if (dataScope.selfOnly()) {
            return dataScope.deptId() == null ? Set.of() : Set.of(dataScope.deptId());
        }
        return accessControlService.expandDeptIds(tenantId, dataScope.deptIds());
    }

    private void syncManagerMember(ScmProject project, Long managerId) {
        if (project == null || managerId == null || managerId <= 0) {
            return;
        }
        if (memberService.count(new LambdaQueryWrapper<ScmProjectMember>()
                .eq(ScmProjectMember::getProjectId, project.getId())
                .eq(ScmProjectMember::getUserId, managerId)) > 0) {
            return;
        }
        SysUser managerUser = userService.getById(managerId);
        if (managerUser == null || !Objects.equals(managerUser.getTenantId(), project.getTenantId())) {
            return;
        }
        ScmProjectMember member = new ScmProjectMember();
        member.setTenantId(project.getTenantId());
        member.setProjectId(project.getId());
        member.setUserId(managerId);
        member.setMemberRole("项目负责人");
        member.setDutyDesc("负责项目整体推进与资源协调");
        member.setJoinedOn(project.getStartDate() == null ? LocalDate.now() : project.getStartDate());
        member.setMobile(trimToNull(managerUser.getMobile()));
        member.setSort(0);
        member.setDeleted(0);
        memberService.save(member);
    }

    private Map<Long, List<ScmProjectMember>> membersByProject(Collection<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return Map.of();
        }
        return memberService.list(new LambdaQueryWrapper<ScmProjectMember>()
                        .in(ScmProjectMember::getProjectId, projectIds)
                        .orderByAsc(ScmProjectMember::getSort)
                        .orderByAsc(ScmProjectMember::getId))
                .stream()
                .collect(Collectors.groupingBy(ScmProjectMember::getProjectId, LinkedHashMap::new, Collectors.toList()));
    }

    private Map<Long, Set<Long>> memberUserIdsByProject(Collection<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return Map.of();
        }
        return memberService.list(new LambdaQueryWrapper<ScmProjectMember>()
                        .in(ScmProjectMember::getProjectId, projectIds))
                .stream()
                .collect(Collectors.groupingBy(ScmProjectMember::getProjectId,
                        Collectors.mapping(ScmProjectMember::getUserId, Collectors.toCollection(LinkedHashSet::new))));
    }

    private Map<String, Object> toProjectRow(ScmProject project, List<ScmProjectMember> members, Map<Long, SysUser> userMap) {
        List<String> memberNames = members.stream()
                .map(member -> displayName(userMap.get(member.getUserId())))
                .filter(name -> !name.isBlank() && !"-".equals(name))
                .distinct()
                .toList();
        LinkedHashMap<String, Object> row = new LinkedHashMap<>();
        row.put("id", project.getId());
        row.put("name", project.getName());
        row.put("shortName", safe(project.getShortName()));
        row.put("code", project.getCode());
        row.put("status", safe(project.getStatus()));
        row.put("stage", safe(project.getStage()));
        row.put("projectType", safe(project.getProjectType()));
        row.put("customerName", safe(project.getCustomerName()));
        row.put("region", safe(project.getRegion()));
        row.put("progressPercent", project.getProgressPercent() == null ? 0 : project.getProgressPercent());
        row.put("riskLevel", safe(project.getRiskLevel()));
        row.put("location", safe(project.getLocation()));
        row.put("managerId", project.getManagerId() == null ? 0L : project.getManagerId());
        row.put("managerName", displayName(userMap.get(project.getManagerId())));
        row.put("memberCount", memberNames.size());
        row.put("memberNames", String.join("、", memberNames));
        row.put("startDate", project.getStartDate());
        row.put("plannedEndDate", project.getPlannedEndDate());
        row.put("relatedFormCount", parseLongList(project.getRelatedFormIdsJson()).size());
        row.put("relatedProcessCount", parseLongList(project.getRelatedProcessIdsJson()).size());
        row.put("createTime", project.getCreateTime());
        row.put("updateTime", project.getUpdateTime());
        return row;
    }

    private List<Map<String, Object>> projectFormTemplates(Long tenantId) {
        Long userId = accessControlService.currentUser().map(SysUser::getId).orElse(null);
        return formDefinitionService.list(new LambdaQueryWrapper<WfFormDefinition>()
                        .eq(WfFormDefinition::getTenantId, tenantId)
                        .eq(WfFormDefinition::getEnabled, true)
                        .orderByDesc(WfFormDefinition::getUpdateTime)
                        .orderByDesc(WfFormDefinition::getId))
                .stream()
                .filter(item -> formVisibleToCurrentUser(item, userId))
                .map(item -> linkedMap(
                        "id", item.getId(),
                        "name", item.getName(),
                        "code", item.getCode(),
                        "bizType", safe(item.getBizType()),
                        "category", safe(item.getCategory()),
                        "renderMode", safe(item.getRenderMode()),
                        "approvalEnabled", Boolean.TRUE.equals(item.getApprovalEnabled()),
                        "processId", item.getProcessId() == null ? 0L : item.getProcessId()
                ))
                .toList();
    }

    private List<Map<String, Object>> projectProcessTemplates(Long tenantId) {
        Map<Long, WfFormDefinition> formMap = formDefinitionService.list(new LambdaQueryWrapper<WfFormDefinition>()
                        .eq(WfFormDefinition::getTenantId, tenantId)
                        .eq(WfFormDefinition::getEnabled, true))
                .stream()
                .collect(Collectors.toMap(WfFormDefinition::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
        Long userId = accessControlService.currentUser().map(SysUser::getId).orElse(null);
        return processDefinitionService.list(new LambdaQueryWrapper<WfProcessDefinition>()
                        .eq(WfProcessDefinition::getTenantId, tenantId)
                        .eq(WfProcessDefinition::getEnabled, true)
                        .orderByDesc(WfProcessDefinition::getUpdateTime)
                        .orderByDesc(WfProcessDefinition::getId))
                .stream()
                .filter(item -> {
                    WfFormDefinition form = formMap.get(item.getFormId());
                    return form != null && formVisibleToCurrentUser(form, userId);
                })
                .map(item -> linkedMap(
                        "id", item.getId(),
                        "name", item.getName(),
                        "code", item.getCode(),
                        "bizType", safe(item.getBizType()),
                        "formId", item.getFormId(),
                        "formName", Optional.ofNullable(formMap.get(item.getFormId())).map(WfFormDefinition::getName).orElse("-")
                ))
                .toList();
    }

    private List<Map<String, Object>> projectAssociatedForms(ScmProject project) {
        List<Long> ids = parseLongList(project.getRelatedFormIdsJson());
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, WfProcessDefinition> processMap = processDefinitionService.list(new LambdaQueryWrapper<WfProcessDefinition>()
                        .eq(WfProcessDefinition::getTenantId, project.getTenantId()))
                .stream()
                .collect(Collectors.toMap(WfProcessDefinition::getId, item -> item, (left, right) -> right, LinkedHashMap::new));
        Long userId = accessControlService.currentUser().map(SysUser::getId).orElse(null);
        return formDefinitionService.listByIds(ids).stream()
                .filter(item -> Objects.equals(item.getTenantId(), project.getTenantId()))
                .filter(item -> formVisibleToCurrentUser(item, userId))
                .sorted(Comparator.comparing(item -> ids.indexOf(item.getId())))
                .map(item -> {
                    WfProcessDefinition process = item.getProcessId() == null ? null : processMap.get(item.getProcessId());
                    return linkedMap(
                            "id", item.getId(),
                            "name", item.getName(),
                            "code", item.getCode(),
                            "bizType", safe(item.getBizType()),
                            "category", safe(item.getCategory()),
                            "renderMode", safe(item.getRenderMode()),
                            "approvalEnabled", Boolean.TRUE.equals(item.getApprovalEnabled()),
                            "processId", item.getProcessId() == null ? 0L : item.getProcessId(),
                            "processName", process == null ? "" : safe(process.getName())
                    );
                })
                .toList();
    }

    private List<Map<String, Object>> projectAssociatedProcesses(ScmProject project) {
        List<Long> ids = parseLongList(project.getRelatedProcessIdsJson());
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, WfFormDefinition> formMap = formDefinitionService.list(new LambdaQueryWrapper<WfFormDefinition>()
                        .eq(WfFormDefinition::getTenantId, project.getTenantId()))
                .stream()
                .collect(Collectors.toMap(WfFormDefinition::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
        Long userId = accessControlService.currentUser().map(SysUser::getId).orElse(null);
        return processDefinitionService.listByIds(ids).stream()
                .filter(item -> Objects.equals(item.getTenantId(), project.getTenantId()))
                .filter(item -> {
                    WfFormDefinition form = formMap.get(item.getFormId());
                    return form != null && formVisibleToCurrentUser(form, userId);
                })
                .sorted(Comparator.comparing(item -> ids.indexOf(item.getId())))
                .map(item -> linkedMap(
                        "id", item.getId(),
                        "name", item.getName(),
                        "code", item.getCode(),
                        "bizType", safe(item.getBizType()),
                        "formId", item.getFormId(),
                        "formName", Optional.ofNullable(formMap.get(item.getFormId())).map(WfFormDefinition::getName).orElse("-")
                ))
                .toList();
    }

    private boolean formVisibleToCurrentUser(WfFormDefinition form, Long userId) {
        if (form == null) {
            return false;
        }
        if (accessControlService.hasPermission("form:manage") || accessControlService.hasPermission("workflow:manage")) {
            return true;
        }
        if (userId == null) {
            return false;
        }
        if (Objects.equals(form.getManagerId(), userId)) {
            return true;
        }
        List<Long> visibleMemberIds = parseLongList(form.getVisibleMemberIdsJson());
        return visibleMemberIds.isEmpty() || visibleMemberIds.contains(userId);
    }

    private List<Long> parseLongList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private String writeLongList(List<Long> values) {
        try {
            return objectMapper.writeValueAsString(values == null ? List.of() : values.stream().filter(Objects::nonNull).distinct().toList());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("write project relation json failed", e);
        }
    }

    private boolean matchesMemberFilter(List<ScmProjectMember> members, Map<Long, SysUser> userMap, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String value = keyword.trim().toLowerCase();
        return members.stream()
                .map(member -> displayName(userMap.get(member.getUserId())))
                .map(String::toLowerCase)
                .anyMatch(name -> name.contains(value));
    }

    private boolean projectVisible(ScmProject project, AccessControlService.DataScope dataScope, Set<Long> memberUserIds) {
        if (project == null || dataScope == null || !dataScope.tenantAllowed()) {
            return false;
        }
        if (dataScope.tenantWide()) {
            return true;
        }
        Long currentUserId = dataScope.userId();
        if (currentUserId != null && (Objects.equals(project.getManagerId(), currentUserId) || memberUserIds.contains(currentUserId))) {
            return true;
        }
        if (dataScope.selfOnly()) {
            return false;
        }
        return project.getDeptId() != null && dataScope.deptIds().contains(project.getDeptId());
    }

    private boolean projectEditable(ScmProject project) {
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(project.getTenantId());
        Set<Long> memberUserIds = memberUserIdsByProject(List.of(project.getId())).getOrDefault(project.getId(), Set.of());
        return projectVisible(project, dataScope, memberUserIds);
    }

    private Map<Long, SysUser> userMapByIds(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = userIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return userService.listByIds(ids).stream().collect(Collectors.toMap(SysUser::getId, user -> user));
    }

    private void appendLog(ScmProject project, String actionType, String actionLabel, String content) {
        ScmProjectLog log = new ScmProjectLog();
        log.setTenantId(project.getTenantId());
        log.setProjectId(project.getId());
        log.setActionType(actionType);
        log.setActionLabel(actionLabel);
        log.setContent(content);
        accessControlService.currentUser().ifPresent(user -> {
            log.setOperatorId(user.getId());
            log.setOperatorName(displayName(user));
        });
        if (log.getOperatorName() == null || log.getOperatorName().isBlank()) {
            log.setOperatorName("系统");
        }
        logService.save(log);
    }

    private List<Map<String, Object>> buildDeptTree(List<SysDept> depts) {
        Map<Long, List<SysDept>> grouped = depts.stream().collect(Collectors.groupingBy(dept -> Optional.ofNullable(dept.getParentId()).orElse(0L)));
        return buildDeptChildren(grouped, 0L);
    }

    private List<Map<String, Object>> buildDeptChildren(Map<Long, List<SysDept>> grouped, Long parentId) {
        return grouped.getOrDefault(parentId, List.of()).stream().<Map<String, Object>>map(dept -> {
            LinkedHashMap<String, Object> node = new LinkedHashMap<>();
            node.put("id", dept.getId());
            node.put("parentId", dept.getParentId());
            node.put("name", dept.getName());
            node.put("enabled", Boolean.TRUE.equals(dept.getEnabled()));
            node.put("children", buildDeptChildren(grouped, dept.getId()));
            return node;
        }).collect(Collectors.toList());
    }

    private Map<String, Object> toLogRow(ScmProjectLog log) {
        LinkedHashMap<String, Object> row = new LinkedHashMap<>();
        row.put("id", log.getId());
        row.put("actionType", safe(log.getActionType()));
        row.put("actionLabel", safe(log.getActionLabel()));
        row.put("content", safe(log.getContent()));
        row.put("operatorName", safe(log.getOperatorName()));
        row.put("createTime", log.getCreateTime());
        return row;
    }

    private String tenantName(Long tenantId) {
        if (tenantId == null) {
            return "-";
        }
        SysTenant tenant = tenantService.getOne(new LambdaQueryWrapper<SysTenant>()
                .eq(SysTenant::getTenantId, tenantId)
                .last("limit 1"));
        return tenant == null ? "-" : tenant.getName();
    }

    private String tenantDirectLabel(Long tenantId) {
        if (tenantId == null || tenantId <= 0) {
            return "租户直属";
        }
        SysTenant tenant = tenantService.getOne(new LambdaQueryWrapper<SysTenant>()
                .eq(SysTenant::getTenantId, tenantId)
                .last("limit 1"));
        String tenantName = tenant == null ? "" : safe(tenant.getName());
        return tenantName.isBlank() ? "租户直属" : tenantName + "（直属）";
    }

    private boolean ensureTenantAccessible(Long tenantId) {
        return accessControlService.accessibleTenants().stream().anyMatch(tenant -> Objects.equals(tenant.getId(), tenantId));
    }

    private boolean matchesKeyword(ScmProject project, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String value = keyword.trim().toLowerCase();
        return safe(project.getName()).toLowerCase().contains(value)
                || safe(project.getCode()).toLowerCase().contains(value)
                || safe(project.getLocation()).toLowerCase().contains(value)
                || safe(project.getShortName()).toLowerCase().contains(value)
                || safe(project.getCustomerName()).toLowerCase().contains(value);
    }

    private boolean matchesText(String source, String target) {
        if (target == null || target.isBlank()) {
            return true;
        }
        return safe(source).toLowerCase().contains(target.trim().toLowerCase());
    }

    private boolean matchesExact(String source, String target) {
        if (target == null || target.isBlank()) {
            return true;
        }
        return safe(source).equalsIgnoreCase(target.trim());
    }

    private long daysSince(LocalDate startDate) {
        if (startDate == null) {
            return 0L;
        }
        return Math.max(0L, ChronoUnit.DAYS.between(startDate, LocalDate.now()) + 1);
    }

    private long daysToDeadline(LocalDate deadline) {
        if (deadline == null) {
            return 0L;
        }
        return ChronoUnit.DAYS.between(LocalDate.now(), deadline);
    }

    private Long currentTenantId() {
        Long tenantId = TenantContext.getTenantId();
        return tenantId == null ? AccessControlService.DEFAULT_PLATFORM_TENANT_ID : tenantId;
    }

    private String displayName(SysUser user) {
        if (user == null) {
            return "-";
        }
        String realName = safe(user.getRealName());
        if (!realName.isBlank()) {
            return realName;
        }
        return safe(user.getUsername());
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String defaultIfBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private List<Map<String, String>> projectOptions(String typeCode, List<Map<String, String>> fallback) {
        List<Map<String, String>> options = optionService.listByTypeCodes(List.of(typeCode), false).stream()
                .map(item -> option(item.getItemValue(), item.getItemLabel()))
                .toList();
        return options.isEmpty() ? fallback : options;
    }

    private Set<String> optionValues(String typeCode, List<Map<String, String>> fallback) {
        Set<String> values = optionService.enabledValues(typeCode);
        if (!values.isEmpty()) {
            return values;
        }
        return fallback.stream().map(item -> item.get("value")).filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Map<String, Object> linkedMap(Object... keyValues) {
        if (keyValues.length % 2 != 0) {
            throw new IllegalArgumentException("keyValues length must be even");
        }
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        for (int index = 0; index < keyValues.length; index += 2) {
            result.put(String.valueOf(keyValues[index]), keyValues[index + 1]);
        }
        return result;
    }

    private Map<String, Object> ok(Map<String, Object> data) {
        return Map.of("code", 200, "msg", "ok", "data", data);
    }

    private Map<String, Object> fail(String msg) {
        return Map.of("code", 400, "msg", msg, "data", Map.of());
    }

    private static Map<String, String> option(String value, String label) {
        return Map.of("value", value, "label", label);
    }

    public record ProjectUpsertReq(
            @NotNull Long deptId,
            Long managerId,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 100) String shortName,
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{2,64}$", message = "项目编码仅支持字母数字中划线下划线") String code,
            @Size(max = 255) String location,
            @Size(max = 120) String customerName,
            @NotBlank String projectType,
            @Size(max = 120) String region,
            @NotBlank String status,
            @NotBlank String stage,
            @NotNull @Min(0) @Max(100) Integer progressPercent,
            @NotBlank String riskLevel,
            String overview,
            @DecimalMin(value = "0.00") BigDecimal contractAmount,
            @Size(max = 200) String constructionUnit,
            @Size(max = 200) String supervisionUnit,
            @Size(max = 200) String builderUnit,
            LocalDate startDate,
            LocalDate plannedEndDate,
            LocalDate actualEndDate,
            @Min(0) Integer safeDays,
            List<Long> relatedFormIds,
            List<Long> relatedProcessIds
    ) {
    }

    public record ProgressReq(
            LocalDate progressDate,
            @NotNull @Min(0) @Max(100) Integer progressPercent,
            @NotBlank String stage,
            @NotBlank @Size(max = 500) String summary,
            String riskLevel,
            @Min(0) Integer issueCount
    ) {
    }

    public record MemberReq(
            @NotNull Long userId,
            @NotBlank @Size(max = 64) String memberRole,
            @Size(max = 255) String dutyDesc,
            LocalDate joinedOn,
            @Pattern(regexp = "^(|\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile,
            Integer sort
    ) {
    }
}
