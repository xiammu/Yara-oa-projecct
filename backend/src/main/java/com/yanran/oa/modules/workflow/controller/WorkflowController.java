package com.yanran.oa.modules.workflow.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yanran.oa.common.security.AuditOperation;
import com.yanran.oa.common.security.RequirePermission;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.project.entity.ScmProject;
import com.yanran.oa.modules.project.entity.ScmProjectLog;
import com.yanran.oa.modules.project.entity.ScmProjectMember;
import com.yanran.oa.modules.project.service.ScmProjectLogService;
import com.yanran.oa.modules.project.service.ScmProjectMemberService;
import com.yanran.oa.modules.project.service.ScmProjectService;
import com.yanran.oa.modules.system.entity.SysDept;
import com.yanran.oa.modules.system.entity.SysOption;
import com.yanran.oa.modules.system.entity.SysRole;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.entity.SysUser;
import com.yanran.oa.modules.system.entity.SysUserRole;
import com.yanran.oa.modules.system.service.SysDeptService;
import com.yanran.oa.modules.system.service.SysOptionService;
import com.yanran.oa.modules.system.service.SysRoleService;
import com.yanran.oa.modules.system.service.SysTenantService;
import com.yanran.oa.modules.system.service.SysUserRoleService;
import com.yanran.oa.modules.system.service.SysUserService;
import com.yanran.oa.modules.system.support.AccessControlService;
import com.yanran.oa.modules.system.support.FeatureCodeCatalog;
import com.yanran.oa.modules.workflow.entity.WfFormDefinition;
import com.yanran.oa.modules.workflow.entity.WfFormRecord;
import com.yanran.oa.modules.workflow.entity.WfApprovalConfig;
import com.yanran.oa.modules.workflow.entity.WfProcessCcRecord;
import com.yanran.oa.modules.workflow.entity.WfProcessDefinition;
import com.yanran.oa.modules.workflow.entity.WfProcessInstance;
import com.yanran.oa.modules.workflow.entity.WfProcessTask;
import com.yanran.oa.modules.workflow.service.WfFormDefinitionService;
import com.yanran.oa.modules.workflow.service.WfFormRecordService;
import com.yanran.oa.modules.workflow.service.WfApprovalConfigService;
import com.yanran.oa.modules.workflow.service.WfProcessCcRecordService;
import com.yanran.oa.modules.workflow.service.WfProcessDefinitionService;
import com.yanran.oa.modules.workflow.service.WfProcessInstanceService;
import com.yanran.oa.modules.workflow.service.WfProcessTaskService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api")
@Validated
public class WorkflowController {
    private static final Set<String> BIZ_TYPES = Set.of(
            "GENERAL", "LEAVE", "OVERTIME", "EXPENSE",
            "SAFETY_CHECK", "HAZARD_RECTIFY", "MATERIAL_REVIEW", "HAZARD_CUSTOM"
    );
    private static final Set<String> SAFETY_BIZ_TYPES = Set.of("SAFETY_CHECK", "HAZARD_RECTIFY", "MATERIAL_REVIEW", "HAZARD_CUSTOM");
    private static final Set<String> RENDER_MODES = Set.of("FORM", "TABLE", "FORM_TABLE");
    private static final Set<String> CONTROL_TYPES = Set.of(
            "INPUT", "TEXTAREA", "NUMBER", "AMOUNT", "SELECT", "MULTI_SELECT",
            "RADIO", "CHECKBOX", "SWITCH", "DATE", "DATETIME", "USER", "DEPT", "RICH_TABLE"
    );
    private static final Set<String> OPTION_CONTROL_TYPES = Set.of("SELECT", "MULTI_SELECT", "RADIO", "CHECKBOX");
    private static final Set<String> NODE_TYPES = Set.of("START", "APPROVAL", "CONDITION", "END");
    private static final Set<String> APPROVER_TYPES = Set.of("USER", "ROLE", "DEPT", "INITIATOR", "DEPT_MANAGER", "MULTI_LEVEL_DEPT_MANAGER");
    private static final Set<String> APPROVAL_MODES = Set.of("ANY_ONE", "ALL");
    private static final Set<String> CONDITION_OPERATORS = Set.of(">", ">=", "<", "<=", "=", "!=", "CONTAINS", "NOT_CONTAINS");
    private static final Set<String> DYNAMIC_SOURCE_TYPES = Set.of("STATIC", "BIZ");
    private static final Set<String> DYNAMIC_SOURCE_CODES = Set.of("LEAVE_TYPE", "PROJECT", "DEPT", "EXPENSE_TYPE");
    private static final Set<String> APPROVAL_MODULE_CODES = Set.of("GENERAL", "HR", "FINANCE", "SAFETY", "PROJECT", "DICT");
    private static final DateTimeFormatter SERIAL_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final WfFormDefinitionService formDefinitionService;
    private final WfFormRecordService formRecordService;
    private final WfApprovalConfigService approvalConfigService;
    private final WfProcessDefinitionService processDefinitionService;
    private final WfProcessInstanceService processInstanceService;
    private final WfProcessTaskService processTaskService;
    private final WfProcessCcRecordService processCcRecordService;
    private final SysUserService userService;
    private final SysRoleService roleService;
    private final SysDeptService deptService;
    private final SysTenantService tenantService;
    private final SysUserRoleService userRoleService;
    private final SysOptionService optionService;
    private final ScmProjectService projectService;
    private final ScmProjectMemberService projectMemberService;
    private final ScmProjectLogService projectLogService;
    private final AccessControlService accessControlService;
    private final ObjectMapper objectMapper;
    private final Map<Long, Object> approvalConfigBootstrapLocks = new ConcurrentHashMap<>();

    public WorkflowController(
            WfFormDefinitionService formDefinitionService,
            WfFormRecordService formRecordService,
            WfApprovalConfigService approvalConfigService,
            WfProcessDefinitionService processDefinitionService,
            WfProcessInstanceService processInstanceService,
            WfProcessTaskService processTaskService,
            WfProcessCcRecordService processCcRecordService,
            SysUserService userService,
            SysRoleService roleService,
            SysDeptService deptService,
            SysTenantService tenantService,
            SysUserRoleService userRoleService,
            SysOptionService optionService,
            ScmProjectService projectService,
            ScmProjectMemberService projectMemberService,
            ScmProjectLogService projectLogService,
            AccessControlService accessControlService,
            ObjectMapper objectMapper
    ) {
        this.formDefinitionService = formDefinitionService;
        this.formRecordService = formRecordService;
        this.approvalConfigService = approvalConfigService;
        this.processDefinitionService = processDefinitionService;
        this.processInstanceService = processInstanceService;
        this.processTaskService = processTaskService;
        this.processCcRecordService = processCcRecordService;
        this.userService = userService;
        this.roleService = roleService;
        this.deptService = deptService;
        this.tenantService = tenantService;
        this.userRoleService = userRoleService;
        this.optionService = optionService;
        this.projectService = projectService;
        this.projectMemberService = projectMemberService;
        this.projectLogService = projectLogService;
        this.accessControlService = accessControlService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/forms/lookup")
    @RequirePermission(value = {"form:manage", "workflow:start"}, any = true, message = "无权查看表单基础数据")
    public Map<String, Object> formLookup() {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, FeatureCodeCatalog.FEATURE_FORM_ENGINE, "表单引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        List<String> categories = formDefinitionService.list(new LambdaQueryWrapper<WfFormDefinition>()
                        .eq(WfFormDefinition::getTenantId, tenantId)
                        .orderByAsc(WfFormDefinition::getId))
                .stream()
                .map(WfFormDefinition::getCategory)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(category -> !category.isBlank())
                .distinct()
                .toList();
        List<Map<String, Object>> processTemplates = accessControlService.featureDisabledMessage(tenantId, FeatureCodeCatalog.FEATURE_WORKFLOW_ENGINE, "流程引擎") == null
                ? processDefinitionService.list(new LambdaQueryWrapper<WfProcessDefinition>()
                                .eq(WfProcessDefinition::getTenantId, tenantId)
                                .eq(WfProcessDefinition::getEnabled, true)
                                .orderByDesc(WfProcessDefinition::getUpdateTime)
                                .orderByDesc(WfProcessDefinition::getId))
                        .stream()
                        .map(item -> linkedMap(
                                "id", item.getId(),
                                "formId", item.getFormId(),
                                "name", item.getName(),
                                "code", item.getCode(),
                                "bizType", safe(item.getBizType()),
                                "description", safe(item.getDescription())
                        ))
                        .toList()
                : List.of();
        return ok(Map.of(
                "bizTypes", List.of(
                        option("GENERAL", "通用流程"),
                        option("LEAVE", "请假审批"),
                        option("OVERTIME", "加班审批"),
                        option("EXPENSE", "报销审批"),
                        option("SAFETY_CHECK", "安全检查"),
                        option("HAZARD_RECTIFY", "隐患整改"),
                        option("MATERIAL_REVIEW", "材料报审"),
                        option("HAZARD_CUSTOM", "隐患排查配置")
                ),
                "renderModes", List.of(
                        option("FORM", "表单模式"),
                        option("TABLE", "表格模式"),
                        option("FORM_TABLE", "表单+表格")
                ),
                "controlTypes", List.of(
                        control("INPUT", "单行输入"),
                        control("TEXTAREA", "多行文本"),
                        control("NUMBER", "数字"),
                        control("AMOUNT", "金额"),
                        control("SELECT", "单选下拉"),
                        control("MULTI_SELECT", "多选下拉"),
                        control("RADIO", "单选按钮"),
                        control("CHECKBOX", "复选框"),
                        control("SWITCH", "开关"),
                        control("DATE", "日期"),
                        control("DATETIME", "日期时间"),
                        control("USER", "用户选择"),
                        control("DEPT", "部门选择"),
                        control("RICH_TABLE", "富文本表格")
                ),
                "dataSourceTypes", List.of(
                        option("STATIC", "静态选项"),
                        option("BIZ", "业务数据源")
                ),
                "dataSources", List.of(
                        option("LEAVE_TYPE", "假期类型"),
                        option("PROJECT", "项目"),
                        option("DEPT", "部门"),
                        option("EXPENSE_TYPE", "费用科目")
                ),
                "users", workflowUsers(tenantId),
                "roles", workflowRoles(tenantId),
                "depts", workflowDeptTree(tenantId),
                "categories", categories.stream().map(category -> option(category, category)).toList(),
                "processTemplates", processTemplates
        ));
    }

    @GetMapping("/forms/data-sources")
    @RequirePermission(value = {"form:manage", "workflow:start"}, any = true, message = "无权查看动态数据源")
    public Map<String, Object> formDataSources(@RequestParam String codes) {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, FeatureCodeCatalog.FEATURE_FORM_ENGINE, "表单引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        List<String> sourceCodes = splitCodes(codes);
        return ok(Map.of("sources", resolveDynamicOptions(tenantId, sourceCodes)));
    }

    @GetMapping("/forms")
    @RequirePermission(value = {"form:manage"}, message = "无权查看表单配置")
    public Map<String, Object> forms() {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, FeatureCodeCatalog.FEATURE_FORM_ENGINE, "表单引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        List<WfFormDefinition> list = formDefinitionService.list(new LambdaQueryWrapper<WfFormDefinition>()
                .eq(WfFormDefinition::getTenantId, tenantId)
                .orderByDesc(WfFormDefinition::getUpdateTime)
                .orderByDesc(WfFormDefinition::getId));
        List<WfProcessDefinition> processes = processDefinitionService.list(new LambdaQueryWrapper<WfProcessDefinition>()
                .eq(WfProcessDefinition::getTenantId, tenantId));
        Map<Long, Long> processCountMap = processes
                .stream()
                .collect(Collectors.groupingBy(WfProcessDefinition::getFormId, Collectors.counting()));
        Map<Long, WfProcessDefinition> processMap = processes.stream()
                .collect(Collectors.toMap(WfProcessDefinition::getId, item -> item, (left, right) -> right));
        Map<Long, SysUser> userMap = userMap(tenantId);
        List<Map<String, Object>> result = list.stream().map(item -> {
            List<FormFieldCfg> fields = parseFields(item.getSchemaJson());
            List<Long> visibleMemberIds = parseLongList(item.getVisibleMemberIdsJson());
            WfProcessDefinition boundProcess = processMap.get(item.getProcessId());
            return linkedMap(
                    "id", item.getId(),
                    "name", item.getName(),
                    "code", item.getCode(),
                    "bizType", safe(item.getBizType()),
                    "renderMode", safe(item.getRenderMode()),
                    "category", safe(item.getCategory()),
                    "approvalEnabled", Boolean.TRUE.equals(item.getApprovalEnabled()),
                    "processId", item.getProcessId() == null ? 0L : item.getProcessId(),
                    "processName", boundProcess == null ? "" : safe(boundProcess.getName()),
                    "managerId", item.getManagerId() == null ? 0L : item.getManagerId(),
                    "managerName", formManagerName(item, userMap),
                    "visibleMemberCount", visibleMemberIds.size(),
                    "visibleMemberNames", visibleMemberIds.stream()
                            .map(userMap::get)
                            .filter(Objects::nonNull)
                            .map(this::displayName)
                            .toList(),
                    "description", safe(item.getDescription()),
                    "enabled", Boolean.TRUE.equals(item.getEnabled()),
                    "fieldCount", fields.size(),
                    "processCount", processCountMap.getOrDefault(item.getId(), 0L),
                    "createTime", item.getCreateTime(),
                    "updateTime", item.getUpdateTime()
            );
        }).toList();
        return ok(Map.of("list", result));
    }

    @GetMapping("/forms/{id}")
    @RequirePermission(value = {"form:manage"}, message = "无权查看表单详情")
    public Map<String, Object> formDetail(@PathVariable Long id) {
        WfFormDefinition form = formDefinitionService.getById(id);
        if (!formAccessible(form)) {
            return fail("表单不存在");
        }
        String featureMessage = accessControlService.featureDisabledMessage(form.getTenantId(), FeatureCodeCatalog.FEATURE_FORM_ENGINE, "表单引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        return ok(Map.of("detail", toFormDetail(form, form.getSchemaJson())));
    }

    @PostMapping("/forms")
    @Transactional
    @RequirePermission(value = {"form:create"}, message = "无权新增表单")
    @AuditOperation(module = "workflow", action = "create-form", name = "新增表单", bizType = "FORM", permission = "form:create")
    public Map<String, Object> createForm(@Valid @RequestBody FormReq req) {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, FeatureCodeCatalog.FEATURE_FORM_ENGINE, "表单引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        String quotaMessage = accessControlService.quotaExceededMessage(
                tenantId,
                "FORM",
                formDefinitionService.count(new LambdaQueryWrapper<WfFormDefinition>().eq(WfFormDefinition::getTenantId, tenantId)) + 1
        );
        if (quotaMessage != null) {
            return fail(quotaMessage);
        }
        String message = validateFormReq(tenantId, req, null);
        if (message != null) {
            return fail(message);
        }
        WfFormDefinition form = new WfFormDefinition();
        form.setTenantId(tenantId);
        fillForm(form, req);
        form.setDeleted(0);
        formDefinitionService.save(form);
        return ok(Map.of("id", form.getId()));
    }

    @PutMapping("/forms/{id}")
    @Transactional
    @RequirePermission(value = {"form:update"}, message = "无权编辑表单")
    @AuditOperation(module = "workflow", action = "update-form", name = "编辑表单", bizType = "FORM", permission = "form:update")
    public Map<String, Object> updateForm(@PathVariable Long id, @Valid @RequestBody FormReq req) {
        WfFormDefinition form = formDefinitionService.getById(id);
        if (!formAccessible(form)) {
            return fail("表单不存在");
        }
        String featureMessage = accessControlService.featureDisabledMessage(form.getTenantId(), FeatureCodeCatalog.FEATURE_FORM_ENGINE, "表单引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        String message = validateFormReq(form.getTenantId(), req, id);
        if (message != null) {
            return fail(message);
        }
        fillForm(form, req);
        formDefinitionService.updateById(form);
        if (!Boolean.TRUE.equals(req.approvalEnabled())) {
            formDefinitionService.update(new LambdaUpdateWrapper<WfFormDefinition>()
                    .eq(WfFormDefinition::getId, id)
                    .set(WfFormDefinition::getProcessId, null));
        }
        return ok(Map.of());
    }

    @DeleteMapping("/forms/{id}")
    @Transactional
    @RequirePermission(value = {"form:delete"}, message = "无权删除表单")
    @AuditOperation(module = "workflow", action = "delete-form", name = "删除表单", bizType = "FORM", permission = "form:delete")
    public Map<String, Object> deleteForm(@PathVariable Long id) {
        WfFormDefinition form = formDefinitionService.getById(id);
        if (!formAccessible(form)) {
            return fail("表单不存在");
        }
        String featureMessage = accessControlService.featureDisabledMessage(form.getTenantId(), FeatureCodeCatalog.FEATURE_FORM_ENGINE, "表单引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        if (processDefinitionService.count(new LambdaQueryWrapper<WfProcessDefinition>()
                .eq(WfProcessDefinition::getFormId, id)) > 0) {
            return fail("表单已关联流程，无法删除");
        }
        formDefinitionService.removeById(id);
        return ok(Map.of());
    }

    @PutMapping("/forms/{id}/status")
    @RequirePermission(value = {"form:update"}, message = "无权更新表单状态")
    @AuditOperation(module = "workflow", action = "status-form", name = "变更表单状态", bizType = "FORM", permission = "form:update")
    public Map<String, Object> formStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        WfFormDefinition form = formDefinitionService.getById(id);
        if (!formAccessible(form)) {
            return fail("表单不存在");
        }
        String featureMessage = accessControlService.featureDisabledMessage(form.getTenantId(), FeatureCodeCatalog.FEATURE_FORM_ENGINE, "表单引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        form.setEnabled(req.enabled());
        formDefinitionService.updateById(form);
        return ok(Map.of());
    }

    @GetMapping("/forms/{id}/records")
    @RequirePermission(value = {"form:record:view", "workflow:instance:view"}, any = true, message = "无权查看表单数据")
    public Map<String, Object> formRecords(@PathVariable Long id) {
        WfFormDefinition form = formDefinitionService.getById(id);
        if (!formAccessible(form)) {
            return fail("表单不存在");
        }
        String featureMessage = accessControlService.featureDisabledMessage(form.getTenantId(), FeatureCodeCatalog.FEATURE_FORM_ENGINE, "表单引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        List<FormFieldCfg> liveFields = parseFields(form.getSchemaJson());
        Set<Long> visibleUsers = accessControlService.visibleUserIds(form.getTenantId());
        List<WfFormRecord> records = formRecordService.list(new LambdaQueryWrapper<WfFormRecord>()
                .eq(WfFormRecord::getFormId, id)
                .orderByDesc(WfFormRecord::getCreateTime)
                .orderByDesc(WfFormRecord::getId));
        List<Map<String, Object>> list = records.stream()
                .filter(record -> visibleUsers.contains(record.getCreatedBy()) || Objects.equals(record.getCreatedBy(), currentUserId()))
                .map(record -> {
                    List<FormFieldCfg> recordFields = parseFields(record.getSchemaJson());
                    return toRecordRow(record, recordFields.isEmpty() ? liveFields : recordFields);
                })
                .toList();
        return ok(Map.of(
                "fields", liveFields.stream().filter(field -> bool(field.tableVisible(), true)).map(this::toFieldMap).toList(),
                "list", list
        ));
    }

    @PostMapping("/forms/{id}/records")
    @Transactional
    @RequirePermission(value = {"workflow:start"}, message = "无权提交表单数据")
    public Map<String, Object> submitRecord(@PathVariable Long id, @Valid @RequestBody RecordSubmitReq req) {
        WfFormDefinition form = formDefinitionService.getById(id);
        if (!formAccessible(form) || !Boolean.TRUE.equals(form.getEnabled()) || !formVisibleToCurrentUser(form)) {
            return fail("表单不可提交");
        }
        String featureMessage = accessControlService.featureDisabledMessage(form.getTenantId(), FeatureCodeCatalog.FEATURE_FORM_ENGINE, "表单引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        List<FormFieldCfg> fields = parseFields(form.getSchemaJson());
        WfApprovalConfig approvalConfig = approvalConfigByForm(form.getTenantId(), form.getId());
        List<FormFieldCfg> allowedFields = applyApprovalFieldPermissions(fields, approvalConfig, form.getId());
        ScmProject project = resolveProjectContext(req.projectId());
        if (req.projectId() != null && project == null) {
            return fail("项目上下文不存在或无权访问");
        }
        Map<String, Object> submitData = mergeProjectContext(fields, req.data(), project);
        String fieldAccessMessage = validateApprovalFieldAccess(allowedFields, submitData);
        if (fieldAccessMessage != null) {
            return fail(fieldAccessMessage);
        }
        submitData = sanitizeApprovalData(allowedFields, submitData);
        String message = validateRecordData(allowedFields, submitData);
        if (message != null) {
            return fail(message);
        }
        if (Boolean.TRUE.equals(form.getApprovalEnabled())) {
            String approvalFeatureMessage = accessControlService.featureDisabledMessage(form.getTenantId(), "APPROVAL_CENTER", "审批中心");
            if (approvalFeatureMessage != null) {
                return fail(approvalFeatureMessage);
            }
            String accessMessage = validateApprovalSubmitAccess(approvalConfig);
            if (accessMessage != null) {
                return fail(accessMessage);
            }
            WfProcessDefinition process = boundProcessDefinition(form);
            if (process == null || !Boolean.TRUE.equals(process.getEnabled())) {
                return fail("当前表单未绑定可用审批流程");
            }
            Map<String, Object> result = startProcessInternal(process, form, req.title(), submitData);
            appendProjectLaunchLog(project, form, true, req.title(), result);
            return result;
        }
        WfFormRecord record = saveStandaloneRecord(form, req.title(), submitData, fields, "COMPLETED");
        appendProjectLaunchLog(project, form, false, req.title(), Map.of("id", record.getId()));
        return ok(Map.of(
                "id", record.getId(),
                "sourceType", "RECORD",
                "requiresApproval", false
        ));
    }

    @GetMapping("/processes/lookup")
    @RequirePermission(value = {"workflow:manage", "workflow:start"}, any = true, message = "无权查看流程基础数据")
    public Map<String, Object> processLookup() {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, FeatureCodeCatalog.FEATURE_WORKFLOW_ENGINE, "流程引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        List<Map<String, Object>> forms = formDefinitionService.list(new LambdaQueryWrapper<WfFormDefinition>()
                        .eq(WfFormDefinition::getTenantId, tenantId)
                        .eq(WfFormDefinition::getEnabled, true)
                        .orderByAsc(WfFormDefinition::getId))
                .stream()
                .filter(this::formVisibleToCurrentUser)
                .map(item -> linkedMap(
                        "id", item.getId(),
                        "name", item.getName(),
                        "code", item.getCode(),
                        "bizType", safe(item.getBizType()),
                        "renderMode", safe(item.getRenderMode()),
                        "category", safe(item.getCategory()),
                        "managerId", item.getManagerId() == null ? 0L : item.getManagerId(),
                        "fields", parseFields(item.getSchemaJson()).stream().map(this::toFieldMap).toList()
                ))
                .toList();
        return ok(Map.of(
                "forms", forms,
                "users", workflowUsers(tenantId),
                "roles", workflowRoles(tenantId),
                "depts", workflowDeptTree(tenantId),
                "nodeTypes", List.of(option("APPROVAL", "审批节点"), option("CONDITION", "条件分支")),
                "approverTypes", List.of(
                        option("USER", "指定用户"),
                        option("ROLE", "按角色"),
                        option("DEPT", "按部门"),
                        option("DEPT_MANAGER", "部门主管"),
                        option("MULTI_LEVEL_DEPT_MANAGER", "连续多级主管"),
                        option("INITIATOR", "发起人本人")
                ),
                "approvalModes", List.of(
                        option("ANY_ONE", "任一人审批"),
                        option("ALL", "会签审批")
                ),
                "conditionOperators", List.of(
                        option(">", "大于"),
                        option(">=", "大于等于"),
                        option("<", "小于"),
                        option("<=", "小于等于"),
                        option("=", "等于"),
                        option("!=", "不等于"),
                        option("CONTAINS", "包含"),
                        option("NOT_CONTAINS", "不包含")
                )
        ));
    }

    @GetMapping("/processes")
    @RequirePermission(value = {"workflow:manage"}, message = "无权查看流程定义")
    public Map<String, Object> processes() {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, FeatureCodeCatalog.FEATURE_WORKFLOW_ENGINE, "流程引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        Map<Long, String> formNameMap = formDefinitionService.list(new LambdaQueryWrapper<WfFormDefinition>()
                        .eq(WfFormDefinition::getTenantId, tenantId))
                .stream()
                .collect(Collectors.toMap(WfFormDefinition::getId, WfFormDefinition::getName));
        List<Map<String, Object>> list = processDefinitionService.list(new LambdaQueryWrapper<WfProcessDefinition>()
                        .eq(WfProcessDefinition::getTenantId, tenantId)
                        .orderByDesc(WfProcessDefinition::getUpdateTime)
                        .orderByDesc(WfProcessDefinition::getId))
                .stream()
                .map(item -> {
                    List<ProcessNodeCfg> nodes = parseNodes(item.getDesignJson());
                    long activeNodeCount = nodes.stream().filter(node -> "APPROVAL".equals(node.nodeType())).count();
                    long conditionCount = nodes.stream().filter(node -> "CONDITION".equals(node.nodeType())).count();
                    return linkedMap(
                            "id", item.getId(),
                            "name", item.getName(),
                            "code", item.getCode(),
                            "bizType", safe(item.getBizType()),
                            "description", safe(item.getDescription()),
                            "formId", item.getFormId(),
                            "formName", formNameMap.getOrDefault(item.getFormId(), "-"),
                            "enabled", Boolean.TRUE.equals(item.getEnabled()),
                            "nodeCount", activeNodeCount,
                            "conditionCount", conditionCount,
                            "createTime", item.getCreateTime(),
                            "updateTime", item.getUpdateTime()
                    );
                })
                .toList();
        return ok(Map.of("list", list));
    }

    @GetMapping("/processes/{id}")
    @RequirePermission(value = {"workflow:manage", "workflow:start"}, any = true, message = "无权查看流程详情")
    public Map<String, Object> processDetail(@PathVariable Long id) {
        WfProcessDefinition process = processDefinitionService.getById(id);
        if (!processAccessible(process)) {
            return fail("流程不存在");
        }
        String featureMessage = accessControlService.featureDisabledMessage(process.getTenantId(), FeatureCodeCatalog.FEATURE_WORKFLOW_ENGINE, "流程引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        WfFormDefinition form = formDefinitionService.getById(process.getFormId());
        if (form == null || !Objects.equals(form.getTenantId(), process.getTenantId())) {
            return fail("流程关联表单不存在");
        }
        return ok(Map.of(
                "detail", toProcessDetail(process, parseNodes(process.getDesignJson())),
                "form", toFormDetail(form, form.getSchemaJson())
        ));
    }

    @PostMapping("/processes")
    @Transactional
    @RequirePermission(value = {"workflow:create"}, message = "无权新增流程")
    @AuditOperation(module = "workflow", action = "create-process", name = "新增流程", bizType = "PROCESS", permission = "workflow:create")
    public Map<String, Object> createProcess(@Valid @RequestBody ProcessReq req) {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, FeatureCodeCatalog.FEATURE_WORKFLOW_ENGINE, "流程引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        String quotaMessage = accessControlService.quotaExceededMessage(
                tenantId,
                "PROCESS",
                processDefinitionService.count(new LambdaQueryWrapper<WfProcessDefinition>().eq(WfProcessDefinition::getTenantId, tenantId)) + 1
        );
        if (quotaMessage != null) {
            return fail(quotaMessage);
        }
        String message = validateProcessReq(tenantId, req, null);
        if (message != null) {
            return fail(message);
        }
        WfProcessDefinition process = new WfProcessDefinition();
        process.setTenantId(tenantId);
        fillProcess(process, req);
        process.setDeleted(0);
        processDefinitionService.save(process);
        return ok(Map.of("id", process.getId()));
    }

    @PutMapping("/processes/{id}")
    @Transactional
    @RequirePermission(value = {"workflow:update"}, message = "无权编辑流程")
    @AuditOperation(module = "workflow", action = "update-process", name = "编辑流程", bizType = "PROCESS", permission = "workflow:update")
    public Map<String, Object> updateProcess(@PathVariable Long id, @Valid @RequestBody ProcessReq req) {
        WfProcessDefinition process = processDefinitionService.getById(id);
        if (!processAccessible(process)) {
            return fail("流程不存在");
        }
        String featureMessage = accessControlService.featureDisabledMessage(process.getTenantId(), FeatureCodeCatalog.FEATURE_WORKFLOW_ENGINE, "流程引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        String message = validateProcessReq(process.getTenantId(), req, id);
        if (message != null) {
            return fail(message);
        }
        fillProcess(process, req);
        processDefinitionService.updateById(process);
        return ok(Map.of());
    }

    @DeleteMapping("/processes/{id}")
    @Transactional
    @RequirePermission(value = {"workflow:delete"}, message = "无权删除流程")
    @AuditOperation(module = "workflow", action = "delete-process", name = "删除流程", bizType = "PROCESS", permission = "workflow:delete")
    public Map<String, Object> deleteProcess(@PathVariable Long id) {
        WfProcessDefinition process = processDefinitionService.getById(id);
        if (!processAccessible(process)) {
            return fail("流程不存在");
        }
        String featureMessage = accessControlService.featureDisabledMessage(process.getTenantId(), FeatureCodeCatalog.FEATURE_WORKFLOW_ENGINE, "流程引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        if (processInstanceService.count(new LambdaQueryWrapper<WfProcessInstance>()
                .eq(WfProcessInstance::getProcessId, id)) > 0) {
            return fail("流程已有实例，无法删除");
        }
        if (formDefinitionService.count(new LambdaQueryWrapper<WfFormDefinition>()
                .eq(WfFormDefinition::getTenantId, process.getTenantId())
                .eq(WfFormDefinition::getApprovalEnabled, true)
                .eq(WfFormDefinition::getProcessId, id)) > 0) {
            return fail("流程已被表单绑定为审批流程，无法删除");
        }
        processDefinitionService.removeById(id);
        return ok(Map.of());
    }

    @PutMapping("/processes/{id}/status")
    @RequirePermission(value = {"workflow:update"}, message = "无权更新流程状态")
    @AuditOperation(module = "workflow", action = "status-process", name = "变更流程状态", bizType = "PROCESS", permission = "workflow:update")
    public Map<String, Object> processStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        WfProcessDefinition process = processDefinitionService.getById(id);
        if (!processAccessible(process)) {
            return fail("流程不存在");
        }
        String featureMessage = accessControlService.featureDisabledMessage(process.getTenantId(), FeatureCodeCatalog.FEATURE_WORKFLOW_ENGINE, "流程引擎");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        if (!Boolean.TRUE.equals(req.enabled()) && formDefinitionService.count(new LambdaQueryWrapper<WfFormDefinition>()
                .eq(WfFormDefinition::getTenantId, process.getTenantId())
                .eq(WfFormDefinition::getApprovalEnabled, true)
                .eq(WfFormDefinition::getProcessId, id)) > 0) {
            return fail("流程已被表单绑定为审批流程，无法停用");
        }
        process.setEnabled(req.enabled());
        processDefinitionService.updateById(process);
        return ok(Map.of());
    }

    @PostMapping("/processes/{id}/preview")
    @RequirePermission(value = {"workflow:start", "workflow:manage"}, any = true, message = "无权查看流程预览")
    public Map<String, Object> previewProcess(@PathVariable Long id, @RequestBody(required = false) ProcessPreviewReq req) {
        String featureMessage = accessControlService.featureDisabledMessage(currentTenantId(), "APPROVAL_CENTER", "审批中心");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        WfProcessDefinition process = processDefinitionService.getById(id);
        if (!processAccessible(process) || !Boolean.TRUE.equals(process.getEnabled())) {
            return fail("流程不可用");
        }
        WfFormDefinition form = formDefinitionService.getById(process.getFormId());
        if (!formAccessible(form) || !Boolean.TRUE.equals(form.getEnabled()) || !formVisibleToCurrentUser(form) || !formApprovalReady(form, process.getId())) {
            return fail("流程关联表单不可用");
        }
        List<FormFieldCfg> fields = parseFields(form.getSchemaJson());
        WfApprovalConfig approvalConfig = approvalConfigByForm(process.getTenantId(), form.getId());
        if (!approvalTemplateReadable(approvalConfig)) {
            return fail("当前账号无权查看该审批模板");
        }
        List<FormFieldCfg> allowedFields = applyApprovalFieldPermissions(fields, approvalConfig, form.getId());
        Map<String, Object> data = req == null || req.data() == null ? Map.of() : normalizeFormData(fields, req.data());
        data = sanitizeApprovalData(allowedFields, data);
        return ok(Map.of(
                "preview", previewRoute(process.getTenantId(), parseNodes(process.getDesignJson()), data, currentUserId()),
                "form", toFormDetail(form, allowedFields, parseTableLayout(form.getSchemaJson(), allowedFields))
        ));
    }

    @PostMapping("/processes/{id}/start")
    @Transactional
    @RequirePermission(value = {"workflow:start"}, message = "无权发起流程")
    @AuditOperation(module = "workflow", action = "start-process", name = "发起审批流程", bizType = "PROCESS_INSTANCE", permission = "workflow:start")
    public Map<String, Object> startProcess(@PathVariable Long id, @Valid @RequestBody ProcessStartReq req) {
        String featureMessage = accessControlService.featureDisabledMessage(currentTenantId(), "APPROVAL_CENTER", "审批中心");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        WfProcessDefinition process = processDefinitionService.getById(id);
        if (!processAccessible(process) || !Boolean.TRUE.equals(process.getEnabled())) {
            return fail("流程不可用");
        }
        WfFormDefinition form = formDefinitionService.getById(process.getFormId());
        if (!formAccessible(form) || !Boolean.TRUE.equals(form.getEnabled()) || !formVisibleToCurrentUser(form) || !formApprovalReady(form, process.getId())) {
            return fail("流程关联表单不可用");
        }
        WfApprovalConfig approvalConfig = approvalConfigByForm(process.getTenantId(), form.getId());
        String accessMessage = validateApprovalSubmitAccess(approvalConfig);
        if (accessMessage != null) {
            return fail(accessMessage);
        }
        List<FormFieldCfg> fields = parseFields(form.getSchemaJson());
        List<FormFieldCfg> allowedFields = applyApprovalFieldPermissions(fields, approvalConfig, form.getId());
        Map<String, Object> data = normalizeFormData(fields, req.data());
        String fieldAccessMessage = validateApprovalFieldAccess(allowedFields, data);
        if (fieldAccessMessage != null) {
            return fail(fieldAccessMessage);
        }
        return startProcessInternal(process, form, req.title(), sanitizeApprovalData(allowedFields, data));
    }

    @GetMapping("/workflow/tasks")
    @RequirePermission(value = {"workflow:task:view"}, message = "无权查看流程任务")
    public Map<String, Object> tasks(@RequestParam(defaultValue = "TODO") String tab) {
        Long tenantId = currentTenantId();
        Long userId = currentUserId();
        if (userId == null) {
            return ok(Map.of("list", List.of()));
        }
        Map<Long, WfProcessInstance> instanceMap = processInstanceService.list(new LambdaQueryWrapper<WfProcessInstance>()
                        .eq(WfProcessInstance::getTenantId, tenantId))
                .stream()
                .collect(Collectors.toMap(WfProcessInstance::getId, item -> item));
        List<Map<String, Object>> list = processTaskService.list(new LambdaQueryWrapper<WfProcessTask>()
                        .eq(WfProcessTask::getTenantId, tenantId)
                        .eq(WfProcessTask::getAssigneeUserId, userId)
                        .orderByDesc(WfProcessTask::getCreateTime)
                        .orderByDesc(WfProcessTask::getId))
                .stream()
                .filter(task -> "TODO".equalsIgnoreCase(tab)
                        ? "PENDING".equalsIgnoreCase(task.getStatus())
                        : !"PENDING".equalsIgnoreCase(task.getStatus()))
                .map(task -> toTaskRow(task, instanceMap.get(task.getInstanceId())))
                .toList();
        return ok(Map.of("list", list));
    }

    @PutMapping("/workflow/tasks/{id}/approve")
    @Transactional
    @RequirePermission(value = {"workflow:task:approve"}, message = "无权审批通过")
    public Map<String, Object> approve(@PathVariable Long id, @RequestBody TaskActionReq req) {
        return handleTaskAction(id, "APPROVED", req);
    }

    @PutMapping("/workflow/tasks/{id}/reject")
    @Transactional
    @RequirePermission(value = {"workflow:task:reject"}, message = "无权驳回任务")
    public Map<String, Object> reject(@PathVariable Long id, @RequestBody TaskActionReq req) {
        return handleTaskAction(id, "REJECTED", req);
    }

    @GetMapping("/workflow/instances")
    @RequirePermission(value = {"workflow:instance:view"}, message = "无权查看流程实例")
    public Map<String, Object> instances() {
        Long tenantId = currentTenantId();
        Set<Long> visibleUsers = accessControlService.visibleUserIds(tenantId);
        Long currentUserId = currentUserId();
        Map<Long, Long> pendingCount = processTaskService.list(new LambdaQueryWrapper<WfProcessTask>()
                        .eq(WfProcessTask::getTenantId, tenantId)
                        .eq(WfProcessTask::getStatus, "PENDING"))
                .stream()
                .collect(Collectors.groupingBy(WfProcessTask::getInstanceId, Collectors.counting()));
        List<Map<String, Object>> processList = processInstanceService.list(new LambdaQueryWrapper<WfProcessInstance>()
                        .eq(WfProcessInstance::getTenantId, tenantId)
                        .orderByDesc(WfProcessInstance::getCreateTime)
                        .orderByDesc(WfProcessInstance::getId))
                .stream()
                .filter(instance -> visibleUsers.contains(instance.getStarterId()) || Objects.equals(instance.getStarterId(), currentUserId))
                .map(instance -> linkedMap(
                        "id", instance.getId(),
                        "sourceType", "PROCESS",
                        "serialNo", safe(instance.getSerialNo()),
                        "title", safe(instance.getTitle()),
                        "bizType", safe(instance.getBizType()),
                        "status", safe(instance.getStatus()),
                        "currentNodeName", safe(instance.getCurrentNodeName()),
                        "starterName", safe(instance.getStarterName()),
                        "startTime", instance.getStartTime(),
                        "finishTime", instance.getFinishTime(),
                        "pendingCount", pendingCount.getOrDefault(instance.getId(), 0L)
                ))
                .toList();
        List<Map<String, Object>> recordList = formRecordService.list(new LambdaQueryWrapper<WfFormRecord>()
                        .eq(WfFormRecord::getTenantId, tenantId)
                        .isNull(WfFormRecord::getProcessInstanceId)
                        .orderByDesc(WfFormRecord::getCreateTime)
                        .orderByDesc(WfFormRecord::getId))
                .stream()
                .filter(record -> visibleUsers.contains(record.getCreatedBy()) || Objects.equals(record.getCreatedBy(), currentUserId))
                .map(record -> linkedMap(
                        "id", record.getId(),
                        "sourceType", "RECORD",
                        "recordId", record.getId(),
                        "formId", record.getFormId(),
                        "serialNo", "FORM-" + record.getId(),
                        "title", safe(record.getTitle()),
                        "bizType", safe(record.getBizType()),
                        "status", safe(record.getStatus()),
                        "currentNodeName", "直接完成",
                        "starterName", safe(record.getCreatedByName()),
                        "startTime", record.getCreateTime(),
                        "finishTime", record.getUpdateTime(),
                        "pendingCount", 0L
                ))
                .toList();
        List<Map<String, Object>> list = Stream.concat(processList.stream(), recordList.stream())
                .sorted(Comparator.comparing((Map<String, Object> item) -> (LocalDateTime) item.get("startTime"), Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(item -> Long.parseLong(String.valueOf(item.getOrDefault("id", 0L))), Comparator.reverseOrder()))
                .toList();
        return ok(Map.of("list", list));
    }

    @GetMapping("/workflow/cc")
    @RequirePermission(value = {"workflow:instance:view"}, message = "无权查看抄送记录")
    public Map<String, Object> ccMine() {
        Long tenantId = currentTenantId();
        Long currentUserId = currentUserId();
        if (currentUserId == null) {
            return ok(Map.of("list", List.of()));
        }
        List<WfProcessCcRecord> records = processCcRecordService.list(new LambdaQueryWrapper<WfProcessCcRecord>()
                        .eq(WfProcessCcRecord::getTenantId, tenantId)
                        .eq(WfProcessCcRecord::getRecipientUserId, currentUserId)
                        .orderByDesc(WfProcessCcRecord::getNotifiedTime)
                        .orderByDesc(WfProcessCcRecord::getId))
                .stream()
                .toList();
        Map<Long, WfProcessInstance> instanceMap = records.isEmpty()
                ? Map.of()
                : processInstanceService.listByIds(records.stream()
                                .map(WfProcessCcRecord::getInstanceId)
                                .filter(Objects::nonNull)
                                .distinct()
                                .toList())
                        .stream()
                        .collect(Collectors.toMap(WfProcessInstance::getId, item -> item, (left, right) -> right));
        List<Map<String, Object>> list = records.stream()
                .map(item -> {
                    WfProcessInstance instance = instanceMap.get(item.getInstanceId());
                    return linkedMap(
                            "id", item.getId(),
                            "instanceId", item.getInstanceId(),
                            "serialNo", instance == null ? "" : safe(instance.getSerialNo()),
                            "title", instance == null ? "" : safe(instance.getTitle()),
                            "status", instance == null ? "" : safe(instance.getStatus()),
                            "currentNodeName", instance == null ? "" : safe(instance.getCurrentNodeName()),
                            "nodeName", safe(item.getNodeName()),
                            "sourceType", safe(item.getSourceType()),
                            "sourceName", safe(item.getSourceName()),
                            "notifiedTime", item.getNotifiedTime()
                    );
                })
                .toList();
        return ok(Map.of("list", list));
    }

    @GetMapping("/workflow/instances/{id}")
    @RequirePermission(value = {"workflow:instance:view"}, message = "无权查看流程实例详情")
    public Map<String, Object> instanceDetail(@PathVariable Long id) {
        WfProcessInstance instance = processInstanceService.getById(id);
        if (instance == null || !Objects.equals(instance.getTenantId(), currentTenantId())) {
            return fail("流程实例不存在");
        }
        Long currentUserId = currentUserId();
        Set<Long> visibleUsers = accessControlService.visibleUserIds(instance.getTenantId());
        boolean taskOwner = currentUserId != null && processTaskService.count(new LambdaQueryWrapper<WfProcessTask>()
                .eq(WfProcessTask::getInstanceId, id)
                .eq(WfProcessTask::getAssigneeUserId, currentUserId)) > 0;
        boolean ccOwner = currentUserId != null && processCcRecordService.count(new LambdaQueryWrapper<WfProcessCcRecord>()
                .eq(WfProcessCcRecord::getInstanceId, id)
                .eq(WfProcessCcRecord::getRecipientUserId, currentUserId)) > 0;
        if (!visibleUsers.contains(instance.getStarterId()) && !Objects.equals(instance.getStarterId(), currentUserId) && !taskOwner && !ccOwner) {
            return fail("无权查看该流程实例");
        }
        WfProcessDefinition process = processDefinitionService.getById(instance.getProcessId());
        WfFormDefinition form = formDefinitionService.getById(instance.getFormId());
        WfFormRecord record = formRecordService.getById(instance.getFormRecordId());
        List<ProcessNodeCfg> snapshotNodes = parseNodes(instance.getProcessDesignJson());
        List<FormFieldCfg> snapshotFields = parseFields(instance.getFormSchemaJson());
        List<WfProcessTask> tasks = processTaskService.list(new LambdaQueryWrapper<WfProcessTask>()
                .eq(WfProcessTask::getInstanceId, id)
                .orderByAsc(WfProcessTask::getCreateTime)
                .orderByAsc(WfProcessTask::getSort)
                .orderByAsc(WfProcessTask::getId));
        List<WfProcessCcRecord> ccRecords = processCcRecordService.list(new LambdaQueryWrapper<WfProcessCcRecord>()
                .eq(WfProcessCcRecord::getInstanceId, id)
                .orderByAsc(WfProcessCcRecord::getCreateTime)
                .orderByAsc(WfProcessCcRecord::getId));
        return ok(Map.of(
                "detail", linkedMap(
                        "id", instance.getId(),
                        "serialNo", safe(instance.getSerialNo()),
                        "title", safe(instance.getTitle()),
                        "bizType", safe(instance.getBizType()),
                        "status", safe(instance.getStatus()),
                        "currentNodeName", safe(instance.getCurrentNodeName()),
                        "starterName", safe(instance.getStarterName()),
                        "startTime", instance.getStartTime(),
                        "finishTime", instance.getFinishTime(),
                        "data", parseJsonMap(instance.getDataJson()),
                        "preview", previewRoute(instance.getTenantId(), snapshotNodes, parseJsonMap(instance.getDataJson()), instance.getStarterId())
                ),
                "process", process == null ? Map.of() : toProcessDetail(process, snapshotNodes),
                "form", form == null ? Map.of() : toFormDetail(form, instance.getFormSchemaJson()),
                "record", record == null ? Map.of() : toRecordRow(record, snapshotFields),
                "tasks", tasks.stream().map(task -> linkedMap(
                        "id", task.getId(),
                        "nodeName", safe(task.getNodeName()),
                        "assigneeUserName", safe(task.getAssigneeUserName()),
                        "assigneeRoleName", safe(task.getAssigneeRoleName()),
                        "assigneeType", safe(task.getAssigneeType()),
                        "status", safe(task.getStatus()),
                        "action", safe(task.getAction()),
                        "comment", safe(task.getComment()),
                        "handledByName", safe(task.getHandledByName()),
                        "handledTime", task.getHandledTime(),
                        "createTime", task.getCreateTime()
                )).toList(),
                "ccRecords", ccRecords.stream().map(item -> linkedMap(
                        "id", item.getId(),
                        "nodeKey", safe(item.getNodeKey()),
                        "nodeName", safe(item.getNodeName()),
                        "recipientUserId", item.getRecipientUserId(),
                        "recipientUserName", safe(item.getRecipientUserName()),
                        "sourceType", safe(item.getSourceType()),
                        "sourceId", item.getSourceId() == null ? 0L : item.getSourceId(),
                        "sourceName", safe(item.getSourceName()),
                        "status", safe(item.getStatus()),
                        "notifiedTime", item.getNotifiedTime(),
                        "createTime", item.getCreateTime()
                )).toList()
        ));
    }

    @GetMapping("/approvals/catalog")
    @RequirePermission(value = {"workflow:start", "workflow:instance:view"}, any = true, message = "无权查看通用审批")
    public Map<String, Object> approvalCatalog() {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, "APPROVAL_CENTER", "审批中心");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        ensureApprovalConfigTemplates(tenantId);
        List<Map<String, Object>> templates = approvalConfigList(tenantId).stream()
                .filter(this::approvalTemplateReadable)
                .map(this::toApprovalCatalogItem)
                .filter(Objects::nonNull)
                .sorted(Comparator
                        .comparing((Map<String, Object> item) -> Integer.parseInt(String.valueOf(item.getOrDefault("sort", 0))))
                        .thenComparing(item -> Long.parseLong(String.valueOf(item.getOrDefault("id", 0L)))))
                .toList();
        return ok(Map.of("list", templates));
    }

    @GetMapping("/approvals/config")
    @RequirePermission(value = {"workflow:update", "workflow:manage"}, any = true, message = "无权查看审批中心配置")
    public Map<String, Object> approvalConfig(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String moduleCode,
            @RequestParam(required = false) Boolean enabled
    ) {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, "APPROVAL_CENTER", "审批中心");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        ensureApprovalConfigTemplates(tenantId);
        List<Map<String, Object>> list = approvalConfigList(tenantId).stream()
                .filter(this::approvalTemplateConfigReadable)
                .filter(item -> keyword == null || keyword.isBlank() || approvalTemplateMatchesKeyword(item, keyword))
                .filter(item -> moduleCode == null || moduleCode.isBlank() || Objects.equals(normalizeModuleCode(moduleCode), normalizeModuleCode(item.getModuleCode())))
                .filter(item -> enabled == null || Objects.equals(Boolean.TRUE.equals(item.getEnabled()), enabled))
                .map(this::toApprovalConfigSummary)
                .toList();
        return ok(Map.of(
                "list", list,
                "summary", Map.of(
                        "total", list.size(),
                        "enabledCount", list.stream().filter(item -> Boolean.TRUE.equals(item.get("enabled"))).count(),
                        "disabledCount", list.stream().filter(item -> !Boolean.TRUE.equals(item.get("enabled"))).count()
                )
        ));
    }

    @GetMapping("/approvals/config/lookup")
    @RequirePermission(value = {"workflow:update", "workflow:manage"}, any = true, message = "无权查看审批中心配置基础数据")
    public Map<String, Object> approvalConfigLookup() {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, "APPROVAL_CENTER", "审批中心");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        ensureApprovalConfigTemplates(tenantId);
        List<Map<String, Object>> forms = approvalReadyForms(tenantId).stream()
                .map(item -> linkedMap(
                        "id", item.form().getId(),
                        "name", item.form().getName(),
                        "code", item.form().getCode(),
                        "bizType", safe(item.form().getBizType()),
                        "moduleCode", moduleCodeByBizType(item.form().getBizType()),
                        "renderMode", safe(item.form().getRenderMode()),
                        "processId", item.process().getId(),
                        "processName", item.process().getName(),
                        "fields", parseFields(item.form().getSchemaJson()).stream().map(this::toFieldMap).toList()
                ))
                .toList();
        return ok(Map.of(
                "modules", approvalModuleOptions(),
                "forms", forms,
                "roles", workflowRoles(tenantId),
                "depts", workflowDeptTree(tenantId),
                "users", workflowUsers(tenantId)
        ));
    }

    @GetMapping("/approvals/config/{id}")
    @RequirePermission(value = {"workflow:update", "workflow:manage"}, any = true, message = "无权查看审批模板详情")
    public Map<String, Object> approvalConfigDetail(@PathVariable Long id) {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, "APPROVAL_CENTER", "审批中心");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        ensureApprovalConfigTemplates(tenantId);
        WfApprovalConfig config = approvalConfigService.getById(id);
        if (!approvalConfigAccessible(config, tenantId) || !approvalTemplateConfigReadable(config)) {
            return fail("审批模板不存在");
        }
        return ok(Map.of("detail", toApprovalConfigDetail(config)));
    }

    @PostMapping("/approvals/config")
    @Transactional
    @RequirePermission(value = {"workflow:update", "workflow:manage"}, any = true, message = "无权新增审批模板")
    @AuditOperation(module = "workflow", action = "approval-config-create", name = "新增审批模板", bizType = "APPROVAL_CONFIG", permission = "workflow:update")
    public Map<String, Object> createApprovalConfig(@Valid @RequestBody ApprovalTemplateReq req) {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, "APPROVAL_CENTER", "审批中心");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        ensureApprovalConfigTemplates(tenantId);
        String validationMessage = validateApprovalTemplateReq(tenantId, req, null);
        if (validationMessage != null) {
            return fail(validationMessage);
        }
        WfApprovalConfig config = new WfApprovalConfig();
        config.setTenantId(tenantId);
        fillApprovalConfig(config, req, tenantId);
        config.setSort(nextApprovalTemplateSort(tenantId));
        approvalConfigService.save(config);
        return ok(Map.of("id", config.getId()));
    }

    @PutMapping("/approvals/config/{id}")
    @Transactional
    @RequirePermission(value = {"workflow:update", "workflow:manage"}, any = true, message = "无权编辑审批模板")
    @AuditOperation(module = "workflow", action = "approval-config-update", name = "编辑审批模板", bizType = "APPROVAL_CONFIG", permission = "workflow:update")
    public Map<String, Object> updateApprovalConfig(@PathVariable Long id, @Valid @RequestBody ApprovalTemplateReq req) {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, "APPROVAL_CENTER", "审批中心");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        ensureApprovalConfigTemplates(tenantId);
        WfApprovalConfig config = approvalConfigService.getById(id);
        if (!approvalConfigAccessible(config, tenantId)) {
            return fail("审批模板不存在");
        }
        if (!approvalTemplateManageable(config)) {
            return fail("当前账号无权维护该审批模板");
        }
        String validationMessage = validateApprovalTemplateReq(tenantId, req, id);
        if (validationMessage != null) {
            return fail(validationMessage);
        }
        fillApprovalConfig(config, req, tenantId);
        approvalConfigService.updateById(config);
        return ok(Map.of());
    }

    @DeleteMapping("/approvals/config/{id}")
    @Transactional
    @RequirePermission(value = {"workflow:update", "workflow:manage"}, any = true, message = "无权删除审批模板")
    @AuditOperation(module = "workflow", action = "approval-config-delete", name = "删除审批模板", bizType = "APPROVAL_CONFIG", permission = "workflow:update")
    public Map<String, Object> deleteApprovalConfig(@PathVariable Long id) {
        Long tenantId = currentTenantId();
        String featureMessage = accessControlService.featureDisabledMessage(tenantId, "APPROVAL_CENTER", "审批中心");
        if (featureMessage != null) {
            return fail(featureMessage);
        }
        ensureApprovalTemplates(tenantId);
        ensureApprovalConfigTemplates(tenantId);
        WfApprovalConfig config = approvalConfigService.getById(id);
        if (!approvalConfigAccessible(config, tenantId)) {
            return fail("审批模板不存在");
        }
        if (!approvalTemplateManageable(config)) {
            return fail("当前账号无权维护该审批模板");
        }
        approvalConfigService.removeById(id);
        return ok(Map.of());
    }

    private Map<String, Object> handleTaskAction(Long id, String action, TaskActionReq req) {
        WfProcessTask task = processTaskService.getById(id);
        Long userId = currentUserId();
        if (task == null || !Objects.equals(task.getTenantId(), currentTenantId())) {
            return fail("任务不存在");
        }
        if (!Objects.equals(task.getAssigneeUserId(), userId)) {
            return fail("当前任务不属于你");
        }
        if (!"PENDING".equalsIgnoreCase(task.getStatus())) {
            return fail("任务已处理");
        }
        WfProcessInstance instance = processInstanceService.getById(task.getInstanceId());
        if (instance == null) {
            return fail("流程实例不存在");
        }
        WfProcessDefinition process = processDefinitionService.getById(instance.getProcessId());
        if (process == null) {
            return fail("流程定义不存在");
        }

        Optional<SysUser> currentUser = accessControlService.currentUser();
        String operatorName = currentUser.map(this::displayName).orElse("系统");
        task.setStatus(action);
        task.setAction(action);
        task.setComment(req == null ? null : trimToNull(req.comment()));
        task.setHandledBy(userId);
        task.setHandledByName(operatorName);
        task.setHandledTime(LocalDateTime.now());
        processTaskService.updateById(task);

        List<ProcessNodeCfg> nodes = parseNodes(instance.getProcessDesignJson());
        ProcessNodeCfg currentNode = nodeByKey(nodes, task.getNodeKey());
        if (currentNode == null) {
            return fail("流程节点不存在");
        }

        List<WfProcessTask> pendingSiblings = processTaskService.list(new LambdaQueryWrapper<WfProcessTask>()
                .eq(WfProcessTask::getInstanceId, task.getInstanceId())
                .eq(WfProcessTask::getNodeKey, task.getNodeKey())
                .eq(WfProcessTask::getStatus, "PENDING"));

        WfFormRecord record = formRecordService.getById(instance.getFormRecordId());
        if ("REJECTED".equals(action)) {
            cancelSiblingTasks(pendingSiblings, userId, operatorName);
            instance.setStatus("REJECTED");
            instance.setCurrentNodeName("已驳回");
            instance.setFinishTime(LocalDateTime.now());
            processInstanceService.updateById(instance);
            if (record != null) {
                record.setStatus("REJECTED");
                formRecordService.updateById(record);
            }
            return ok(Map.of());
        }

        if ("ANY_ONE".equals(normalizedApprovalMode(currentNode))) {
            cancelSiblingTasks(pendingSiblings, userId, operatorName);
        } else if (!pendingSiblings.isEmpty()) {
            return ok(Map.of());
        }

        String message = advanceInstance(process, instance, nodes, task.getNodeKey(), currentUser.orElse(null));
        if (message != null) {
            return fail(message);
        }
        if (record != null) {
            record.setStatus("IN_PROGRESS".equals(instance.getStatus()) ? "IN_PROGRESS" : instance.getStatus());
            formRecordService.updateById(record);
        }
        return ok(Map.of());
    }

    private void cancelSiblingTasks(List<WfProcessTask> siblings, Long userId, String operatorName) {
        if (siblings == null || siblings.isEmpty()) {
            return;
        }
        siblings.forEach(item -> {
            item.setStatus("CANCELLED");
            item.setAction("CANCELLED");
            item.setHandledBy(userId);
            item.setHandledByName(operatorName);
            item.setHandledTime(LocalDateTime.now());
        });
        processTaskService.updateBatchById(siblings);
    }

    private String advanceInstance(
            WfProcessDefinition process,
            WfProcessInstance instance,
            List<ProcessNodeCfg> nodes,
            String fromNodeKey,
            SysUser operator
    ) {
        Map<String, Object> data = parseJsonMap(instance.getDataJson());
        LinkedHashSet<String> visited = new LinkedHashSet<>();
        String nextNodeKey = resolveNextNodeKey(nodes, fromNodeKey, data);
        while (nextNodeKey != null && !nextNodeKey.isBlank()) {
            if (!visited.add(nextNodeKey)) {
                return "流程配置存在循环，请检查条件分支";
            }
            ProcessNodeCfg node = nodeByKey(nodes, nextNodeKey);
            if (node == null) {
                finishInstance(instance, "END", "流程结束");
                return null;
            }
            if ("START".equals(node.nodeType())) {
                nextNodeKey = resolveNextNodeKey(nodes, node.nodeKey(), data);
                continue;
            }
            if ("END".equals(node.nodeType())) {
                finishInstance(instance, node.nodeKey(), node.nodeName());
                return null;
            }
            if ("CONDITION".equals(node.nodeType())) {
                nextNodeKey = resolveConditionDecision(node, data, nodes).nextNodeKey();
                continue;
            }
            notifyCcUsers(process.getTenantId(), process.getId(), instance, node);
            List<SysUser> approvers = resolveApprovers(process.getTenantId(), node, instance.getStarterId(), data);
            if (approvers.isEmpty()) {
                nextNodeKey = fallbackNextNodeKey(nodes, node);
                continue;
            }
            instance.setStatus("IN_PROGRESS");
            instance.setCurrentNodeKey(node.nodeKey());
            instance.setCurrentNodeName(node.nodeName());
            processInstanceService.updateById(instance);
            List<WfProcessTask> tasks = new ArrayList<>();
            int sort = 1;
            for (SysUser approver : approvers) {
                WfProcessTask task = new WfProcessTask();
                task.setTenantId(process.getTenantId());
                task.setInstanceId(instance.getId());
                task.setProcessId(process.getId());
                task.setNodeKey(node.nodeKey());
                task.setNodeName(node.nodeName());
                task.setAssigneeType(node.approverType());
                task.setAssigneeUserId(approver.getId());
                task.setAssigneeUserName(displayName(approver));
                task.setAssigneeRoleId(node.approverRoleId());
                task.setAssigneeRoleName(roleName(node.approverRoleId()));
                task.setStatus("PENDING");
                task.setAction("PENDING");
                task.setSort(sort++);
                tasks.add(task);
            }
            processTaskService.saveBatch(tasks);
            return null;
        }
        finishInstance(instance, "END", "流程结束");
        return null;
    }

    private void finishInstance(WfProcessInstance instance, String nodeKey, String nodeName) {
        instance.setStatus("APPROVED");
        instance.setCurrentNodeKey(nodeKey);
        instance.setCurrentNodeName(nodeName);
        instance.setFinishTime(LocalDateTime.now());
        processInstanceService.updateById(instance);
        WfFormRecord record = formRecordService.getById(instance.getFormRecordId());
        if (record != null) {
            record.setStatus("APPROVED");
            formRecordService.updateById(record);
        }
    }

    private String validateFormReq(Long tenantId, FormReq req, Long excludeId) {
        if (!BIZ_TYPES.contains(req.bizType().trim())) {
            return "业务类型无效";
        }
        if (!RENDER_MODES.contains(req.renderMode().trim())) {
            return "渲染模式无效";
        }
        if (req.managerId() != null) {
            SysUser manager = userService.getById(req.managerId());
            if (manager == null || !Objects.equals(manager.getTenantId(), tenantId)) {
                return "表单管理员不存在";
            }
        }
        if (req.visibleMemberIds() != null && !req.visibleMemberIds().isEmpty()) {
            long count = userService.count(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getTenantId, tenantId)
                    .in(SysUser::getId, req.visibleMemberIds()));
            if (count != req.visibleMemberIds().stream().distinct().count()) {
                return "表单可见成员包含无效用户";
            }
        }
        if (req.fields() == null || req.fields().isEmpty()) {
            return "请至少配置一个字段";
        }
        if (formDefinitionService.count(new LambdaQueryWrapper<WfFormDefinition>()
                .eq(WfFormDefinition::getTenantId, tenantId)
                .eq(WfFormDefinition::getCode, req.code().trim())
                .ne(excludeId != null, WfFormDefinition::getId, excludeId)) > 0) {
            return "表单编码已存在";
        }
        String fieldMessage = validateFields(req.fields());
        if (fieldMessage != null) {
            return fieldMessage;
        }
        String layoutMessage = validateTableLayout(req.fields(), req.tableLayout());
        if (layoutMessage != null) {
            return layoutMessage;
        }
        if (Boolean.TRUE.equals(req.approvalEnabled())) {
            String workflowFeature = accessControlService.featureDisabledMessage(tenantId, FeatureCodeCatalog.FEATURE_WORKFLOW_ENGINE, "流程引擎");
            if (workflowFeature != null) {
                return workflowFeature;
            }
            String approvalFeature = accessControlService.featureDisabledMessage(tenantId, "APPROVAL_CENTER", "审批中心");
            if (approvalFeature != null) {
                return approvalFeature;
            }
            if (excludeId == null) {
                return "请先创建表单，再创建并绑定流程模板";
            }
            if (req.processId() == null) {
                return "启用审批流程时必须绑定流程模板";
            }
            WfProcessDefinition process = processDefinitionService.getById(req.processId());
            if (process == null || !Objects.equals(process.getTenantId(), tenantId) || !Boolean.TRUE.equals(process.getEnabled())) {
                return "绑定流程模板不存在或未启用";
            }
            if (!Objects.equals(process.getFormId(), excludeId)) {
                return "绑定流程模板必须关联当前表单";
            }
        }
        return null;
    }

    private String validateFields(List<FormFieldReq> fields) {
        Set<String> keys = new LinkedHashSet<>();
        for (FormFieldReq field : fields) {
            String controlType = field.controlType().trim();
            if (!CONTROL_TYPES.contains(controlType)) {
                return "字段控件类型无效";
            }
            if (!keys.add(field.fieldKey().trim())) {
                return "字段标识不能重复";
            }
            if (field.options() != null && !field.options().isEmpty() && !OPTION_CONTROL_TYPES.contains(controlType)) {
                return "当前控件不支持选项配置";
            }
            if ("RICH_TABLE".equals(controlType)) {
                String richTableMessage = validateRichTableTemplate(field.templateConfig());
                if (richTableMessage != null) {
                    return "字段“" + field.label().trim() + "”" + richTableMessage;
                }
            } else if (field.templateConfig() != null && !field.templateConfig().isEmpty()) {
                return "仅富文本表格控件支持模板配置";
            }
            String dataSourceType = trimToNull(field.dataSourceType());
            String dataSourceCode = trimToNull(field.dataSourceCode());
            if (OPTION_CONTROL_TYPES.contains(controlType)) {
                String normalizedSourceType = dataSourceType == null ? "STATIC" : dataSourceType.toUpperCase();
                if (!DYNAMIC_SOURCE_TYPES.contains(normalizedSourceType)) {
                    return "字段数据源类型无效";
                }
                if ("BIZ".equals(normalizedSourceType)) {
                    if (dataSourceCode == null || !DYNAMIC_SOURCE_CODES.contains(dataSourceCode.toUpperCase())) {
                        return "业务数据源配置无效";
                    }
                }
            }
        }
        return null;
    }

    private String validateTableLayout(List<FormFieldReq> fields, List<TableLayoutReq> tableLayout) {
        if (tableLayout == null || tableLayout.isEmpty()) {
            return null;
        }
        Set<String> fieldKeys = fields.stream()
                .map(FormFieldReq::fieldKey)
                .filter(Objects::nonNull)
                .map(String::trim)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> layoutKeys = new LinkedHashSet<>();
        for (TableLayoutReq item : tableLayout) {
            if (item == null || trimToNull(item.fieldKey()) == null) {
                return "表格布局字段不能为空";
            }
            String fieldKey = item.fieldKey().trim();
            if (!fieldKeys.contains(fieldKey)) {
                return "表格布局包含无效字段";
            }
            if (!layoutKeys.add(fieldKey)) {
                return "表格布局字段不能重复";
            }
        }
        return null;
    }

    private String validateProcessReq(Long tenantId, ProcessReq req, Long excludeId) {
        if (!BIZ_TYPES.contains(req.bizType().trim())) {
            return "业务类型无效";
        }
        WfFormDefinition form = formDefinitionService.getById(req.formId());
        if (form == null || !Objects.equals(form.getTenantId(), tenantId)) {
            return "关联表单不存在";
        }
        if (excludeId != null) {
            WfFormDefinition boundForm = formDefinitionService.getOne(new LambdaQueryWrapper<WfFormDefinition>()
                    .eq(WfFormDefinition::getTenantId, tenantId)
                    .eq(WfFormDefinition::getApprovalEnabled, true)
                    .eq(WfFormDefinition::getProcessId, excludeId)
                    .last("LIMIT 1"));
            if (boundForm != null && !Objects.equals(boundForm.getId(), req.formId())) {
                return "流程已被表单绑定，不能切换关联表单";
            }
        }
        if (processDefinitionService.count(new LambdaQueryWrapper<WfProcessDefinition>()
                .eq(WfProcessDefinition::getTenantId, tenantId)
                .eq(WfProcessDefinition::getCode, req.code().trim())
                .ne(excludeId != null, WfProcessDefinition::getId, excludeId)) > 0) {
            return "流程编码已存在";
        }
        if (req.nodes() == null || req.nodes().isEmpty()) {
            return "请至少配置一个流程节点";
        }
        long approvalCount = req.nodes().stream()
                .filter(Objects::nonNull)
                .map(ProcessNodeReq::nodeType)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter("APPROVAL"::equals)
                .count();
        if (approvalCount == 0) {
            return "请至少配置一个审批节点";
        }
        Set<String> nodeKeys = new LinkedHashSet<>();
        for (ProcessNodeReq node : req.nodes()) {
            String nodeType = node.nodeType().trim();
            if (!Set.of("APPROVAL", "CONDITION").contains(nodeType)) {
                return "流程节点类型无效";
            }
            String nodeKey = trimToNull(node.nodeKey()) == null ? "" : node.nodeKey().trim();
            if (!nodeKey.isBlank() && !nodeKeys.add(nodeKey)) {
                return "流程节点标识不能重复";
            }
            if ("APPROVAL".equals(nodeType)) {
                if (!APPROVER_TYPES.contains(node.approverType().trim())) {
                    return "审批人配置类型无效";
                }
                if (!APPROVAL_MODES.contains(normalizeApprovalMode(node.approvalMode()))) {
                    return "审批方式无效";
                }
                if ("USER".equals(node.approverType().trim())) {
                    SysUser user = userService.getById(node.approverUserId());
                    if (user == null || !Objects.equals(user.getTenantId(), tenantId)) {
                        return "审批节点指定用户不存在";
                    }
                }
                if ("ROLE".equals(node.approverType().trim())) {
                    SysRole role = roleService.getById(node.approverRoleId());
                    if (role == null || !Objects.equals(role.getTenantId(), tenantId)) {
                        return "审批节点指定角色不存在";
                    }
                }
                if ("DEPT".equals(node.approverType().trim()) && node.approverDeptId() != null) {
                    SysDept dept = deptService.getById(node.approverDeptId());
                    if (dept == null || !Objects.equals(dept.getTenantId(), tenantId)) {
                        return "审批节点指定部门不存在";
                    }
                }
                if ("MULTI_LEVEL_DEPT_MANAGER".equals(node.approverType().trim())) {
                    int level = number(node.approverLevel(), 1);
                    if (level <= 0 || level > 10) {
                        return "连续多级主管节点级数无效";
                    }
                }
                String ccMessage = validateNodeCc(tenantId, node.ccUserIds(), node.ccRoleIds(), node.ccDeptIds());
                if (ccMessage != null) {
                    return ccMessage;
                }
            }
            if ("CONDITION".equals(nodeType)) {
                if (node.branches() == null || node.branches().isEmpty()) {
                    return "条件节点至少需要配置一个分支";
                }
                for (ConditionBranchReq branch : node.branches()) {
                    if (trimToNull(branch.fieldKey()) == null) {
                        return "条件分支字段不能为空";
                    }
                    if (trimToNull(branch.nextNodeKey()) == null) {
                        return "条件分支必须指向下一个节点";
                    }
                    if (!CONDITION_OPERATORS.contains(branch.operator().trim())) {
                        return "条件分支运算符无效";
                    }
                }
            }
        }

        Set<String> expectedKeys = req.nodes().stream()
                .map(ProcessNodeReq::nodeKey)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        expectedKeys.add("END");

        for (ProcessNodeReq node : req.nodes()) {
            if ("APPROVAL".equals(node.nodeType().trim())) {
                String nextNodeKey = trimToNull(node.nextNodeKey());
                if (nextNodeKey != null && !expectedKeys.contains(nextNodeKey)) {
                    return "审批节点流向配置无效";
                }
            }
            if ("CONDITION".equals(node.nodeType().trim())) {
                String defaultNext = trimToNull(node.defaultNextNodeKey());
                if (defaultNext != null && !expectedKeys.contains(defaultNext)) {
                    return "条件节点默认流向无效";
                }
                for (ConditionBranchReq branch : node.branches()) {
                    String nextNodeKey = trimToNull(branch.nextNodeKey());
                    if (nextNodeKey != null && !expectedKeys.contains(nextNodeKey)) {
                        return "条件分支流向无效";
                    }
                }
            }
        }
        return null;
    }

    private String validateNodeCc(Long tenantId, List<Long> ccUserIds, List<Long> ccRoleIds, List<Long> ccDeptIds) {
        if (ccUserIds != null && !ccUserIds.isEmpty()) {
            long count = userService.count(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getTenantId, tenantId)
                    .in(SysUser::getId, ccUserIds));
            if (count != ccUserIds.stream().distinct().count()) {
                return "抄送人配置包含无效用户";
            }
        }
        if (ccRoleIds != null && !ccRoleIds.isEmpty()) {
            long count = roleService.count(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getTenantId, tenantId)
                    .in(SysRole::getId, ccRoleIds));
            if (count != ccRoleIds.stream().distinct().count()) {
                return "抄送角色配置无效";
            }
        }
        if (ccDeptIds != null && !ccDeptIds.isEmpty()) {
            long count = deptService.count(new LambdaQueryWrapper<SysDept>()
                    .eq(SysDept::getTenantId, tenantId)
                    .in(SysDept::getId, ccDeptIds));
            if (count != ccDeptIds.stream().distinct().count()) {
                return "抄送部门配置无效";
            }
        }
        return null;
    }

    private List<WfApprovalConfig> approvalConfigList(Long tenantId) {
        return approvalConfigService.list(new LambdaQueryWrapper<WfApprovalConfig>()
                        .eq(WfApprovalConfig::getTenantId, tenantId)
                        .orderByAsc(WfApprovalConfig::getSort)
                        .orderByAsc(WfApprovalConfig::getId))
                .stream()
                .sorted(Comparator.comparing((WfApprovalConfig item) -> item.getSort() == null ? 0 : item.getSort())
                        .thenComparing(item -> item.getId() == null ? 0L : item.getId()))
                .toList();
    }

    private void ensureApprovalConfigTemplates(Long tenantId) {
        Object lock = approvalConfigBootstrapLocks.computeIfAbsent(tenantId, key -> new Object());
        synchronized (lock) {
            List<ApprovalReadyForm> readyForms = approvalReadyForms(tenantId);
            if (readyForms.isEmpty()) {
                return;
            }
            List<WfApprovalConfig> configs = approvalConfigList(tenantId);
            Map<Long, ApprovalReadyForm> readyMap = readyForms.stream()
                    .collect(Collectors.toMap(item -> item.form().getId(), item -> item, (left, right) -> left, LinkedHashMap::new));
            LinkedHashSet<Long> referencedFormIds = new LinkedHashSet<>();
            List<WfApprovalConfig> updates = new ArrayList<>();
            List<Long> removals = new ArrayList<>();
            for (WfApprovalConfig config : configs) {
                List<Long> formIds = approvalTemplateFormIds(config).stream()
                        .filter(readyMap::containsKey)
                        .filter(formId -> !referencedFormIds.contains(formId))
                        .toList();
                if (formIds.isEmpty()) {
                    removals.add(config.getId());
                    continue;
                }
                ApprovalReadyForm primary = readyMap.get(formIds.get(0));
                boolean dirty = false;
                if (!Objects.equals(config.getFormId(), primary.form().getId())) {
                    config.setFormId(primary.form().getId());
                    dirty = true;
                }
                if (!Objects.equals(config.getProcessId(), primary.process().getId())) {
                    config.setProcessId(primary.process().getId());
                    dirty = true;
                }
                String nextFormIdsJson = writeJson(formIds);
                if (!Objects.equals(safe(config.getRelatedFormIdsJson()), nextFormIdsJson)) {
                    config.setRelatedFormIdsJson(nextFormIdsJson);
                    dirty = true;
                }
                if ((config.getName() == null || config.getName().isBlank())) {
                    config.setName(defaultApprovalTemplateName(config, primary.form(), primary.process()));
                    dirty = true;
                }
                if ((config.getCode() == null || config.getCode().isBlank())) {
                    config.setCode(defaultApprovalTemplateCode(config, primary.form(), primary.process()));
                    dirty = true;
                }
                if ((config.getDescription() == null || config.getDescription().isBlank())
                        && primary.process().getDescription() != null && !primary.process().getDescription().isBlank()) {
                    config.setDescription(primary.process().getDescription());
                    dirty = true;
                }
                if ((config.getModuleCode() == null || config.getModuleCode().isBlank())) {
                    config.setModuleCode(moduleCodeByBizType(primary.form().getBizType()));
                    dirty = true;
                }
                if ((config.getVisibleScopeJson() == null || config.getVisibleScopeJson().isBlank())
                        && config.getVisibleRoleIdsJson() != null && !config.getVisibleRoleIdsJson().isBlank()) {
                    config.setVisibleScopeJson(writeJson(new ApprovalScopeCfg(parseLongList(config.getVisibleRoleIdsJson()), List.of(), List.of())));
                    dirty = true;
                }
                referencedFormIds.addAll(formIds);
                if (dirty) {
                    updates.add(config);
                }
            }
            if (!removals.isEmpty()) {
                approvalConfigService.removeByIds(removals);
            }
            if (!updates.isEmpty()) {
                approvalConfigService.updateBatchById(updates);
            }
            long preservedCount = configs.stream()
                    .filter(item -> item.getId() != null && !removals.contains(item.getId()))
                    .count();
            if (preservedCount == 0) {
                int nextSort = configs.stream()
                        .map(WfApprovalConfig::getSort)
                        .filter(Objects::nonNull)
                        .max(Integer::compareTo)
                        .orElse(0) + 10;
                List<WfApprovalConfig> creations = new ArrayList<>();
                for (ApprovalReadyForm item : readyForms) {
                    if (referencedFormIds.contains(item.form().getId())) {
                        continue;
                    }
                    WfApprovalConfig config = new WfApprovalConfig();
                    config.setTenantId(tenantId);
                    config.setName(defaultApprovalTemplateName(null, item.form(), item.process()));
                    config.setCode(defaultApprovalTemplateCode(null, item.form(), item.process()));
                    config.setDescription(safe(item.process().getDescription()));
                    config.setModuleCode(moduleCodeByBizType(item.form().getBizType()));
                    config.setFormId(item.form().getId());
                    config.setProcessId(item.process().getId());
                    config.setRelatedFormIdsJson(writeJson(List.of(item.form().getId())));
                    config.setEnabled(true);
                    config.setVisibleRoleIdsJson(writeJson(List.of()));
                    config.setVisibleScopeJson(writeJson(new ApprovalScopeCfg(List.of(), List.of(), List.of())));
                    config.setManageScopeJson(writeJson(new ApprovalScopeCfg(List.of(), List.of(), List.of())));
                    config.setFieldPermissionJson(writeJson(List.of()));
                    config.setSubmitScopeJson(writeJson(new ApprovalScopeCfg(List.of(), List.of(), List.of())));
                    config.setEditScopeJson(writeJson(new ApprovalScopeCfg(List.of(), List.of(), List.of())));
                    config.setSort(nextSort);
                    nextSort += 10;
                    creations.add(config);
                }
                if (!creations.isEmpty()) {
                    approvalConfigService.saveBatch(creations);
                }
            }
        }
    }

    private List<ApprovalReadyForm> approvalReadyForms(Long tenantId) {
        Map<Long, WfProcessDefinition> processMap = processDefinitionService.list(new LambdaQueryWrapper<WfProcessDefinition>()
                        .eq(WfProcessDefinition::getTenantId, tenantId)
                        .eq(WfProcessDefinition::getEnabled, true))
                .stream()
                .collect(Collectors.toMap(WfProcessDefinition::getId, item -> item, (left, right) -> left, LinkedHashMap::new));
        return formDefinitionService.list(new LambdaQueryWrapper<WfFormDefinition>()
                        .eq(WfFormDefinition::getTenantId, tenantId)
                        .eq(WfFormDefinition::getEnabled, true))
                .stream()
                .filter(item -> Boolean.TRUE.equals(item.getApprovalEnabled()))
                .map(item -> new ApprovalReadyForm(item, processMap.get(item.getProcessId())))
                .filter(item -> item.process() != null && Objects.equals(item.form().getProcessId(), item.process().getId()))
                .toList();
    }

    private boolean approvalConfigAccessible(WfApprovalConfig config, Long tenantId) {
        return config != null && Objects.equals(config.getTenantId(), tenantId);
    }

    private boolean approvalTemplateMatchesKeyword(WfApprovalConfig config, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return true;
        }
        String text = keyword.trim().toLowerCase();
        return Stream.of(
                        safe(config.getName()),
                        safe(config.getCode()),
                        safe(config.getDescription()),
                        safe(config.getModuleCode())
                )
                .map(String::toLowerCase)
                .anyMatch(item -> item.contains(text));
    }

    private Map<String, Object> toApprovalConfigSummary(WfApprovalConfig config) {
        List<Map<String, Object>> forms = approvalTemplateFormOptions(config);
        return linkedMap(
                "id", config.getId(),
                "name", approvalTemplateName(config),
                "code", approvalTemplateCode(config),
                "description", safe(config.getDescription()),
                "moduleCode", normalizeModuleCode(config.getModuleCode()),
                "moduleName", approvalModuleLabel(normalizeModuleCode(config.getModuleCode())),
                "enabled", Boolean.TRUE.equals(config.getEnabled()),
                "sort", config.getSort() == null ? 0 : config.getSort(),
                "formCount", forms.size(),
                "formNames", forms.stream().map(item -> String.valueOf(item.get("name"))).toList(),
                "visibleScope", scopeSummary(parseApprovalScope(config.getVisibleScopeJson(), config.getVisibleRoleIdsJson())),
                "manageScope", scopeSummary(parseApprovalScope(config.getManageScopeJson(), null)),
                "canManage", approvalTemplateManageable(config),
                "updateTime", config.getUpdateTime(),
                "createTime", config.getCreateTime()
        );
    }

    private Map<String, Object> toApprovalConfigDetail(WfApprovalConfig config) {
        return linkedMap(
                "id", config.getId(),
                "name", approvalTemplateName(config),
                "code", approvalTemplateCode(config),
                "description", safe(config.getDescription()),
                "moduleCode", normalizeModuleCode(config.getModuleCode()),
                "enabled", Boolean.TRUE.equals(config.getEnabled()),
                "sort", config.getSort() == null ? 0 : config.getSort(),
                "formIds", approvalTemplateFormIds(config),
                "visibleScope", toScopeMap(parseApprovalScope(config.getVisibleScopeJson(), config.getVisibleRoleIdsJson())),
                "manageScope", toScopeMap(parseApprovalScope(config.getManageScopeJson(), null)),
                "submitScope", toScopeMap(parseApprovalScope(config.getSubmitScopeJson(), null)),
                "editScope", toScopeMap(parseApprovalScope(config.getEditScopeJson(), null)),
                "fieldPermissions", parseApprovalFieldPermissions(config.getFieldPermissionJson()).stream()
                        .map(item -> linkedMap(
                                "formId", item.formId(),
                                "fieldKey", item.fieldKey(),
                                "visible", item.visible(),
                                "editable", item.editable()
                        ))
                        .toList()
        );
    }

    private Map<String, Object> toApprovalCatalogItem(WfApprovalConfig config) {
        List<Map<String, Object>> forms = approvalTemplateFormDetails(config, true);
        if (forms.isEmpty()) {
            return null;
        }
        Map<String, Object> firstForm = forms.get(0);
        Map<String, Object> firstProcess = firstForm.get("process") instanceof Map<?, ?> process ? (Map<String, Object>) process : Map.of();
        ApprovalScopeCfg submitScope = parseApprovalScope(config.getSubmitScopeJson(), null);
        ApprovalScopeCfg editScope = parseApprovalScope(config.getEditScopeJson(), null);
        return linkedMap(
                "id", config.getId(),
                "name", approvalTemplateName(config),
                "code", approvalTemplateCode(config),
                "moduleCode", normalizeModuleCode(config.getModuleCode()),
                "bizType", String.valueOf(firstForm.getOrDefault("bizType", "")),
                "description", safe(config.getDescription()).isBlank() ? String.valueOf(firstProcess.getOrDefault("description", "")) : safe(config.getDescription()),
                "enabled", Boolean.TRUE.equals(config.getEnabled()),
                "sort", config.getSort() == null ? 0 : config.getSort(),
                "canManage", approvalTemplateManageable(config),
                "canSubmit", approvalScopeAllowed(submitScope, true),
                "canEdit", approvalScopeAllowed(editScope, true),
                "forms", forms,
                "form", firstForm,
                "process", firstProcess
        );
    }

    private List<Map<String, Object>> approvalTemplateFormOptions(WfApprovalConfig config) {
        return approvalTemplateFormDetails(config, false).stream()
                .map(item -> linkedMap(
                        "id", item.get("id"),
                        "name", item.get("name"),
                        "code", item.get("code"),
                        "processId", item.get("processId"),
                        "processName", item.get("processName")
                ))
                .toList();
    }

    private List<Map<String, Object>> approvalTemplateFormDetails(WfApprovalConfig config, boolean filterByVisibility) {
        Map<Long, ApprovalReadyForm> readyMap = approvalReadyForms(currentTenantId()).stream()
                .collect(Collectors.toMap(item -> item.form().getId(), item -> item, (left, right) -> left, LinkedHashMap::new));
        return approvalTemplateFormIds(config).stream()
                .map(readyMap::get)
                .filter(Objects::nonNull)
                .filter(item -> !filterByVisibility || formVisibleToCurrentUser(item.form()))
                .map(item -> linkedMap(
                        "id", item.form().getId(),
                        "name", item.form().getName(),
                        "code", item.form().getCode(),
                        "bizType", safe(item.form().getBizType()),
                        "renderMode", safe(item.form().getRenderMode()),
                        "processId", item.process().getId(),
                        "processName", item.process().getName(),
                        "fieldAccessMap", fieldAccessMap(config, item.form().getId()),
                        "fieldPermissions", parseApprovalFieldPermissions(config.getFieldPermissionJson()).stream()
                                .filter(permission -> Objects.equals(permission.formId(), item.form().getId()))
                                .map(permission -> linkedMap(
                                        "formId", permission.formId(),
                                        "fieldKey", permission.fieldKey(),
                                        "visible", permission.visible(),
                                        "editable", permission.editable()
                                ))
                                .toList(),
                        "fields", toFormDetail(item.form(), item.form().getSchemaJson()).get("fields"),
                        "tableLayout", toFormDetail(item.form(), item.form().getSchemaJson()).get("tableLayout"),
                        "form", toFormDetail(item.form(), item.form().getSchemaJson()),
                        "process", toProcessDetail(item.process(), parseNodes(item.process().getDesignJson()))
                ))
                .toList();
    }

    private List<Long> approvalTemplateFormIds(WfApprovalConfig config) {
        LinkedHashSet<Long> ids = new LinkedHashSet<>(parseLongList(config == null ? null : config.getRelatedFormIdsJson()));
        if ((ids.isEmpty()) && config != null && config.getFormId() != null) {
            ids.add(config.getFormId());
        }
        return ids.stream().toList();
    }

    private String approvalTemplateName(WfApprovalConfig config) {
        if (config == null) {
            return "";
        }
        if (config.getName() != null && !config.getName().isBlank()) {
            return config.getName().trim();
        }
        ApprovalReadyForm form = approvalReadyForms(currentTenantId()).stream()
                .filter(item -> Objects.equals(item.form().getId(), config.getFormId()))
                .findFirst()
                .orElse(null);
        return form == null ? "审批模板" : defaultApprovalTemplateName(config, form.form(), form.process());
    }

    private String approvalTemplateCode(WfApprovalConfig config) {
        if (config == null) {
            return "";
        }
        if (config.getCode() != null && !config.getCode().isBlank()) {
            return config.getCode().trim();
        }
        ApprovalReadyForm form = approvalReadyForms(currentTenantId()).stream()
                .filter(item -> Objects.equals(item.form().getId(), config.getFormId()))
                .findFirst()
                .orElse(null);
        return form == null ? "" : defaultApprovalTemplateCode(config, form.form(), form.process());
    }

    private String defaultApprovalTemplateName(WfApprovalConfig config, WfFormDefinition form, WfProcessDefinition process) {
        if (config != null && config.getName() != null && !config.getName().isBlank()) {
            return config.getName().trim();
        }
        if (form != null && form.getName() != null && !form.getName().isBlank()) {
            return form.getName();
        }
        return process == null ? "审批模板" : safe(process.getName());
    }

    private String defaultApprovalTemplateCode(WfApprovalConfig config, WfFormDefinition form, WfProcessDefinition process) {
        if (config != null && config.getCode() != null && !config.getCode().isBlank()) {
            return config.getCode().trim();
        }
        if (form != null && form.getCode() != null && !form.getCode().isBlank()) {
            return "AP_" + form.getCode().trim().toUpperCase();
        }
        return process == null ? "" : "AP_" + safe(process.getCode()).trim().toUpperCase();
    }

    private boolean approvalTemplateReadable(WfApprovalConfig config) {
        if (config == null || !Boolean.TRUE.equals(config.getEnabled())) {
            return false;
        }
        return approvalTemplateConfigReadable(config);
    }

    private boolean approvalTemplateConfigReadable(WfApprovalConfig config) {
        if (config == null) {
            return false;
        }
        if (approvalTemplateAdminBypass()) {
            return true;
        }
        boolean visible = approvalScopeAllowed(parseApprovalScope(config.getVisibleScopeJson(), config.getVisibleRoleIdsJson()), true);
        boolean manageable = approvalScopeAllowed(parseApprovalScope(config.getManageScopeJson(), null), false);
        return visible || manageable;
    }

    private boolean approvalTemplateManageable(WfApprovalConfig config) {
        if (config == null) {
            return false;
        }
        if (approvalTemplateAdminBypass()) {
            return true;
        }
        return approvalScopeAllowed(parseApprovalScope(config.getManageScopeJson(), null), false);
    }

    private boolean approvalTemplateAdminBypass() {
        return accessControlService.canManageAllTenants() || accessControlService.isTenantAdmin();
    }

    private ApprovalScopeCfg parseApprovalScope(String json, String legacyRoleIdsJson) {
        ApprovalScopeCfg empty = new ApprovalScopeCfg(List.of(), List.of(), List.of());
        if (json == null || json.isBlank()) {
            if (legacyRoleIdsJson != null && !legacyRoleIdsJson.isBlank()) {
                return new ApprovalScopeCfg(parseLongList(legacyRoleIdsJson), List.of(), List.of());
            }
            return empty;
        }
        try {
            Map<String, Object> raw = objectMapper.readValue(json, new TypeReference<>() {});
            return new ApprovalScopeCfg(
                    toLongList(raw.get("roleIds")),
                    toLongList(raw.get("deptIds")),
                    toLongList(raw.get("userIds"))
            );
        } catch (Exception ignore) {
            return empty;
        }
    }

    private List<ApprovalFieldPermissionCfg> parseApprovalFieldPermissions(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ignore) {
            return List.of();
        }
    }

    private Map<String, Map<String, Object>> fieldAccessMap(WfApprovalConfig config, Long formId) {
        LinkedHashMap<String, Map<String, Object>> result = new LinkedHashMap<>();
        parseApprovalFieldPermissions(config == null ? null : config.getFieldPermissionJson()).stream()
                .filter(item -> Objects.equals(item.formId(), formId))
                .forEach(item -> result.put(item.fieldKey(), linkedMap(
                        "visible", Boolean.TRUE.equals(item.visible()),
                        "editable", Boolean.TRUE.equals(item.visible()) && Boolean.TRUE.equals(item.editable())
                )));
        return result;
    }

    private Map<String, Object> toScopeMap(ApprovalScopeCfg scope) {
        return linkedMap(
                "roleIds", scope.roleIds(),
                "deptIds", scope.deptIds(),
                "userIds", scope.userIds()
        );
    }

    private String scopeSummary(ApprovalScopeCfg scope) {
        long count = scope.roleIds().size() + scope.deptIds().size() + scope.userIds().size();
        return count == 0 ? "未限制" : "已配置 " + count + " 项";
    }

    private boolean approvalScopeAllowed(ApprovalScopeCfg scope, boolean defaultWhenEmpty) {
        if (scope == null) {
            return defaultWhenEmpty;
        }
        if (scope.roleIds().isEmpty() && scope.deptIds().isEmpty() && scope.userIds().isEmpty()) {
            return defaultWhenEmpty;
        }
        Long userId = currentUserId();
        Long deptId = currentUserDeptId();
        Set<Long> roleIds = accessControlService.currentRoleIds();
        return (userId != null && scope.userIds().contains(userId))
                || (deptId != null && scope.deptIds().contains(deptId))
                || scope.roleIds().stream().anyMatch(roleIds::contains);
    }

    private Long currentUserDeptId() {
        Long userId = currentUserId();
        if (userId == null) {
            return null;
        }
        SysUser user = userService.getById(userId);
        return user == null ? null : user.getDeptId();
    }

    private String normalizeModuleCode(String value) {
        String normalized = value == null ? "GENERAL" : value.trim().toUpperCase();
        return APPROVAL_MODULE_CODES.contains(normalized) ? normalized : "GENERAL";
    }

    private String moduleCodeByBizType(String bizType) {
        String normalized = safe(bizType).trim().toUpperCase();
        return switch (normalized) {
            case "LEAVE", "OVERTIME" -> "HR";
            case "EXPENSE" -> "FINANCE";
            case "SAFETY_CHECK", "HAZARD_RECTIFY", "MATERIAL_REVIEW", "HAZARD_CUSTOM" -> "SAFETY";
            case "PROJECT" -> "PROJECT";
            default -> "GENERAL";
        };
    }

    private List<Map<String, Object>> approvalModuleOptions() {
        return List.of(
                option("GENERAL", "通用业务"),
                option("HR", "人事审批"),
                option("FINANCE", "财务审批"),
                option("SAFETY", "安全管理"),
                option("PROJECT", "项目业务"),
                option("DICT", "字典项目")
        );
    }

    private String approvalModuleLabel(String moduleCode) {
        return approvalModuleOptions().stream()
                .filter(item -> Objects.equals(item.get("value"), normalizeModuleCode(moduleCode)))
                .map(item -> String.valueOf(item.get("label")))
                .findFirst()
                .orElse("通用业务");
    }

    private int nextApprovalTemplateSort(Long tenantId) {
        return approvalConfigList(tenantId).stream()
                .map(WfApprovalConfig::getSort)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0) + 10;
    }

    private WfApprovalConfig approvalConfigByForm(Long tenantId, Long formId) {
        if (formId == null) {
            return null;
        }
        ensureApprovalConfigTemplates(tenantId);
        return approvalConfigList(tenantId).stream()
                .filter(item -> approvalTemplateFormIds(item).contains(formId))
                .findFirst()
                .orElse(null);
    }

    private String validateApprovalSubmitAccess(WfApprovalConfig config) {
        if (config == null) {
            return null;
        }
        if (!approvalTemplateReadable(config)) {
            return "当前账号无权查看该审批模板";
        }
        if (!approvalScopeAllowed(parseApprovalScope(config.getSubmitScopeJson(), null), true)) {
            return "当前账号无权发起该审批模板";
        }
        return null;
    }

    private List<FormFieldCfg> applyApprovalFieldPermissions(List<FormFieldCfg> fields, WfApprovalConfig config, Long formId) {
        if (config == null || formId == null) {
            return fields;
        }
        Map<String, ApprovalFieldPermissionCfg> permissionMap = parseApprovalFieldPermissions(config.getFieldPermissionJson()).stream()
                .filter(item -> Objects.equals(item.formId(), formId))
                .collect(Collectors.toMap(ApprovalFieldPermissionCfg::fieldKey, item -> item, (left, right) -> right, LinkedHashMap::new));
        if (permissionMap.isEmpty()) {
            return fields;
        }
        return fields.stream()
                .map(field -> {
                    ApprovalFieldPermissionCfg permission = permissionMap.get(field.fieldKey());
                    if (permission == null) {
                        return field;
                    }
                    return new FormFieldCfg(
                            field.fieldKey(),
                            field.label(),
                            field.controlType(),
                            Boolean.TRUE.equals(permission.visible()) && Boolean.TRUE.equals(field.required()),
                            Boolean.TRUE.equals(permission.visible()) && bool(field.formVisible(), true),
                            Boolean.TRUE.equals(permission.visible()) && bool(field.tableVisible(), true),
                            field.placeholder(),
                            field.defaultValue(),
                            field.options(),
                            field.sort(),
                            field.span(),
                            field.dataSourceType(),
                            field.dataSourceCode(),
                            field.templateConfig()
                    );
                })
                .toList();
    }

    private String validateApprovalFieldAccess(List<FormFieldCfg> fields, Map<String, Object> data) {
        if (fields == null || data == null || data.isEmpty()) {
            return null;
        }
        Set<String> allowedFieldKeys = fields.stream()
                .filter(field -> bool(field.formVisible(), true) || bool(field.tableVisible(), true))
                .map(FormFieldCfg::fieldKey)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        for (String key : data.keySet()) {
            if (!allowedFieldKeys.contains(key)) {
                return "字段“" + key + "”无编辑权限";
            }
        }
        return null;
    }

    private Map<String, Object> sanitizeApprovalData(List<FormFieldCfg> fields, Map<String, Object> data) {
        if (fields == null || data == null || data.isEmpty()) {
            return data == null ? Map.of() : data;
        }
        Set<String> allowedFieldKeys = fields.stream()
                .filter(field -> bool(field.formVisible(), true) || bool(field.tableVisible(), true))
                .map(FormFieldCfg::fieldKey)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        data.forEach((key, value) -> {
            if (allowedFieldKeys.contains(key)) {
                result.put(key, value);
            }
        });
        return result;
    }

    private String validateApprovalTemplateReq(Long tenantId, ApprovalTemplateReq req, Long currentId) {
        if (req.formIds() == null || req.formIds().isEmpty()) {
            return "请至少关联一个表单";
        }
        if (!APPROVAL_MODULE_CODES.contains(normalizeModuleCode(req.moduleCode()))) {
            return "关联业务模块无效";
        }
        if (approvalConfigService.count(new LambdaQueryWrapper<WfApprovalConfig>()
                .eq(WfApprovalConfig::getTenantId, tenantId)
                .eq(WfApprovalConfig::getCode, req.code().trim())
                .ne(currentId != null, WfApprovalConfig::getId, currentId)) > 0) {
            return "模板编码已存在";
        }
        List<ApprovalReadyForm> readyForms = approvalReadyForms(tenantId);
        Map<Long, ApprovalReadyForm> readyMap = readyForms.stream()
                .collect(Collectors.toMap(item -> item.form().getId(), item -> item, (left, right) -> left, LinkedHashMap::new));
        List<Long> formIds = distinctLongs(req.formIds());
        if (formIds.stream().anyMatch(formId -> !readyMap.containsKey(formId))) {
            return "关联表单包含未启用或未绑定有效流程的表单";
        }
        Set<Long> duplicatedFormIds = approvalConfigList(tenantId).stream()
                .filter(item -> !Objects.equals(item.getId(), currentId))
                .flatMap(item -> approvalTemplateFormIds(item).stream())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (formIds.stream().anyMatch(duplicatedFormIds::contains)) {
            return "关联表单已被其他审批模板占用";
        }
        String scopeMessage = validateApprovalScope(tenantId, req.visibleScope(), "可见权限");
        if (scopeMessage != null) {
            return scopeMessage;
        }
        scopeMessage = validateApprovalScope(tenantId, req.manageScope(), "可管理权限");
        if (scopeMessage != null) {
            return scopeMessage;
        }
        scopeMessage = validateApprovalScope(tenantId, req.submitScope(), "提交权限");
        if (scopeMessage != null) {
            return scopeMessage;
        }
        scopeMessage = validateApprovalScope(tenantId, req.editScope(), "编辑权限");
        if (scopeMessage != null) {
            return scopeMessage;
        }
        return validateApprovalFieldPermissions(formIds, readyMap, req.fieldPermissions());
    }

    private String validateApprovalScope(Long tenantId, ApprovalScopeReq scope, String label) {
        ApprovalScopeCfg normalized = normalizeApprovalScope(scope);
        if (!normalized.roleIds().isEmpty()) {
            long count = roleService.count(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getTenantId, tenantId)
                    .in(SysRole::getId, normalized.roleIds()));
            if (count != normalized.roleIds().size()) {
                return label + "包含无效角色";
            }
        }
        if (!normalized.deptIds().isEmpty()) {
            long count = deptService.count(new LambdaQueryWrapper<SysDept>()
                    .eq(SysDept::getTenantId, tenantId)
                    .in(SysDept::getId, normalized.deptIds()));
            if (count != normalized.deptIds().size()) {
                return label + "包含无效部门";
            }
        }
        if (!normalized.userIds().isEmpty()) {
            long count = userService.count(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getTenantId, tenantId)
                    .in(SysUser::getId, normalized.userIds()));
            if (count != normalized.userIds().size()) {
                return label + "包含无效人员";
            }
        }
        return null;
    }

    private String validateApprovalFieldPermissions(List<Long> formIds, Map<Long, ApprovalReadyForm> readyMap, List<ApprovalFieldPermissionReq> fieldPermissions) {
        List<ApprovalFieldPermissionReq> normalized = fieldPermissions == null ? List.of() : fieldPermissions.stream()
                .filter(Objects::nonNull)
                .toList();
        Set<String> seen = new LinkedHashSet<>();
        for (ApprovalFieldPermissionReq permission : normalized) {
            if (!formIds.contains(permission.formId())) {
                return "字段权限包含未关联表单";
            }
            ApprovalReadyForm form = readyMap.get(permission.formId());
            if (form == null) {
                return "字段权限包含无效表单";
            }
            boolean exists = parseFields(form.form().getSchemaJson()).stream()
                    .anyMatch(field -> Objects.equals(field.fieldKey(), permission.fieldKey()));
            if (!exists) {
                return "字段权限包含无效字段";
            }
            String key = permission.formId() + "::" + permission.fieldKey();
            if (!seen.add(key)) {
                return "字段权限存在重复配置";
            }
            if (!Boolean.TRUE.equals(permission.visible()) && Boolean.TRUE.equals(permission.editable())) {
                return "字段不可见时不能设置为可编辑";
            }
        }
        return null;
    }

    private void fillApprovalConfig(WfApprovalConfig config, ApprovalTemplateReq req, Long tenantId) {
        List<Long> formIds = distinctLongs(req.formIds());
        Map<Long, ApprovalReadyForm> readyMap = approvalReadyForms(tenantId).stream()
                .collect(Collectors.toMap(item -> item.form().getId(), item -> item, (left, right) -> left, LinkedHashMap::new));
        ApprovalReadyForm primary = readyMap.get(formIds.get(0));
        config.setName(req.name().trim());
        config.setCode(req.code().trim());
        config.setDescription(trimToNull(req.description()));
        config.setModuleCode(normalizeModuleCode(req.moduleCode()));
        config.setFormId(primary.form().getId());
        config.setProcessId(primary.process().getId());
        config.setRelatedFormIdsJson(writeJson(formIds));
        config.setEnabled(Boolean.TRUE.equals(req.enabled()));
        ApprovalScopeCfg visibleScope = normalizeApprovalScope(req.visibleScope());
        config.setVisibleRoleIdsJson(writeJson(visibleScope.roleIds()));
        config.setVisibleScopeJson(writeJson(visibleScope));
        config.setManageScopeJson(writeJson(normalizeApprovalScope(req.manageScope())));
        config.setSubmitScopeJson(writeJson(normalizeApprovalScope(req.submitScope())));
        config.setEditScopeJson(writeJson(normalizeApprovalScope(req.editScope())));
        List<ApprovalFieldPermissionCfg> fieldPermissions = req.fieldPermissions() == null ? List.of() : req.fieldPermissions().stream()
                .filter(Objects::nonNull)
                .map(item -> new ApprovalFieldPermissionCfg(
                        item.formId(),
                        item.fieldKey().trim(),
                        Boolean.TRUE.equals(item.visible()),
                        Boolean.TRUE.equals(item.visible()) && Boolean.TRUE.equals(item.editable())
                ))
                .toList();
        config.setFieldPermissionJson(writeJson(fieldPermissions));
    }

    private ApprovalScopeCfg normalizeApprovalScope(ApprovalScopeReq scope) {
        if (scope == null) {
            return new ApprovalScopeCfg(List.of(), List.of(), List.of());
        }
        return new ApprovalScopeCfg(
                distinctLongs(scope.roleIds()),
                distinctLongs(scope.deptIds()),
                distinctLongs(scope.userIds())
        );
    }

    private String validateRecordData(List<FormFieldCfg> fields, Map<String, Object> data) {
        if (data == null) {
            return "表单数据不能为空";
        }
        for (FormFieldCfg field : fields) {
            Object value = data.get(field.fieldKey());
            if (bool(field.required(), false)) {
                if ("RICH_TABLE".equals(field.controlType()) && !hasRichTableContent(value)) {
                    return "字段“" + field.label() + "”不能为空";
                }
                if (value == null) {
                    return "字段“" + field.label() + "”不能为空";
                }
                if (value instanceof String stringValue && stringValue.isBlank()) {
                    return "字段“" + field.label() + "”不能为空";
                }
                if (value instanceof Collection<?> collection && collection.isEmpty()) {
                    return "字段“" + field.label() + "”不能为空";
                }
            }
            if ("RICH_TABLE".equals(field.controlType()) && !isRichTableValue(value)) {
                return "字段“" + field.label() + "”格式不正确";
            }
        }
        return null;
    }

    private void fillForm(WfFormDefinition form, FormReq req) {
        SysUser manager = req.managerId() == null ? null : userService.getById(req.managerId());
        form.setName(req.name().trim());
        form.setCode(req.code().trim());
        form.setBizType(req.bizType().trim());
        form.setRenderMode(req.renderMode().trim());
        form.setCategory(trimToNull(req.category()));
        form.setApprovalEnabled(Boolean.TRUE.equals(req.approvalEnabled()));
        form.setProcessId(Boolean.TRUE.equals(req.approvalEnabled()) ? req.processId() : null);
        form.setManagerId(manager == null ? null : manager.getId());
        form.setManagerName(manager == null ? null : displayName(manager));
        form.setVisibleMemberIdsJson(writeJson(req.visibleMemberIds() == null ? List.of() : req.visibleMemberIds().stream().distinct().toList()));
        form.setDescription(trimToNull(req.description()));
        List<FormFieldCfg> fields = req.fields().stream().map(field -> new FormFieldCfg(
                field.fieldKey().trim(),
                field.label().trim(),
                field.controlType().trim(),
                field.required() == null ? Boolean.FALSE : field.required(),
                field.formVisible() == null ? Boolean.TRUE : field.formVisible(),
                field.tableVisible() == null ? Boolean.TRUE : field.tableVisible(),
                trimToNull(field.placeholder()),
                trimToNull(field.defaultValue()),
                field.options() == null ? List.of() : field.options().stream()
                        .map(option -> new OptionCfg(option.itemValue().trim(), option.itemLabel().trim()))
                        .toList(),
                field.sort() == null ? 0 : field.sort(),
                field.span() == null ? 12 : field.span(),
                normalizeDataSourceType(field.controlType(), field.dataSourceType()),
                normalizeDataSourceCode(field.dataSourceCode()),
                "RICH_TABLE".equals(field.controlType().trim()) ? normalizeRichTableTemplate(field.templateConfig()) : null
        )).toList();
        form.setSchemaJson(writeFormSchema(fields, normalizeTableLayoutReq(req.tableLayout(), fields)));
        form.setEnabled(req.enabled());
    }

    private void fillProcess(WfProcessDefinition process, ProcessReq req) {
        process.setFormId(req.formId());
        process.setName(req.name().trim());
        process.setCode(req.code().trim());
        process.setBizType(req.bizType().trim());
        process.setDescription(trimToNull(req.description()));

        List<ProcessNodeReq> sortedReqNodes = req.nodes().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(node -> node.sort() == null ? 0 : node.sort()))
                .toList();

        List<ProcessNodeCfg> nodes = new ArrayList<>();
        String firstNodeKey = sortedReqNodes.isEmpty() ? "END" : nodeKeyOf(sortedReqNodes.get(0), 1);
        nodes.add(new ProcessNodeCfg(
                "START",
                "开始",
                "START",
                "INITIATOR",
                null,
                null,
                null,
                0,
                "",
                firstNodeKey,
                "ANY_ONE",
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                null
        ));

        for (int index = 0; index < sortedReqNodes.size(); index++) {
            ProcessNodeReq node = sortedReqNodes.get(index);
            String nodeType = node.nodeType().trim();
            String nodeKey = nodeKeyOf(node, index + 1);
            String defaultNext = index + 1 < sortedReqNodes.size() ? nodeKeyOf(sortedReqNodes.get(index + 1), index + 2) : "END";
            if ("APPROVAL".equals(nodeType)) {
                nodes.add(new ProcessNodeCfg(
                        nodeKey,
                        node.nodeName().trim(),
                        "APPROVAL",
                        node.approverType().trim(),
                        node.approverUserId(),
                        node.approverRoleId(),
                        node.approverDeptId(),
                        "MULTI_LEVEL_DEPT_MANAGER".equals(node.approverType().trim()) ? number(node.approverLevel(), 1) : null,
                        node.sort() == null ? index + 1 : node.sort(),
                        trimToNull(node.remark()) == null ? "" : node.remark().trim(),
                        trimToNull(node.nextNodeKey()) == null ? defaultNext : node.nextNodeKey().trim(),
                        normalizeApprovalMode(node.approvalMode()),
                        distinctLongs(node.ccUserIds()),
                        distinctLongs(node.ccRoleIds()),
                        distinctLongs(node.ccDeptIds()),
                        List.of(),
                        null
                ));
            } else {
                List<ConditionBranchCfg> branches = node.branches() == null ? List.of() : node.branches().stream()
                        .filter(Objects::nonNull)
                        .sorted(Comparator.comparing(branch -> branch.sort() == null ? 0 : branch.sort()))
                        .map(branch -> new ConditionBranchCfg(
                                trimToNull(branch.branchKey()) == null ? nodeKey + "_branch_" + (branch.sort() == null ? 0 : branch.sort()) : branch.branchKey().trim(),
                                trimToNull(branch.branchName()) == null ? "条件分支" : branch.branchName().trim(),
                                branch.fieldKey().trim(),
                                branch.operator().trim(),
                                trimToNull(branch.compareValue()) == null ? "" : branch.compareValue().trim(),
                                branch.nextNodeKey().trim(),
                                branch.sort() == null ? 0 : branch.sort()
                        )).toList();
                nodes.add(new ProcessNodeCfg(
                        nodeKey,
                        node.nodeName().trim(),
                        "CONDITION",
                        "INITIATOR",
                        null,
                        null,
                        null,
                        null,
                        node.sort() == null ? index + 1 : node.sort(),
                        trimToNull(node.remark()) == null ? "" : node.remark().trim(),
                        null,
                        "ANY_ONE",
                        List.of(),
                        List.of(),
                        List.of(),
                        branches,
                        trimToNull(node.defaultNextNodeKey()) == null ? defaultNext : node.defaultNextNodeKey().trim()
                ));
            }
        }
        nodes.add(new ProcessNodeCfg(
                "END",
                "结束",
                "END",
                "INITIATOR",
                null,
                null,
                null,
                sortedReqNodes.size() + 1,
                "",
                null,
                "ANY_ONE",
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                null
        ));
        process.setDesignJson(writeJson(normalizeProcessNodes(nodes)));
        process.setEnabled(req.enabled());
    }

    private WfFormRecord saveStandaloneRecord(WfFormDefinition form, String title, Map<String, Object> data, List<FormFieldCfg> fields, String status) {
        Optional<SysUser> currentUser = accessControlService.currentUser();
        WfFormRecord record = new WfFormRecord();
        record.setTenantId(form.getTenantId());
        record.setFormId(form.getId());
        record.setTitle(title == null || title.isBlank() ? form.getName() : title.trim());
        record.setBizType(form.getBizType());
        record.setStatus(status);
        record.setSchemaJson(form.getSchemaJson());
        record.setDataJson(writeJson(normalizeFormData(fields, data)));
        currentUser.ifPresent(user -> {
            record.setCreatedBy(user.getId());
            record.setCreatedByName(displayName(user));
        });
        formRecordService.save(record);
        return record;
    }

    private Map<String, Object> startProcessInternal(WfProcessDefinition process, WfFormDefinition form, String title, Map<String, Object> data) {
        List<FormFieldCfg> fields = parseFields(form.getSchemaJson());
        String dataMessage = validateRecordData(fields, data);
        if (dataMessage != null) {
            return fail(dataMessage);
        }

        Optional<SysUser> starter = accessControlService.currentUser();
        if (starter.isEmpty()) {
            return fail("当前用户信息缺失");
        }

        WfFormRecord record = saveStandaloneRecord(form, title, data, fields, "SUBMITTED");
        List<ProcessNodeCfg> nodes = parseNodes(process.getDesignJson());
        Map<String, Object> normalizedData = normalizeFormData(fields, data);

        WfProcessInstance instance = new WfProcessInstance();
        instance.setTenantId(process.getTenantId());
        instance.setProcessId(process.getId());
        instance.setFormId(form.getId());
        instance.setFormRecordId(record.getId());
        instance.setSerialNo("WF" + LocalDateTime.now().format(SERIAL_FORMATTER));
        instance.setTitle(title == null || title.isBlank() ? process.getName() : title.trim());
        instance.setBizType(process.getBizType());
        instance.setStatus("IN_PROGRESS");
        instance.setStarterId(starter.get().getId());
        instance.setStarterName(displayName(starter.get()));
        instance.setStartTime(LocalDateTime.now());
        instance.setFormSchemaJson(form.getSchemaJson());
        instance.setProcessDesignJson(writeJson(nodes));
        instance.setDataJson(writeJson(normalizedData));
        processInstanceService.save(instance);

        record.setProcessId(process.getId());
        record.setProcessInstanceId(instance.getId());
        record.setStatus("IN_PROGRESS");
        formRecordService.updateById(record);

        String startMessage = advanceInstance(process, instance, nodes, "START", starter.get());
        if (startMessage != null) {
            return fail(startMessage);
        }
        return ok(Map.of(
                "instanceId", instance.getId(),
                "recordId", record.getId(),
                "sourceType", "PROCESS",
                "requiresApproval", true,
                "preview", previewRoute(process.getTenantId(), nodes, parseJsonMap(instance.getDataJson()), starter.get().getId())
        ));
    }

    private boolean formApprovalReady(WfFormDefinition form, Long processId) {
        return form != null
                && Boolean.TRUE.equals(form.getApprovalEnabled())
                && form.getProcessId() != null
                && Objects.equals(form.getProcessId(), processId);
    }

    private WfProcessDefinition boundProcessDefinition(WfFormDefinition form) {
        if (form == null || form.getProcessId() == null) {
            return null;
        }
        WfProcessDefinition process = processDefinitionService.getById(form.getProcessId());
        if (!processAccessible(process) || !Objects.equals(process.getFormId(), form.getId())) {
            return null;
        }
        return process;
    }

    private List<SysUser> resolveApprovers(Long tenantId, ProcessNodeCfg node, Long starterId, Map<String, Object> data) {
        if (node == null) {
            return List.of();
        }
        if ("INITIATOR".equals(node.approverType())) {
            SysUser starter = userService.getById(starterId);
            return starter == null ? List.of() : List.of(starter);
        }
        if ("DEPT_MANAGER".equals(node.approverType())) {
            SysUser manager = deptManagerOfStarter(tenantId, starterId);
            return manager == null ? List.of() : List.of(manager);
        }
        if ("MULTI_LEVEL_DEPT_MANAGER".equals(node.approverType())) {
            return multiLevelDeptManagers(tenantId, starterId, number(node.approverLevel(), 1));
        }
        if ("USER".equals(node.approverType()) && node.approverUserId() != null) {
            SysUser user = userService.getById(node.approverUserId());
            return user == null || !Objects.equals(user.getTenantId(), tenantId) ? List.of() : List.of(user);
        }
        if ("ROLE".equals(node.approverType()) && node.approverRoleId() != null) {
            List<Long> userIds = userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                            .eq(SysUserRole::getTenantId, tenantId)
                            .eq(SysUserRole::getRoleId, node.approverRoleId()))
                    .stream()
                    .map(SysUserRole::getUserId)
                    .distinct()
                    .toList();
            if (userIds.isEmpty()) {
                return List.of();
            }
            return userService.listByIds(userIds).stream()
                    .filter(user -> Objects.equals(user.getTenantId(), tenantId))
                    .filter(user -> Boolean.TRUE.equals(user.getEnabled()))
                    .sorted(Comparator.comparing(SysUser::getId))
                    .toList();
        }
        if ("DEPT".equals(node.approverType())) {
            Long deptId = resolveApproverDeptId(tenantId, node, starterId, data);
            if (deptId == null) {
                return List.of();
            }
            return userService.list(new LambdaQueryWrapper<SysUser>()
                            .eq(SysUser::getTenantId, tenantId)
                            .eq(SysUser::getDeptId, deptId)
                            .eq(SysUser::getEnabled, true)
                            .orderByAsc(SysUser::getId))
                    .stream()
                    .toList();
        }
        return List.of();
    }

    private Long resolveApproverDeptId(Long tenantId, ProcessNodeCfg node, Long starterId, Map<String, Object> data) {
        if (node.approverDeptId() != null && node.approverDeptId() > 0) {
            SysDept dept = deptService.getById(node.approverDeptId());
            return dept != null && Objects.equals(dept.getTenantId(), tenantId) ? dept.getId() : null;
        }
        Long projectId = toLong(data == null ? null : data.get("projectId"));
        if (projectId != null) {
            ScmProject project = projectService.getById(projectId);
            if (project != null && Objects.equals(project.getTenantId(), tenantId)) {
                return project.getDeptId();
            }
        }
        SysUser starter = userService.getById(starterId);
        return starter == null || !Objects.equals(starter.getTenantId(), tenantId) ? null : starter.getDeptId();
    }

    private SysUser deptManagerOfStarter(Long tenantId, Long starterId) {
        SysUser starter = userService.getById(starterId);
        if (starter == null || !Objects.equals(starter.getTenantId(), tenantId) || starter.getDeptId() == null) {
            return null;
        }
        SysDept dept = deptService.getById(starter.getDeptId());
        if (dept == null || !Objects.equals(dept.getTenantId(), tenantId) || dept.getLeaderUserId() == null) {
            return null;
        }
        SysUser manager = userService.getById(dept.getLeaderUserId());
        return manager == null || !Objects.equals(manager.getTenantId(), tenantId) || !Boolean.TRUE.equals(manager.getEnabled()) ? null : manager;
    }

    private List<SysUser> multiLevelDeptManagers(Long tenantId, Long starterId, int levelCount) {
        SysUser starter = userService.getById(starterId);
        if (starter == null || !Objects.equals(starter.getTenantId(), tenantId) || starter.getDeptId() == null) {
            return List.of();
        }
        int targetLevels = Math.max(1, Math.min(levelCount, 10));
        LinkedHashMap<Long, SysUser> managers = new LinkedHashMap<>();
        Long currentDeptId = starter.getDeptId();
        int safety = 0;
        while (currentDeptId != null && currentDeptId > 0 && managers.size() < targetLevels && safety++ < 30) {
            SysDept dept = deptService.getById(currentDeptId);
            if (dept == null || !Objects.equals(dept.getTenantId(), tenantId)) {
                break;
            }
            if (dept.getLeaderUserId() != null && !managers.containsKey(dept.getLeaderUserId())) {
                SysUser manager = userService.getById(dept.getLeaderUserId());
                if (manager != null && Objects.equals(manager.getTenantId(), tenantId) && Boolean.TRUE.equals(manager.getEnabled())) {
                    managers.put(manager.getId(), manager);
                }
            }
            currentDeptId = dept.getParentId();
        }
        return managers.values().stream().toList();
    }

    private ScmProject resolveProjectContext(Long projectId) {
        if (projectId == null || projectId <= 0) {
            return null;
        }
        ScmProject project = projectService.getById(projectId);
        if (project == null || !Objects.equals(project.getTenantId(), currentTenantId())) {
            return null;
        }
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(project.getTenantId());
        Set<Long> memberUserIds = membersByProject(List.of(project.getId())).getOrDefault(project.getId(), List.of())
                .stream()
                .map(ScmProjectMember::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return projectVisible(project, dataScope, memberUserIds) ? project : null;
    }

    private Map<String, Object> mergeProjectContext(List<FormFieldCfg> fields, Map<String, Object> data, ScmProject project) {
        Map<String, Object> merged = data == null ? new LinkedHashMap<>() : new LinkedHashMap<>(data);
        if (project == null) {
            return merged;
        }
        for (FormFieldCfg field : fields) {
            if (merged.containsKey(field.fieldKey()) && merged.get(field.fieldKey()) != null && !(merged.get(field.fieldKey()) instanceof String str && str.isBlank())) {
                continue;
            }
            Object contextValue = projectContextValue(field, project);
            if (contextValue != null) {
                merged.put(field.fieldKey(), contextValue);
            }
        }
        merged.putIfAbsent("projectId", project.getId());
        return merged;
    }

    private Object projectContextValue(FormFieldCfg field, ScmProject project) {
        String fieldKey = safe(field.fieldKey()).trim();
        String sourceCode = normalizeDataSourceCode(field.dataSourceCode());
        if ("PROJECT".equals(sourceCode) || "projectId".equalsIgnoreCase(fieldKey)) {
            return project.getId();
        }
        if ("projectName".equalsIgnoreCase(fieldKey) || "name".equalsIgnoreCase(fieldKey)) {
            return project.getName();
        }
        if ("projectCode".equalsIgnoreCase(fieldKey) || "code".equalsIgnoreCase(fieldKey)) {
            return project.getCode();
        }
        if (("DEPT".equals(sourceCode) || "deptId".equalsIgnoreCase(fieldKey) || "projectDeptId".equalsIgnoreCase(fieldKey))
                && project.getDeptId() != null) {
            return project.getDeptId();
        }
        if (("USER".equalsIgnoreCase(field.controlType()) || "managerId".equalsIgnoreCase(fieldKey) || "projectManagerId".equalsIgnoreCase(fieldKey))
                && project.getManagerId() != null) {
            return project.getManagerId();
        }
        if ("safeDays".equalsIgnoreCase(fieldKey) && project.getSafeDays() != null) {
            return project.getSafeDays();
        }
        if ("location".equalsIgnoreCase(fieldKey) || "projectLocation".equalsIgnoreCase(fieldKey)) {
            return trimToNull(project.getLocation());
        }
        return null;
    }

    private void appendProjectLaunchLog(ScmProject project, WfFormDefinition form, boolean approvalEnabled, String title, Map<String, Object> result) {
        if (project == null || form == null) {
            return;
        }
        ScmProjectLog log = new ScmProjectLog();
        log.setTenantId(project.getTenantId());
        log.setProjectId(project.getId());
        log.setActionType(approvalEnabled ? "PROJECT_APPROVAL_STARTED" : "PROJECT_FORM_SUBMITTED");
        log.setActionLabel(approvalEnabled ? "发起安全审批" : "提交安全表单");
        String recordId = String.valueOf(result.getOrDefault(approvalEnabled ? "recordId" : "id", ""));
        String instanceId = approvalEnabled ? String.valueOf(result.getOrDefault("instanceId", "")) : "";
        String launchTitle = trimToNull(title) == null ? form.getName() : title.trim();
        log.setContent((approvalEnabled ? "从项目发起审批：" : "从项目提交表单：")
                + launchTitle
                + "，模板为 " + form.getName()
                + (recordId.isBlank() ? "" : "，记录ID：" + recordId)
                + (instanceId.isBlank() ? "" : "，实例ID：" + instanceId)
                + "。");
        accessControlService.currentUser().ifPresent(user -> {
            log.setOperatorId(user.getId());
            log.setOperatorName(displayName(user));
        });
        if (log.getOperatorName() == null || log.getOperatorName().isBlank()) {
            log.setOperatorName("系统");
        }
        projectLogService.save(log);
    }

    private void notifyCcUsers(Long tenantId, Long processId, WfProcessInstance instance, ProcessNodeCfg node) {
        List<CcRecipient> recipients = resolveCcRecipients(tenantId, node);
        if (recipients.isEmpty()) {
            return;
        }
        Set<Long> existingUserIds = processCcRecordService.list(new LambdaQueryWrapper<WfProcessCcRecord>()
                        .eq(WfProcessCcRecord::getInstanceId, instance.getId())
                        .eq(WfProcessCcRecord::getNodeKey, node.nodeKey()))
                .stream()
                .map(WfProcessCcRecord::getRecipientUserId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<WfProcessCcRecord> list = recipients.stream()
                .filter(recipient -> !existingUserIds.contains(recipient.userId()))
                .map(recipient -> {
                    WfProcessCcRecord record = new WfProcessCcRecord();
                    record.setTenantId(tenantId);
                    record.setInstanceId(instance.getId());
                    record.setProcessId(processId);
                    record.setNodeKey(node.nodeKey());
                    record.setNodeName(node.nodeName());
                    record.setRecipientUserId(recipient.userId());
                    record.setRecipientUserName(recipient.userName());
                    record.setSourceType(recipient.sourceType());
                    record.setSourceId(recipient.sourceId());
                    record.setSourceName(recipient.sourceName());
                    record.setStatus("NOTIFIED");
                    record.setNotifiedTime(LocalDateTime.now());
                    return record;
                })
                .toList();
        if (!list.isEmpty()) {
            processCcRecordService.saveBatch(list);
        }
    }

    private List<CcRecipient> resolveCcRecipients(Long tenantId, ProcessNodeCfg node) {
        LinkedHashMap<Long, CcRecipient> recipients = new LinkedHashMap<>();
        distinctLongs(node.ccUserIds()).forEach(userId -> {
            SysUser user = userService.getById(userId);
            if (user != null && Objects.equals(user.getTenantId(), tenantId) && Boolean.TRUE.equals(user.getEnabled())) {
                recipients.put(user.getId(), new CcRecipient(user.getId(), displayName(user), "USER", user.getId(), displayName(user)));
            }
        });
        distinctLongs(node.ccRoleIds()).forEach(roleId -> {
            SysRole role = roleService.getById(roleId);
            if (role == null || !Objects.equals(role.getTenantId(), tenantId)) {
                return;
            }
            List<Long> userIds = userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                            .eq(SysUserRole::getTenantId, tenantId)
                            .eq(SysUserRole::getRoleId, roleId))
                    .stream()
                    .map(SysUserRole::getUserId)
                    .distinct()
                    .toList();
            userService.listByIds(userIds).stream()
                    .filter(user -> Objects.equals(user.getTenantId(), tenantId))
                    .filter(user -> Boolean.TRUE.equals(user.getEnabled()))
                    .forEach(user -> recipients.putIfAbsent(user.getId(), new CcRecipient(
                            user.getId(),
                            displayName(user),
                            "ROLE",
                            roleId,
                            safe(role.getName())
                    )));
        });
        distinctLongs(node.ccDeptIds()).forEach(deptId -> {
            SysDept dept = deptService.getById(deptId);
            if (dept == null || !Objects.equals(dept.getTenantId(), tenantId)) {
                return;
            }
            userService.list(new LambdaQueryWrapper<SysUser>()
                            .eq(SysUser::getTenantId, tenantId)
                            .eq(SysUser::getDeptId, deptId)
                            .eq(SysUser::getEnabled, true))
                    .forEach(user -> recipients.putIfAbsent(user.getId(), new CcRecipient(
                            user.getId(),
                            displayName(user),
                            "DEPT",
                            deptId,
                            safe(dept.getName())
                    )));
        });
        return List.copyOf(recipients.values());
    }

    private Map<String, Object> toFormDetail(WfFormDefinition form, String schemaJson) {
        List<FormFieldCfg> fields = parseFields(schemaJson);
        return toFormDetail(form, fields, parseTableLayout(schemaJson, fields));
    }

    private Map<String, Object> toFormDetail(WfFormDefinition form, List<FormFieldCfg> fields, List<TableLayoutCfg> tableLayout) {
        Map<Long, SysUser> userMap = userMap(form.getTenantId());
        List<Long> visibleMemberIds = parseLongList(form.getVisibleMemberIdsJson());
        LinkedHashMap<String, Object> detail = new LinkedHashMap<>();
        detail.put("id", form.getId());
        detail.put("name", form.getName());
        detail.put("code", form.getCode());
        detail.put("bizType", safe(form.getBizType()));
        detail.put("renderMode", safe(form.getRenderMode()));
        detail.put("category", safe(form.getCategory()));
        detail.put("approvalEnabled", Boolean.TRUE.equals(form.getApprovalEnabled()));
        detail.put("processId", form.getProcessId() == null ? 0L : form.getProcessId());
        WfProcessDefinition boundProcess = boundProcessDefinition(form);
        detail.put("processName", boundProcess == null ? "" : safe(boundProcess.getName()));
        detail.put("managerId", form.getManagerId() == null ? 0L : form.getManagerId());
        detail.put("managerName", formManagerName(form, userMap));
        detail.put("visibleMemberIds", visibleMemberIds);
        detail.put("visibleMembers", visibleMemberIds.stream()
                .map(userMap::get)
                .filter(Objects::nonNull)
                .map(user -> linkedMap(
                        "id", user.getId(),
                        "name", displayName(user),
                        "username", safe(user.getUsername())
                ))
                .toList());
        detail.put("description", safe(form.getDescription()));
        detail.put("enabled", Boolean.TRUE.equals(form.getEnabled()));
        detail.put("fields", fields.stream().map(this::toFieldMap).toList());
        detail.put("tableLayout", tableLayout.stream().map(this::toTableLayoutMap).toList());
        detail.put("createTime", form.getCreateTime());
        detail.put("updateTime", form.getUpdateTime());
        return detail;
    }

    private Map<String, Object> toProcessDetail(WfProcessDefinition process, List<ProcessNodeCfg> nodes) {
        LinkedHashMap<String, Object> detail = new LinkedHashMap<>();
        detail.put("id", process.getId());
        detail.put("formId", process.getFormId());
        detail.put("name", process.getName());
        detail.put("code", process.getCode());
        detail.put("bizType", safe(process.getBizType()));
        detail.put("description", safe(process.getDescription()));
        detail.put("enabled", Boolean.TRUE.equals(process.getEnabled()));
        detail.put("nodes", nodes.stream()
                .filter(node -> !"START".equals(node.nodeType()) && !"END".equals(node.nodeType()))
                .map(this::toNodeMap)
                .toList());
        detail.put("createTime", process.getCreateTime());
        detail.put("updateTime", process.getUpdateTime());
        return detail;
    }

    private Map<String, Object> toFieldMap(FormFieldCfg field) {
        return linkedMap(
                "fieldKey", field.fieldKey(),
                "label", field.label(),
                "controlType", field.controlType(),
                "required", bool(field.required(), false),
                "formVisible", bool(field.formVisible(), true),
                "tableVisible", bool(field.tableVisible(), true),
                "placeholder", safe(field.placeholder()),
                "defaultValue", safe(field.defaultValue()),
                "options", field.options().stream().map(option -> Map.of(
                        "itemValue", option.itemValue(),
                        "itemLabel", option.itemLabel()
                )).toList(),
                "sort", number(field.sort(), 0),
                "span", number(field.span(), 12),
                "dataSourceType", safe(field.dataSourceType()),
                "dataSourceCode", safe(field.dataSourceCode()),
                "templateConfig", "RICH_TABLE".equals(field.controlType()) ? normalizeRichTableTemplate(field.templateConfig()) : Map.of()
        );
    }

    private Map<String, Object> toTableLayoutMap(TableLayoutCfg item) {
        return linkedMap(
                "fieldKey", item.fieldKey(),
                "title", safe(item.title()),
                "width", number(item.width(), 180),
                "visible", bool(item.visible(), true),
                "sort", number(item.sort(), 0),
                "align", safe(item.align()),
                "fixed", safe(item.fixed()),
                "wrapAfter", bool(item.wrapAfter(), false)
        );
    }

    private Map<String, Object> toNodeMap(ProcessNodeCfg node) {
        return linkedMap(
                "nodeKey", node.nodeKey(),
                "nodeName", node.nodeName(),
                "nodeType", node.nodeType(),
                "approverType", safe(node.approverType()),
                "approverUserId", node.approverUserId() == null ? 0L : node.approverUserId(),
                "approverRoleId", node.approverRoleId() == null ? 0L : node.approverRoleId(),
                "approverDeptId", node.approverDeptId() == null ? 0L : node.approverDeptId(),
                "approverLevel", node.approverLevel() == null ? 0 : node.approverLevel(),
                "sort", number(node.sort(), 0),
                "remark", safe(node.remark()),
                "nextNodeKey", safe(node.nextNodeKey()),
                "approvalMode", normalizedApprovalMode(node),
                "ccUserIds", distinctLongs(node.ccUserIds()),
                "ccRoleIds", distinctLongs(node.ccRoleIds()),
                "ccDeptIds", distinctLongs(node.ccDeptIds()),
                "branches", node.branches().stream().map(branch -> linkedMap(
                        "branchKey", safe(branch.branchKey()),
                        "branchName", safe(branch.branchName()),
                        "fieldKey", safe(branch.fieldKey()),
                        "operator", safe(branch.operator()),
                        "compareValue", safe(branch.compareValue()),
                        "nextNodeKey", safe(branch.nextNodeKey()),
                        "sort", number(branch.sort(), 0)
                )).toList(),
                "defaultNextNodeKey", safe(node.defaultNextNodeKey())
        );
    }

    private Map<String, Object> toRecordRow(WfFormRecord record, List<FormFieldCfg> fields) {
        Map<String, Object> data = parseJsonMap(record.getDataJson());
        LinkedHashMap<String, Object> row = new LinkedHashMap<>();
        row.put("id", record.getId());
        row.put("title", safe(record.getTitle()));
        row.put("bizType", safe(record.getBizType()));
        row.put("status", safe(record.getStatus()));
        row.put("processInstanceId", record.getProcessInstanceId() == null ? 0L : record.getProcessInstanceId());
        row.put("createdByName", safe(record.getCreatedByName()));
        row.put("createTime", record.getCreateTime());
        row.put("data", data);
        for (FormFieldCfg field : fields.stream().filter(item -> bool(item.tableVisible(), true)).toList()) {
            row.put(field.fieldKey(), formatRecordValue(field, data.get(field.fieldKey())));
        }
        return row;
    }

    private Map<String, Object> toTaskRow(WfProcessTask task, WfProcessInstance instance) {
        return linkedMap(
                "id", task.getId(),
                "instanceId", task.getInstanceId(),
                "processId", task.getProcessId(),
                "title", instance == null ? "-" : safe(instance.getTitle()),
                "serialNo", instance == null ? "-" : safe(instance.getSerialNo()),
                "bizType", instance == null ? "" : safe(instance.getBizType()),
                "nodeName", safe(task.getNodeName()),
                "status", safe(task.getStatus()),
                "assigneeUserName", safe(task.getAssigneeUserName()),
                "createTime", task.getCreateTime(),
                "handledTime", task.getHandledTime(),
                "handledByName", safe(task.getHandledByName()),
                "comment", safe(task.getComment())
        );
    }

    private List<Map<String, Object>> previewRoute(Long tenantId, List<ProcessNodeCfg> nodes, Map<String, Object> data, Long starterId) {
        List<ProcessNodeCfg> normalizedNodes = normalizeProcessNodes(nodes);
        LinkedHashSet<String> visited = new LinkedHashSet<>();
        List<Map<String, Object>> preview = new ArrayList<>();
        preview.add(linkedMap(
                "nodeKey", "START",
                "nodeName", "发起人",
                "nodeType", "START",
                "summary", "提交审批",
                "approvalMode", ""
        ));
        String currentKey = "START";
        while (preview.size() < 50) {
            String nextNodeKey = resolveNextNodeKey(normalizedNodes, currentKey, data);
            if (nextNodeKey == null || nextNodeKey.isBlank()) {
                break;
            }
            if (!visited.add(nextNodeKey)) {
                preview.add(linkedMap(
                        "nodeKey", nextNodeKey,
                        "nodeName", "流程配置异常",
                        "nodeType", "ERROR",
                        "summary", "检测到循环流转"
                ));
                break;
            }
            ProcessNodeCfg node = nodeByKey(normalizedNodes, nextNodeKey);
            if (node == null) {
                break;
            }
            if ("END".equals(node.nodeType())) {
                preview.add(linkedMap(
                        "nodeKey", node.nodeKey(),
                        "nodeName", node.nodeName(),
                        "nodeType", "END",
                        "summary", "流程结束",
                        "approvalMode", ""
                ));
                break;
            }
            if ("CONDITION".equals(node.nodeType())) {
                ConditionDecision decision = resolveConditionDecision(node, data, normalizedNodes);
                preview.add(linkedMap(
                        "nodeKey", node.nodeKey(),
                        "nodeName", node.nodeName(),
                        "nodeType", "CONDITION",
                        "summary", decision.summary(),
                        "branchName", decision.branchName(),
                        "nextNodeKey", safe(decision.nextNodeKey()),
                        "approvalMode", ""
                ));
                currentKey = node.nodeKey();
                continue;
            }
            List<SysUser> approvers = resolveApprovers(tenantId, node, starterId, data);
            preview.add(linkedMap(
                    "nodeKey", node.nodeKey(),
                    "nodeName", node.nodeName(),
                    "nodeType", "APPROVAL",
                    "summary", approverPreviewText(tenantId, node, approvers, data, starterId),
                    "approverType", safe(node.approverType()),
                    "approvalMode", normalizedApprovalMode(node),
                    "approvalModeLabel", approvalModeLabel(normalizedApprovalMode(node)),
                    "ccTargets", ccPreviewTargets(tenantId, node)
            ));
            currentKey = node.nodeKey();
        }
        return preview;
    }

    private String approverPreviewText(Long tenantId, ProcessNodeCfg node, List<SysUser> approvers, Map<String, Object> data, Long starterId) {
        if ("ROLE".equals(node.approverType())) {
            return "角色：" + roleName(node.approverRoleId()) + " · " + approvalModeLabel(normalizedApprovalMode(node));
        }
        if ("DEPT".equals(node.approverType())) {
            Long deptId = resolveApproverDeptId(tenantId, node, starterId, data);
            SysDept dept = deptId == null || deptId <= 0 ? null : deptService.getById(deptId);
            String deptName = deptId != null && deptId <= 0
                    ? tenantDirectLabel(tenantId)
                    : (dept == null ? "动态部门" : safe(dept.getName()));
            return "部门：" + deptName + " · " + approvalModeLabel(normalizedApprovalMode(node));
        }
        if ("DEPT_MANAGER".equals(node.approverType())) {
            return approvers.isEmpty()
                    ? "部门主管未配置"
                    : approvers.stream().map(this::displayName).collect(Collectors.joining("、")) + " · " + approvalModeLabel(normalizedApprovalMode(node));
        }
        if ("MULTI_LEVEL_DEPT_MANAGER".equals(node.approverType())) {
            return approvers.isEmpty()
                    ? "未匹配到连续多级主管"
                    : approvers.stream().map(this::displayName).collect(Collectors.joining("、"))
                    + " · 向上" + number(node.approverLevel(), 1) + "级 · "
                    + approvalModeLabel(normalizedApprovalMode(node));
        }
        if ("INITIATOR".equals(node.approverType())) {
            return "发起人本人 · " + approvalModeLabel(normalizedApprovalMode(node));
        }
        if (!approvers.isEmpty()) {
            return approvers.stream().map(this::displayName).collect(Collectors.joining("、")) + " · " + approvalModeLabel(normalizedApprovalMode(node));
        }
        return "未匹配审批人";
    }

    private List<String> ccPreviewTargets(Long tenantId, ProcessNodeCfg node) {
        List<String> labels = new ArrayList<>();
        distinctLongs(node.ccUserIds()).forEach(userId -> {
            SysUser user = userService.getById(userId);
            if (user != null && Objects.equals(user.getTenantId(), tenantId)) {
                labels.add("人员：" + displayName(user));
            }
        });
        distinctLongs(node.ccRoleIds()).forEach(roleId -> {
            SysRole role = roleService.getById(roleId);
            if (role != null && Objects.equals(role.getTenantId(), tenantId)) {
                labels.add("角色：" + safe(role.getName()));
            }
        });
        distinctLongs(node.ccDeptIds()).forEach(deptId -> {
            SysDept dept = deptService.getById(deptId);
            if (dept != null && Objects.equals(dept.getTenantId(), tenantId)) {
                labels.add("部门：" + safe(dept.getName()));
            }
        });
        return labels;
    }

    private List<Map<String, Object>> workflowUsers(Long tenantId) {
        Map<Long, String> deptMap = deptService.list(new LambdaQueryWrapper<SysDept>()
                        .eq(SysDept::getTenantId, tenantId))
                .stream()
                .collect(Collectors.toMap(SysDept::getId, SysDept::getName));
        return userService.list(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getTenantId, tenantId)
                        .orderByAsc(SysUser::getId))
                .stream()
                .filter(user -> Boolean.TRUE.equals(user.getEnabled()))
                .map(user -> linkedMap(
                        "id", user.getId(),
                        "name", displayName(user),
                        "displayName", displayName(user),
                        "username", user.getUsername(),
                        "deptId", user.getDeptId() == null || user.getDeptId() <= 0 ? 0L : user.getDeptId(),
                        "deptName", user.getDeptId() == null || user.getDeptId() <= 0
                                ? tenantDirectLabel(tenantId)
                                : deptMap.getOrDefault(user.getDeptId(), "-")
                ))
                .toList();
    }

    private List<Map<String, Object>> workflowRoles(Long tenantId) {
        return roleService.list(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getTenantId, tenantId)
                        .eq(SysRole::getEnabled, true)
                        .orderByAsc(SysRole::getId))
                .stream()
                .map(role -> linkedMap(
                        "id", role.getId(),
                        "name", role.getName(),
                        "code", role.getCode(),
                        "dataScope", role.getDataScope()
                ))
                .toList();
    }

    private List<Map<String, Object>> workflowDeptTree(Long tenantId) {
        List<SysDept> depts = deptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getTenantId, tenantId)
                .orderByAsc(SysDept::getSort)
                .orderByAsc(SysDept::getId));
        Map<Long, List<SysDept>> grouped = depts.stream()
                .collect(Collectors.groupingBy(dept -> Optional.ofNullable(dept.getParentId()).orElse(0L)));
        return buildDeptNodes(grouped, 0L);
    }

    private List<Map<String, Object>> buildDeptNodes(Map<Long, List<SysDept>> grouped, Long parentId) {
        return grouped.getOrDefault(parentId, List.of()).stream()
                .map(dept -> linkedMap(
                        "id", dept.getId(),
                        "name", dept.getName(),
                        "children", buildDeptNodes(grouped, dept.getId())
                ))
                .toList();
    }

    private String validateRichTableTemplate(Map<String, Object> templateConfig) {
        Map<String, Object> normalized = normalizeRichTableTemplate(templateConfig);
        if (normalized.isEmpty()) {
            return "未配置表格模板";
        }
        List<Map<String, Object>> cells = richTableCells(normalized);
        if (cells.isEmpty()) {
            return "表格模板不能为空";
        }
        return null;
    }

    private Map<String, Object> normalizeRichTableTemplate(Map<String, Object> templateConfig) {
        int rowCount = clamp(numberValue(templateConfig == null ? null : templateConfig.get("rowCount"), 4), 1, 24);
        int colCount = clamp(numberValue(templateConfig == null ? null : templateConfig.get("colCount"), 4), 1, 24);
        List<Map<String, Object>> sourceCells = listOfMaps(templateConfig == null ? null : templateConfig.get("cells"));
        boolean[][] occupied = new boolean[rowCount + 1][colCount + 1];
        List<Map<String, Object>> cells = new ArrayList<>();

        sourceCells.stream()
                .sorted(Comparator.comparing(item -> numberValue(item.get("row"), 1) * 100 + numberValue(item.get("col"), 1)))
                .forEach(cell -> {
                    int row = clamp(numberValue(cell.get("row"), 1), 1, rowCount);
                    int col = clamp(numberValue(cell.get("col"), 1), 1, colCount);
                    int rowspan = clamp(numberValue(cell.get("rowspan"), 1), 1, rowCount - row + 1);
                    int colspan = clamp(numberValue(cell.get("colspan"), 1), 1, colCount - col + 1);
                    boolean overlapping = false;
                    for (int currentRow = row; currentRow < row + rowspan; currentRow++) {
                        for (int currentCol = col; currentCol < col + colspan; currentCol++) {
                            if (occupied[currentRow][currentCol]) {
                                overlapping = true;
                                break;
                            }
                        }
                        if (overlapping) {
                            break;
                        }
                    }
                    if (overlapping) {
                        return;
                    }
                    for (int currentRow = row; currentRow < row + rowspan; currentRow++) {
                        for (int currentCol = col; currentCol < col + colspan; currentCol++) {
                            occupied[currentRow][currentCol] = true;
                        }
                    }
                    cells.add(richTableCellMap(cell, row, col, rowspan, colspan));
                });

        for (int row = 1; row <= rowCount; row++) {
            for (int col = 1; col <= colCount; col++) {
                if (!occupied[row][col]) {
                    cells.add(defaultRichTableCell(row, col));
                }
            }
        }

        cells.sort(Comparator.comparing(item -> numberValue(item.get("row"), 1) * 100 + numberValue(item.get("col"), 1)));
        return linkedMap(
                "version", 1,
                "rowCount", rowCount,
                "colCount", colCount,
                "cells", cells
        );
    }

    private Map<String, Object> normalizeRichTableValue(Map<String, Object> templateConfig, Object value) {
        Map<String, Object> template = normalizeRichTableTemplate(templateConfig);
        Map<String, Object> source = value instanceof Map<?, ?> sourceMap
                ? objectMapper.convertValue(sourceMap, new TypeReference<Map<String, Object>>() {
        })
                : Map.of();
        Map<String, Object> normalizedSource = normalizeRichTableTemplate(source);
        List<Map<String, Object>> templateCells = richTableCells(template);
        List<Map<String, Object>> sourceCells = richTableCells(normalizedSource);
        Map<String, Map<String, Object>> sourceCellMap = sourceCells.stream()
                .collect(Collectors.toMap(
                        cell -> numberValue(cell.get("row"), 1) + ":" + numberValue(cell.get("col"), 1),
                        item -> item,
                        (left, right) -> right,
                        LinkedHashMap::new
                ));
        List<Map<String, Object>> cells = templateCells.stream()
                .<Map<String, Object>>map(cell -> {
                    String key = numberValue(cell.get("row"), 1) + ":" + numberValue(cell.get("col"), 1);
                    Map<String, Object> sourceCell = sourceCellMap.get(key);
                    LinkedHashMap<String, Object> merged = new LinkedHashMap<>(cell);
                    if (sourceCell != null) {
                        merged.put("text", safe(sourceCell.get("text")));
                        merged.put("placeholder", trimToNull(safe(sourceCell.get("placeholder"))) == null ? safe(cell.get("placeholder")) : safe(sourceCell.get("placeholder")));
                        merged.put("readOnly", boolValue(sourceCell.get("readOnly"), boolValue(cell.get("readOnly"), false)));
                    }
                    return merged;
                })
                .toList();
        return linkedMap(
                "version", 1,
                "rowCount", numberValue(template.get("rowCount"), 4),
                "colCount", numberValue(template.get("colCount"), 4),
                "cells", cells
        );
    }

    private boolean isRichTableValue(Object value) {
        if (value == null) {
            return true;
        }
        if (!(value instanceof Map<?, ?> mapValue)) {
            return false;
        }
        Map<String, Object> normalized = normalizeRichTableTemplate(objectMapper.convertValue(mapValue, new TypeReference<Map<String, Object>>() {
        }));
        return !richTableCells(normalized).isEmpty();
    }

    private boolean hasRichTableContent(Object value) {
        if (!(value instanceof Map<?, ?> mapValue)) {
            return false;
        }
        Map<String, Object> normalized = normalizeRichTableTemplate(objectMapper.convertValue(mapValue, new TypeReference<Map<String, Object>>() {
        }));
        return richTableCells(normalized).stream()
                .filter(cell -> !boolValue(cell.get("readOnly"), false))
                .map(cell -> safe(cell.get("text")))
                .anyMatch(text -> !text.isBlank());
    }

    private String richTableSummary(Object value) {
        if (!(value instanceof Map<?, ?> mapValue)) {
            return "表格未填写";
        }
        Map<String, Object> normalized = normalizeRichTableTemplate(objectMapper.convertValue(mapValue, new TypeReference<Map<String, Object>>() {
        }));
        long editable = richTableCells(normalized).stream().filter(cell -> !boolValue(cell.get("readOnly"), false)).count();
        long filled = richTableCells(normalized).stream()
                .filter(cell -> !boolValue(cell.get("readOnly"), false))
                .map(cell -> safe(cell.get("text")))
                .filter(text -> !text.isBlank())
                .count();
        if (editable == 0) {
            return "表格已配置";
        }
        return filled == 0 ? "待填写 " + editable + " 格" : "已填写 " + filled + "/" + editable + " 格";
    }

    private List<Map<String, Object>> richTableCells(Map<String, Object> table) {
        return listOfMaps(table == null ? null : table.get("cells"));
    }

    private List<Map<String, Object>> listOfMaps(Object value) {
        if (!(value instanceof Collection<?> collection)) {
            return List.of();
        }
        return collection.stream()
                .filter(Objects::nonNull)
                .map(item -> objectMapper.convertValue(item, new TypeReference<Map<String, Object>>() {
                }))
                .toList();
    }

    private Map<String, Object> richTableCellMap(Map<String, Object> source, int row, int col, int rowspan, int colspan) {
        return linkedMap(
                "id", trimToNull(source.get("id") == null ? null : String.valueOf(source.get("id"))) == null ? "cell_" + row + "_" + col : String.valueOf(source.get("id")),
                "row", row,
                "col", col,
                "rowspan", rowspan,
                "colspan", colspan,
                "text", safe(source.get("text")),
                "placeholder", safe(source.get("placeholder")),
                "header", boolValue(source.get("header"), row == 1),
                "readOnly", boolValue(source.get("readOnly"), false),
                "align", normalizeRichTableAlign(source.get("align")),
                "verticalAlign", normalizeRichTableVerticalAlign(source.get("verticalAlign")),
                "borderStyle", normalizeRichTableBorderStyle(source.get("borderStyle")),
                "borderColor", trimToNull(source.get("borderColor") == null ? null : String.valueOf(source.get("borderColor"))) == null ? "#d6dde8" : String.valueOf(source.get("borderColor")),
                "backgroundColor", trimToNull(source.get("backgroundColor") == null ? null : String.valueOf(source.get("backgroundColor"))) == null ? (row == 1 ? "#f5f8fc" : "#ffffff") : String.valueOf(source.get("backgroundColor")),
                "color", trimToNull(source.get("color") == null ? null : String.valueOf(source.get("color"))) == null ? "#1f2937" : String.valueOf(source.get("color")),
                "fontSize", clamp(numberValue(source.get("fontSize"), 14), 12, 28),
                "bold", boolValue(source.get("bold"), row == 1),
                "minHeight", clamp(numberValue(source.get("minHeight"), row == 1 ? 44 : 68), 32, 220)
        );
    }

    private Map<String, Object> defaultRichTableCell(int row, int col) {
        return richTableCellMap(Map.of(), row, col, 1, 1);
    }

    private String normalizeRichTableAlign(Object value) {
        String align = safe(value).trim().toLowerCase();
        if ("center".equals(align) || "right".equals(align)) {
            return align;
        }
        return "left";
    }

    private String normalizeRichTableVerticalAlign(Object value) {
        String align = safe(value).trim().toLowerCase();
        if ("middle".equals(align) || "bottom".equals(align)) {
            return align;
        }
        return "top";
    }

    private String normalizeRichTableBorderStyle(Object value) {
        String style = safe(value).trim().toLowerCase();
        if ("dashed".equals(style) || "dotted".equals(style) || "none".equals(style)) {
            return style;
        }
        return "solid";
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private int numberValue(Object value, int defaultValue) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? defaultValue : Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private Object formatRecordValue(FormFieldCfg field, Object value) {
        if (value == null) {
            return "";
        }
        if ("RICH_TABLE".equals(field.controlType())) {
            return richTableSummary(value);
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(String::valueOf).collect(Collectors.joining("、"));
        }
        return value;
    }

    private Map<String, Object> normalizeFormData(List<FormFieldCfg> fields, Map<String, Object> input) {
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> source = input == null ? Map.of() : input;
        for (FormFieldCfg field : fields) {
            Object value = source.get(field.fieldKey());
            if ("RICH_TABLE".equals(field.controlType())) {
                result.put(field.fieldKey(), normalizeRichTableValue(field.templateConfig(), value));
            } else {
                result.put(field.fieldKey(), value == null ? field.defaultValue() : value);
            }
        }
        return result;
    }

    private List<FormFieldCfg> parseFields(String schemaJson) {
        if (schemaJson == null || schemaJson.isBlank()) {
            return List.of();
        }
        try {
            JsonNode root = objectMapper.readTree(schemaJson);
            JsonNode fieldsNode = root;
            if (root != null && root.isObject() && root.has("fields")) {
                fieldsNode = root.get("fields");
            }
            if (fieldsNode == null || !fieldsNode.isArray()) {
                return List.of();
            }
            List<FormFieldCfg> raw = objectMapper.convertValue(fieldsNode, new TypeReference<>() {
            });
            List<FormFieldCfg> normalized = new ArrayList<>();
            for (int index = 0; index < raw.size(); index++) {
                FormFieldCfg field = raw.get(index);
                if (field == null || trimToNull(field.fieldKey()) == null) {
                    continue;
                }
                normalized.add(new FormFieldCfg(
                        field.fieldKey().trim(),
                        trimToNull(field.label()) == null ? field.fieldKey().trim() : field.label().trim(),
                        trimToNull(field.controlType()) == null ? "INPUT" : field.controlType().trim(),
                        bool(field.required(), false),
                        bool(field.formVisible(), true),
                        bool(field.tableVisible(), true),
                        trimToNull(field.placeholder()),
                        trimToNull(field.defaultValue()),
                        field.options() == null ? List.of() : field.options().stream()
                                .filter(Objects::nonNull)
                                .map(option -> new OptionCfg(
                                        trimToNull(option.itemValue()) == null ? "" : option.itemValue().trim(),
                                        trimToNull(option.itemLabel()) == null ? "" : option.itemLabel().trim()
                                ))
                                .toList(),
                        number(field.sort(), index + 1),
                        number(field.span(), 12),
                        normalizeDataSourceType(field.controlType(), field.dataSourceType()),
                        normalizeDataSourceCode(field.dataSourceCode()),
                        "RICH_TABLE".equals(field.controlType()) ? normalizeRichTableTemplate(field.templateConfig()) : null
                ));
            }
            return normalized;
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private List<TableLayoutCfg> parseTableLayout(String schemaJson, List<FormFieldCfg> fields) {
        if (schemaJson == null || schemaJson.isBlank()) {
            return defaultTableLayout(fields);
        }
        try {
            JsonNode root = objectMapper.readTree(schemaJson);
            if (root == null || !root.isObject() || !root.has("tableLayout")) {
                return defaultTableLayout(fields);
            }
            JsonNode layoutNode = root.get("tableLayout");
            if (layoutNode == null || !layoutNode.isArray()) {
                return defaultTableLayout(fields);
            }
            List<TableLayoutCfg> raw = objectMapper.convertValue(layoutNode, new TypeReference<>() {
            });
            return normalizeTableLayout(raw, fields);
        } catch (JsonProcessingException e) {
            return defaultTableLayout(fields);
        }
    }

    private List<TableLayoutCfg> normalizeTableLayout(List<TableLayoutCfg> input, List<FormFieldCfg> fields) {
        Map<String, FormFieldCfg> fieldMap = fields.stream()
                .collect(Collectors.toMap(FormFieldCfg::fieldKey, item -> item, (left, right) -> left, LinkedHashMap::new));
        if (fieldMap.isEmpty()) {
            return List.of();
        }
        List<TableLayoutCfg> source = input == null ? List.of() : input.stream().filter(Objects::nonNull).toList();
        LinkedHashMap<String, TableLayoutCfg> merged = new LinkedHashMap<>();
        for (int index = 0; index < source.size(); index++) {
            TableLayoutCfg item = source.get(index);
            FormFieldCfg field = fieldMap.get(item.fieldKey());
            if (field == null || merged.containsKey(item.fieldKey())) {
                continue;
            }
            merged.put(item.fieldKey(), new TableLayoutCfg(
                    item.fieldKey(),
                    trimToNull(item.title()),
                    number(item.width(), 180),
                    bool(item.visible(), bool(field.tableVisible(), true)),
                    number(item.sort(), index + 1),
                    normalizeAlign(item.align()),
                    normalizeFixed(item.fixed()),
                    bool(item.wrapAfter(), false)
            ));
        }
        int nextSort = merged.size() + 1;
        for (FormFieldCfg field : fields) {
            if (!merged.containsKey(field.fieldKey()) && bool(field.tableVisible(), true)) {
                merged.put(field.fieldKey(), new TableLayoutCfg(
                        field.fieldKey(),
                        null,
                        180,
                        true,
                        nextSort++,
                        "LEFT",
                        "NONE",
                        false
                ));
            }
        }
        return merged.values().stream()
                .sorted(Comparator.comparing(item -> number(item.sort(), 0)))
                .toList();
    }

    private List<TableLayoutCfg> normalizeTableLayoutReq(List<TableLayoutReq> input, List<FormFieldCfg> fields) {
        if (input == null || input.isEmpty()) {
            return defaultTableLayout(fields);
        }
        return normalizeTableLayout(input.stream()
                .filter(Objects::nonNull)
                .map(item -> new TableLayoutCfg(
                        item.fieldKey(),
                        trimToNull(item.title()),
                        item.width(),
                        item.visible(),
                        item.sort(),
                        item.align(),
                        item.fixed(),
                        item.wrapAfter()
                ))
                .toList(), fields);
    }

    private List<TableLayoutCfg> defaultTableLayout(List<FormFieldCfg> fields) {
        return normalizeTableLayout(List.<TableLayoutCfg>of(), fields);
    }

    private String writeFormSchema(List<FormFieldCfg> fields, List<TableLayoutCfg> tableLayout) {
        return writeJson(linkedMap(
                "fields", fields,
                "tableLayout", tableLayout
        ));
    }

    private List<ProcessNodeCfg> parseNodes(String designJson) {
        if (designJson == null || designJson.isBlank()) {
            return normalizeProcessNodes(List.of());
        }
        try {
            List<ProcessNodeCfg> raw = objectMapper.readValue(designJson, new TypeReference<>() {
            });
            return normalizeProcessNodes(raw);
        } catch (JsonProcessingException e) {
            return normalizeProcessNodes(List.of());
        }
    }

    private List<ProcessNodeCfg> normalizeProcessNodes(List<ProcessNodeCfg> rawNodes) {
        List<ProcessNodeCfg> nodes = new ArrayList<>();
        List<ProcessNodeCfg> source = rawNodes == null ? List.of() : rawNodes.stream().filter(Objects::nonNull).toList();
        for (int index = 0; index < source.size(); index++) {
            ProcessNodeCfg node = source.get(index);
            String nodeType = trimToNull(node.nodeType()) == null ? "APPROVAL" : node.nodeType().trim().toUpperCase();
            String nodeKey = trimToNull(node.nodeKey());
            if (nodeKey == null) {
                nodeKey = switch (nodeType) {
                    case "START" -> "START";
                    case "END" -> "END";
                    default -> "node_" + (index + 1);
                };
            }
            final String normalizedNodeKey = nodeKey;
            List<ConditionBranchCfg> branches = node.branches() == null ? List.of() : node.branches().stream()
                    .filter(Objects::nonNull)
                    .map(branch -> new ConditionBranchCfg(
                            trimToNull(branch.branchKey()) == null ? normalizedNodeKey + "_branch" : branch.branchKey().trim(),
                            trimToNull(branch.branchName()) == null ? "条件分支" : branch.branchName().trim(),
                            safe(branch.fieldKey()).trim(),
                            trimToNull(branch.operator()) == null ? "=" : branch.operator().trim().toUpperCase(),
                            safe(branch.compareValue()).trim(),
                            safe(branch.nextNodeKey()).trim(),
                            number(branch.sort(), 0)
                    ))
                    .sorted(Comparator.comparing(branch -> number(branch.sort(), 0)))
                    .toList();
            nodes.add(new ProcessNodeCfg(
                    normalizedNodeKey,
                    trimToNull(node.nodeName()) == null ? nodeKey : node.nodeName().trim(),
                    nodeType,
                    trimToNull(node.approverType()) == null ? "INITIATOR" : node.approverType().trim().toUpperCase(),
                    node.approverUserId(),
                    node.approverRoleId(),
                    node.approverDeptId(),
                    node.approverLevel(),
                    number(node.sort(), index),
                    safe(node.remark()).trim(),
                    trimToNull(node.nextNodeKey()),
                    normalizeApprovalMode(node.approvalMode()),
                    distinctLongs(node.ccUserIds()),
                    distinctLongs(node.ccRoleIds()),
                    distinctLongs(node.ccDeptIds()),
                    branches,
                    trimToNull(node.defaultNextNodeKey())
            ));
        }
        nodes.sort(Comparator.comparing(node -> number(node.sort(), 0)));
        if (nodes.stream().noneMatch(node -> "START".equals(node.nodeType()))) {
            String nextKey = nodes.stream()
                    .filter(node -> !"END".equals(node.nodeType()))
                    .findFirst()
                    .map(ProcessNodeCfg::nodeKey)
                    .orElse("END");
            nodes.add(0, new ProcessNodeCfg("START", "开始", "START", "INITIATOR", null, null, null, null, -1, "", nextKey, "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null));
        }
        if (nodes.stream().noneMatch(node -> "END".equals(node.nodeType()))) {
            nodes.add(new ProcessNodeCfg("END", "结束", "END", "INITIATOR", null, null, null, null, nodes.size() + 1, "", null, "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null));
        }
        nodes.sort(Comparator.comparing(node -> number(node.sort(), 0)));

        List<ProcessNodeCfg> normalized = new ArrayList<>();
        for (int index = 0; index < nodes.size(); index++) {
            ProcessNodeCfg node = nodes.get(index);
            String nextKey = trimToNull(node.nextNodeKey());
            if (nextKey == null && Set.of("START", "APPROVAL").contains(node.nodeType())) {
                nextKey = nextKeyByOrder(nodes, index);
            }
            String defaultNext = trimToNull(node.defaultNextNodeKey());
            if ("CONDITION".equals(node.nodeType()) && defaultNext == null) {
                defaultNext = nextKeyByOrder(nodes, index);
            }
            normalized.add(new ProcessNodeCfg(
                    node.nodeKey(),
                    node.nodeName(),
                    node.nodeType(),
                    node.approverType(),
                    node.approverUserId(),
                    node.approverRoleId(),
                    node.approverDeptId(),
                    node.approverLevel(),
                    number(node.sort(), index),
                    safe(node.remark()),
                    nextKey,
                    normalizeApprovalMode(node.approvalMode()),
                    distinctLongs(node.ccUserIds()),
                    distinctLongs(node.ccRoleIds()),
                    distinctLongs(node.ccDeptIds()),
                    node.branches(),
                    defaultNext
            ));
        }
        return normalized.stream()
                .sorted(Comparator.comparing(node -> number(node.sort(), 0)))
                .toList();
    }

    private String nextKeyByOrder(List<ProcessNodeCfg> nodes, int index) {
        return index + 1 < nodes.size() ? nodes.get(index + 1).nodeKey() : "END";
    }

    private Map<String, Object> parseJsonMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("json serialize failed", e);
        }
    }

    private void ensureApprovalTemplates(Long tenantId) {
        if (tenantId == null) {
            return;
        }
        createApprovalTemplateIfAbsent(
                tenantId,
                "leave_form",
                "请假单",
                "LEAVE",
                "通用审批",
                List.of(
                        new FormFieldCfg("leaveType", "请假类型", "SELECT", true, true, true, "请选择请假类型", "", List.of(), 1, 12, "BIZ", "LEAVE_TYPE"),
                        new FormFieldCfg("startDate", "开始日期", "DATE", true, true, true, "", "", List.of(), 2, 12, "STATIC", null),
                        new FormFieldCfg("endDate", "结束日期", "DATE", true, true, true, "", "", List.of(), 3, 12, "STATIC", null),
                        new FormFieldCfg("days", "请假天数", "NUMBER", true, true, true, "请输入天数", "1", List.of(), 4, 12, "STATIC", null),
                        new FormFieldCfg("reason", "请假事由", "TEXTAREA", true, true, true, "请输入请假原因", "", List.of(), 5, 24, "STATIC", null)
                ),
                "leave_flow",
                "请假审批流程",
                true,
                List.of(
                        new ProcessNodeCfg("node_1", "部门负责人审批", "APPROVAL", defaultRoleApprovalType(tenantId), null, defaultRoleApprovalRoleId(tenantId), null, 1, "", "node_2", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null),
                        new ProcessNodeCfg("node_2", "天数判断", "CONDITION", "INITIATOR", null, null, null, 2, "", null, "ANY_ONE", List.of(), List.of(), List.of(), List.of(
                                new ConditionBranchCfg("leave_branch_1", "大于3天", "days", ">", "3", "node_3", 1),
                                new ConditionBranchCfg("leave_branch_2", "小于等于3天", "days", "<=", "3", "node_4", 2)
                        ), "node_4"),
                        new ProcessNodeCfg("node_3", "集团领导审批", "APPROVAL", defaultRoleApprovalType(tenantId), null, defaultRoleApprovalRoleId(tenantId), null, 3, "", "node_4", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null),
                        new ProcessNodeCfg("node_4", "人事确认", "APPROVAL", defaultRoleApprovalType(tenantId), null, defaultRoleApprovalRoleId(tenantId), null, 4, "", "END", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null)
                )
        );
        createApprovalTemplateIfAbsent(
                tenantId,
                "overtime_form",
                "加班申请单",
                "OVERTIME",
                "通用审批",
                List.of(
                        new FormFieldCfg("overtimeDate", "加班日期", "DATE", true, true, true, "", "", List.of(), 1, 12, "STATIC", null),
                        new FormFieldCfg("hours", "加班时长", "NUMBER", true, true, true, "请输入小时数", "", List.of(), 2, 12, "STATIC", null),
                        new FormFieldCfg("projectId", "关联项目", "SELECT", false, true, true, "请选择项目", "", List.of(), 3, 12, "BIZ", "PROJECT"),
                        new FormFieldCfg("reason", "加班原因", "TEXTAREA", true, true, true, "请输入加班原因", "", List.of(), 4, 24, "STATIC", null)
                ),
                "overtime_flow",
                "加班审批流程",
                true,
                List.of(
                        new ProcessNodeCfg("node_1", "直属负责人审批", "APPROVAL", defaultRoleApprovalType(tenantId), null, defaultRoleApprovalRoleId(tenantId), null, 1, "", "END", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null)
                )
        );
        createApprovalTemplateIfAbsent(
                tenantId,
                "expense_form",
                "报销单",
                "EXPENSE",
                "通用审批",
                List.of(
                        new FormFieldCfg("expenseType", "报销类型", "SELECT", true, true, true, "请选择报销类型", "", List.of(), 1, 12, "BIZ", "EXPENSE_TYPE"),
                        new FormFieldCfg("expenseDate", "发生日期", "DATE", true, true, true, "", "", List.of(), 2, 12, "STATIC", null),
                        new FormFieldCfg("amount", "报销金额", "AMOUNT", true, true, true, "请输入金额", "", List.of(), 3, 12, "STATIC", null),
                        new FormFieldCfg("reason", "报销说明", "TEXTAREA", true, true, true, "请输入说明", "", List.of(), 4, 24, "STATIC", null)
                ),
                "expense_flow",
                "报销审批流程",
                true,
                List.of(
                        new ProcessNodeCfg("node_1", "财务审批", "APPROVAL", defaultRoleApprovalType(tenantId), null, defaultRoleApprovalRoleId(tenantId), null, 1, "", "node_2", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null),
                        new ProcessNodeCfg("node_2", "负责人确认", "APPROVAL", defaultRoleApprovalType(tenantId), null, defaultRoleApprovalRoleId(tenantId), null, 2, "", "END", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null)
                )
        );
        createApprovalTemplateIfAbsent(
                tenantId,
                "safety_check_form",
                "安全检查单",
                "SAFETY_CHECK",
                "工地安全",
                List.of(
                        new FormFieldCfg("projectId", "关联项目", "SELECT", true, true, true, "请选择项目", "", List.of(), 1, 12, "BIZ", "PROJECT"),
                        new FormFieldCfg("inspectionDate", "检查日期", "DATE", true, true, true, "", "", List.of(), 2, 12, "STATIC", null),
                        new FormFieldCfg("checkScope", "检查范围", "SELECT", true, true, true, "请选择检查范围", "", List.of(
                                new OptionCfg("SCAFFOLD", "脚手架"),
                                new OptionCfg("ELECTRIC", "临电设施"),
                                new OptionCfg("FIRE", "消防安全"),
                                new OptionCfg("MACHINERY", "机械设备")
                        ), 3, 12, "STATIC", null),
                        new FormFieldCfg("hazardLevel", "风险等级", "RADIO", true, true, true, "", "MEDIUM", List.of(
                                new OptionCfg("LOW", "低"),
                                new OptionCfg("MEDIUM", "中"),
                                new OptionCfg("HIGH", "高")
                        ), 4, 12, "STATIC", null),
                        new FormFieldCfg("issueDesc", "检查发现", "TEXTAREA", true, true, true, "请输入问题描述", "", List.of(), 5, 24, "STATIC", null),
                        new FormFieldCfg("actionPlan", "整改要求", "TEXTAREA", true, true, true, "请输入整改要求", "", List.of(), 6, 24, "STATIC", null)
                ),
                "safety_check_flow",
                "安全检查审批流程",
                true,
                List.of(
                        new ProcessNodeCfg("node_1", "项目部门审核", "APPROVAL", "DEPT", null, null, null, 1, "", "node_2", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null),
                        new ProcessNodeCfg("node_2", "安全经理复核", "APPROVAL", defaultRoleApprovalType(tenantId), null, defaultRoleApprovalRoleId(tenantId), null, 2, "", "END", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null)
                )
        );
        createApprovalTemplateIfAbsent(
                tenantId,
                "hazard_rectify_form",
                "隐患整改单",
                "HAZARD_RECTIFY",
                "工地安全",
                List.of(
                        new FormFieldCfg("projectId", "关联项目", "SELECT", true, true, true, "请选择项目", "", List.of(), 1, 12, "BIZ", "PROJECT"),
                        new FormFieldCfg("hazardTitle", "隐患标题", "INPUT", true, true, true, "请输入隐患标题", "", List.of(), 2, 12, "STATIC", null),
                        new FormFieldCfg("hazardLevel", "隐患等级", "RADIO", true, true, true, "", "MEDIUM", List.of(
                                new OptionCfg("LOW", "一般"),
                                new OptionCfg("MEDIUM", "较大"),
                                new OptionCfg("HIGH", "重大")
                        ), 3, 12, "STATIC", null),
                        new FormFieldCfg("rectifyDeptId", "整改部门", "DEPT", true, true, true, "请选择整改部门", "", List.of(), 4, 12, "STATIC", null),
                        new FormFieldCfg("deadline", "整改期限", "DATE", true, true, true, "", "", List.of(), 5, 12, "STATIC", null),
                        new FormFieldCfg("rectifyDesc", "整改要求", "TEXTAREA", true, true, true, "请输入整改要求", "", List.of(), 6, 24, "STATIC", null)
                ),
                "hazard_rectify_flow",
                "隐患整改审批流程",
                true,
                List.of(
                        new ProcessNodeCfg("node_1", "整改部门确认", "APPROVAL", "DEPT", null, null, null, 1, "", "node_2", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null),
                        new ProcessNodeCfg("node_2", "安全经理审批", "APPROVAL", defaultRoleApprovalType(tenantId), null, defaultRoleApprovalRoleId(tenantId), null, 2, "", "node_3", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null),
                        new ProcessNodeCfg("node_3", "发起人确认", "APPROVAL", "INITIATOR", null, null, null, 3, "", "END", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null)
                )
        );
        createApprovalTemplateIfAbsent(
                tenantId,
                "material_review_form",
                "材料报审单",
                "MATERIAL_REVIEW",
                "工地安全",
                List.of(
                        new FormFieldCfg("projectId", "关联项目", "SELECT", true, true, true, "请选择项目", "", List.of(), 1, 12, "BIZ", "PROJECT"),
                        new FormFieldCfg("materialName", "材料名称", "INPUT", true, true, true, "请输入材料名称", "", List.of(), 2, 12, "STATIC", null),
                        new FormFieldCfg("materialType", "材料类别", "SELECT", true, true, true, "请选择材料类别", "", List.of(
                                new OptionCfg("STEEL", "钢材"),
                                new OptionCfg("CEMENT", "水泥"),
                                new OptionCfg("ELECTRICAL", "电气设备"),
                                new OptionCfg("FIRE", "消防材料")
                        ), 3, 12, "STATIC", null),
                        new FormFieldCfg("supplier", "供应商", "INPUT", true, true, true, "请输入供应商", "", List.of(), 4, 12, "STATIC", null),
                        new FormFieldCfg("arrivalDate", "到场日期", "DATE", true, true, true, "", "", List.of(), 5, 12, "STATIC", null),
                        new FormFieldCfg("reviewOpinion", "报审说明", "TEXTAREA", true, true, true, "请输入报审说明", "", List.of(), 6, 24, "STATIC", null)
                ),
                "material_review_flow",
                "材料报审流程",
                true,
                List.of(
                        new ProcessNodeCfg("node_1", "项目部门审批", "APPROVAL", "DEPT", null, null, null, 1, "", "node_2", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null),
                        new ProcessNodeCfg("node_2", "材料负责人审批", "APPROVAL", defaultRoleApprovalType(tenantId), null, defaultRoleApprovalRoleId(tenantId), null, 2, "", "END", "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null)
                )
        );
    }

    private void createApprovalTemplateIfAbsent(
            Long tenantId,
            String formCode,
            String formName,
            String bizType,
            String category,
            List<FormFieldCfg> fields,
            String processCode,
            String processName,
            boolean bindToApproval,
            List<ProcessNodeCfg> bodyNodes
    ) {
        WfFormDefinition form = formDefinitionService.getOne(new LambdaQueryWrapper<WfFormDefinition>()
                .eq(WfFormDefinition::getTenantId, tenantId)
                .eq(WfFormDefinition::getCode, formCode)
                .last("limit 1"));
        if (form == null) {
            form = new WfFormDefinition();
            form.setTenantId(tenantId);
            form.setName(formName);
            form.setCode(formCode);
            form.setBizType(bizType);
            form.setCategory(category);
            form.setRenderMode("FORM_TABLE");
            form.setDescription("系统初始化审批模板");
            form.setSchemaJson(writeFormSchema(fields, defaultTableLayout(fields)));
            form.setEnabled(true);
            form.setDeleted(0);
            formDefinitionService.save(form);
        }
        WfProcessDefinition existed = processDefinitionService.getOne(new LambdaQueryWrapper<WfProcessDefinition>()
                .eq(WfProcessDefinition::getTenantId, tenantId)
                .eq(WfProcessDefinition::getCode, processCode)
                .last("limit 1"));
        if (existed != null) {
            if (bindToApproval && (!Boolean.TRUE.equals(form.getApprovalEnabled()) || !Objects.equals(form.getProcessId(), existed.getId()))) {
                form.setApprovalEnabled(true);
                form.setProcessId(existed.getId());
                formDefinitionService.updateById(form);
            }
            return;
        }
        List<ProcessNodeCfg> nodes = new ArrayList<>();
        nodes.add(new ProcessNodeCfg("START", "开始", "START", "INITIATOR", null, null, null, 0, "", bodyNodes.isEmpty() ? "END" : bodyNodes.get(0).nodeKey(), "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null));
        nodes.addAll(bodyNodes);
        nodes.add(new ProcessNodeCfg("END", "结束", "END", "INITIATOR", null, null, null, bodyNodes.size() + 1, "", null, "ANY_ONE", List.of(), List.of(), List.of(), List.of(), null));
        WfProcessDefinition process = new WfProcessDefinition();
        process.setTenantId(tenantId);
        process.setFormId(form.getId());
        process.setName(processName);
        process.setCode(processCode);
        process.setBizType(bizType);
        process.setDescription("系统初始化审批流程");
        process.setDesignJson(writeJson(normalizeProcessNodes(nodes)));
        process.setEnabled(true);
        process.setDeleted(0);
        processDefinitionService.save(process);
        if (bindToApproval) {
            form.setApprovalEnabled(true);
            form.setProcessId(process.getId());
            formDefinitionService.updateById(form);
        }
    }

    private String defaultRoleApprovalType(Long tenantId) {
        return defaultRoleApprovalRoleId(tenantId) == null ? "INITIATOR" : "ROLE";
    }

    private Long defaultRoleApprovalRoleId(Long tenantId) {
        SysRole role = roleService.getOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getTenantId, tenantId)
                .orderByAsc(SysRole::getId)
                .last("limit 1"));
        return role == null ? null : role.getId();
    }

    private boolean formAccessible(WfFormDefinition form) {
        return form != null && Objects.equals(form.getTenantId(), currentTenantId());
    }

    private boolean formVisibleToCurrentUser(WfFormDefinition form) {
        if (form == null || !Objects.equals(form.getTenantId(), currentTenantId())) {
            return false;
        }
        if (hasAnyPermission("form:manage", "workflow:manage")) {
            return true;
        }
        Long userId = currentUserId();
        if (userId == null) {
            return false;
        }
        if (Objects.equals(form.getManagerId(), userId)) {
            return true;
        }
        List<Long> visibleMemberIds = parseLongList(form.getVisibleMemberIdsJson());
        return visibleMemberIds.isEmpty() || visibleMemberIds.contains(userId);
    }

    private boolean processAccessible(WfProcessDefinition process) {
        return process != null && Objects.equals(process.getTenantId(), currentTenantId());
    }

    private boolean hasAnyPermission(String... permissions) {
        Set<String> granted = accessControlService.currentPermissions();
        return Arrays.stream(permissions).anyMatch(granted::contains);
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

    private List<Long> toLongList(Object raw) {
        if (!(raw instanceof Collection<?> collection)) {
            return List.of();
        }
        List<Long> values = new ArrayList<>();
        for (Object item : collection) {
            if (item == null) {
                continue;
            }
            try {
                values.add(Long.parseLong(String.valueOf(item)));
            } catch (NumberFormatException ignore) {
                // ignore malformed values in persisted json
            }
        }
        return values.stream().distinct().toList();
    }

    private Map<String, List<Map<String, Object>>> resolveDynamicOptions(Long tenantId, List<String> sourceCodes) {
        LinkedHashMap<String, List<Map<String, Object>>> sources = new LinkedHashMap<>();
        if (sourceCodes == null || sourceCodes.isEmpty()) {
            return sources;
        }
        Set<String> codes = sourceCodes.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(code -> !code.isBlank())
                .map(String::toUpperCase)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        Map<String, List<SysOption>> optionGroups = optionService.groupedOptions(List.of("leave_type", "expense_type"), false);
        if (codes.contains("LEAVE_TYPE")) {
            List<SysOption> options = optionGroups.getOrDefault("leave_type", List.of());
            if (options.isEmpty()) {
                sources.put("LEAVE_TYPE", List.of(
                        option("ANNUAL", "年假"),
                        option("PERSONAL", "事假"),
                        option("SICK", "病假")
                ));
            } else {
                sources.put("LEAVE_TYPE", options.stream().map(item -> option(item.getItemValue(), item.getItemLabel())).toList());
            }
        }
        if (codes.contains("EXPENSE_TYPE")) {
            List<SysOption> options = optionGroups.getOrDefault("expense_type", List.of());
            if (options.isEmpty()) {
                sources.put("EXPENSE_TYPE", List.of(
                        option("TRAVEL", "差旅费"),
                        option("MEAL", "餐饮费"),
                        option("OFFICE", "办公费")
                ));
            } else {
                sources.put("EXPENSE_TYPE", options.stream().map(item -> option(item.getItemValue(), item.getItemLabel())).toList());
            }
        }
        if (codes.contains("DEPT")) {
            sources.put("DEPT", flattenDeptTree(workflowDeptTree(tenantId)));
        }
        if (codes.contains("PROJECT")) {
            sources.put("PROJECT", projectDynamicOptions(tenantId));
        }
        return sources;
    }

    private List<Map<String, Object>> flattenDeptTree(List<Map<String, Object>> tree) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> node : tree) {
            Object id = node.get("id");
            Object name = node.get("name");
            if (id != null && name != null) {
                result.add(linkedMap("value", id, "label", String.valueOf(name)));
            }
            Object children = node.get("children");
            if (children instanceof List<?> childList) {
                childList.stream()
                        .filter(Map.class::isInstance)
                        .map(Map.class::cast)
                        .forEach(child -> result.addAll(flattenDeptTree(List.of(child))));
            }
        }
        return result;
    }

    private List<Map<String, Object>> projectDynamicOptions(Long tenantId) {
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(tenantId);
        if (!dataScope.tenantAllowed()) {
            return List.of();
        }
        List<ScmProject> projects = projectService.list(new LambdaQueryWrapper<ScmProject>()
                .eq(ScmProject::getTenantId, tenantId)
                .eq(ScmProject::getDeleted, 0)
                .orderByDesc(ScmProject::getUpdateTime)
                .orderByDesc(ScmProject::getId));
        Map<Long, Set<Long>> memberUserIds = membersByProject(projects.stream().map(ScmProject::getId).toList()).entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue().stream()
                                .map(ScmProjectMember::getUserId)
                                .filter(Objects::nonNull)
                                .collect(Collectors.toCollection(LinkedHashSet::new))
                ));
        return projects.stream()
                .filter(project -> projectVisible(project, dataScope, memberUserIds.getOrDefault(project.getId(), Set.of())))
                .map(project -> linkedMap(
                        "value", project.getId(),
                        "label", project.getName(),
                        "code", safe(project.getCode())
                ))
                .toList();
    }

    private Map<Long, List<ScmProjectMember>> membersByProject(List<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return Map.of();
        }
        return projectMemberService.list(new LambdaQueryWrapper<ScmProjectMember>()
                        .in(ScmProjectMember::getProjectId, projectIds))
                .stream()
                .collect(Collectors.groupingBy(ScmProjectMember::getProjectId));
    }

    private boolean projectVisible(ScmProject project, AccessControlService.DataScope dataScope, Set<Long> memberUserIds) {
        if (project == null || dataScope == null || !dataScope.tenantAllowed()) {
            return false;
        }
        if (dataScope.tenantWide()) {
            return true;
        }
        Long currentUserId = currentUserId();
        if (dataScope.selfOnly()) {
            return Objects.equals(project.getManagerId(), currentUserId) || memberUserIds.contains(currentUserId);
        }
        if (dataScope.deptId() != null && Objects.equals(project.getDeptId(), dataScope.deptId())) {
            return true;
        }
        return dataScope.deptIds() != null && dataScope.deptIds().contains(project.getDeptId());
    }

    private Map<Long, SysUser> userMap(Long tenantId) {
        return userService.list(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getTenantId, tenantId)
                        .orderByAsc(SysUser::getId))
                .stream()
                .collect(Collectors.toMap(SysUser::getId, user -> user, (left, right) -> left, LinkedHashMap::new));
    }

    private String formManagerName(WfFormDefinition form, Map<Long, SysUser> userMap) {
        if (form.getManagerId() == null) {
            return safe(form.getManagerName());
        }
        SysUser manager = userMap.get(form.getManagerId());
        return manager == null ? safe(form.getManagerName()) : displayName(manager);
    }

    private Long currentTenantId() {
        Long tenantId = TenantContext.getTenantId();
        return tenantId == null ? AccessControlService.DEFAULT_PLATFORM_TENANT_ID : tenantId;
    }

    private Long currentUserId() {
        return accessControlService.currentUser().map(SysUser::getId).orElse(null);
    }

    private String roleName(Long roleId) {
        if (roleId == null) {
            return "";
        }
        SysRole role = roleService.getById(roleId);
        return role == null ? "" : safe(role.getName());
    }

    private String displayName(SysUser user) {
        if (user == null) {
            return "-";
        }
        return user.getRealName() != null && !user.getRealName().isBlank() ? user.getRealName() : safe(user.getUsername());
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

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String safe(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private boolean bool(Boolean value, boolean defaultValue) {
        return value == null ? defaultValue : value;
    }

    private boolean boolValue(Object value, boolean defaultValue) {
        if (value instanceof Boolean boolValue) {
            return boolValue;
        }
        if (value == null) {
            return defaultValue;
        }
        return Boolean.parseBoolean(String.valueOf(value));
    }

    private int number(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }

    private String normalizeDataSourceType(String controlType, String sourceType) {
        if (!OPTION_CONTROL_TYPES.contains(controlType == null ? "" : controlType.trim().toUpperCase())) {
            return "STATIC";
        }
        String normalized = trimToNull(sourceType);
        if (normalized == null) {
            return "STATIC";
        }
        normalized = normalized.toUpperCase();
        return DYNAMIC_SOURCE_TYPES.contains(normalized) ? normalized : "STATIC";
    }

    private String normalizeDataSourceCode(String sourceCode) {
        String normalized = trimToNull(sourceCode);
        return normalized == null ? null : normalized.toUpperCase();
    }

    private String normalizeApprovalMode(String approvalMode) {
        String normalized = trimToNull(approvalMode);
        if (normalized == null) {
            return "ANY_ONE";
        }
        normalized = normalized.toUpperCase();
        return APPROVAL_MODES.contains(normalized) ? normalized : "ANY_ONE";
    }

    private String normalizeAlign(String align) {
        String normalized = trimToNull(align);
        if (normalized == null) {
            return "LEFT";
        }
        normalized = normalized.toUpperCase();
        return Set.of("LEFT", "CENTER", "RIGHT").contains(normalized) ? normalized : "LEFT";
    }

    private String normalizeFixed(String fixed) {
        String normalized = trimToNull(fixed);
        if (normalized == null) {
            return "NONE";
        }
        normalized = normalized.toUpperCase();
        return Set.of("NONE", "LEFT", "RIGHT").contains(normalized) ? normalized : "NONE";
    }

    private String normalizedApprovalMode(ProcessNodeCfg node) {
        return normalizeApprovalMode(node == null ? null : node.approvalMode());
    }

    private String approvalModeLabel(String approvalMode) {
        return "ALL".equals(approvalMode) ? "会签审批" : "任一人审批";
    }

    private List<Long> distinctLongs(List<Long> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }
        return values.stream().filter(Objects::nonNull).distinct().toList();
    }

    private List<String> splitCodes(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .toList();
    }

    private ProcessNodeCfg nodeByKey(List<ProcessNodeCfg> nodes, String nodeKey) {
        if (nodeKey == null) {
            return null;
        }
        return nodes.stream()
                .filter(node -> Objects.equals(node.nodeKey(), nodeKey))
                .findFirst()
                .orElse(null);
    }

    private String resolveNextNodeKey(List<ProcessNodeCfg> nodes, String fromNodeKey, Map<String, Object> data) {
        ProcessNodeCfg node = nodeByKey(nodes, fromNodeKey == null ? "START" : fromNodeKey);
        if (node == null) {
            ProcessNodeCfg start = nodeByKey(nodes, "START");
            return start == null ? null : trimToNull(start.nextNodeKey());
        }
        if ("CONDITION".equals(node.nodeType())) {
            return resolveConditionDecision(node, data, nodes).nextNodeKey();
        }
        String nextKey = trimToNull(node.nextNodeKey());
        return nextKey == null ? fallbackNextNodeKey(nodes, node) : nextKey;
    }

    private String fallbackNextNodeKey(List<ProcessNodeCfg> nodes, ProcessNodeCfg node) {
        for (int index = 0; index < nodes.size(); index++) {
            if (Objects.equals(nodes.get(index).nodeKey(), node.nodeKey())) {
                return index + 1 < nodes.size() ? nodes.get(index + 1).nodeKey() : "END";
            }
        }
        return "END";
    }

    private ConditionDecision resolveConditionDecision(ProcessNodeCfg node, Map<String, Object> data, List<ProcessNodeCfg> nodes) {
        for (ConditionBranchCfg branch : node.branches()) {
            if (matchesCondition(data.get(branch.fieldKey()), branch.operator(), branch.compareValue())) {
                return new ConditionDecision(branch.nextNodeKey(), branch.branchName(), buildConditionSummary(branch, true));
            }
        }
        String defaultNext = trimToNull(node.defaultNextNodeKey());
        return new ConditionDecision(defaultNext == null ? fallbackNextNodeKey(nodes, node) : defaultNext, "默认分支", "未命中条件，走默认分支");
    }

    private String buildConditionSummary(ConditionBranchCfg branch, boolean matched) {
        String text = safe(branch.fieldKey()) + " " + safe(branch.operator()) + " " + safe(branch.compareValue());
        return matched ? "命中条件：" + text : "条件：" + text;
    }

    private boolean matchesCondition(Object value, String operator, String compareValue) {
        String normalizedOperator = operator == null ? "=" : operator.trim().toUpperCase();
        if ("CONTAINS".equals(normalizedOperator) || "NOT_CONTAINS".equals(normalizedOperator)) {
            boolean contains = containsValue(value, compareValue);
            return "CONTAINS".equals(normalizedOperator) ? contains : !contains;
        }
        BigDecimal leftNumber = toNumber(value);
        BigDecimal rightNumber = toNumber(compareValue);
        if (leftNumber != null && rightNumber != null) {
            int compare = leftNumber.compareTo(rightNumber);
            return switch (normalizedOperator) {
                case ">" -> compare > 0;
                case ">=" -> compare >= 0;
                case "<" -> compare < 0;
                case "<=" -> compare <= 0;
                case "!=" -> compare != 0;
                default -> compare == 0;
            };
        }
        String left = value == null ? "" : String.valueOf(value).trim();
        String right = compareValue == null ? "" : compareValue.trim();
        int compare = left.compareTo(right);
        return switch (normalizedOperator) {
            case ">" -> compare > 0;
            case ">=" -> compare >= 0;
            case "<" -> compare < 0;
            case "<=" -> compare <= 0;
            case "!=" -> !Objects.equals(left, right);
            default -> Objects.equals(left, right);
        };
    }

    private boolean containsValue(Object value, String compareValue) {
        if (value == null) {
            return false;
        }
        String right = compareValue == null ? "" : compareValue.trim();
        if (value instanceof Collection<?> collection) {
            return collection.stream().anyMatch(item -> item != null && (Objects.equals(String.valueOf(item), right) || String.valueOf(item).contains(right)));
        }
        String left = String.valueOf(value);
        return left.contains(right);
    }

    private BigDecimal toNumber(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(value).trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private String nodeKeyOf(ProcessNodeReq node, int index) {
        String nodeKey = trimToNull(node.nodeKey());
        return nodeKey == null ? "node_" + index : nodeKey.trim();
    }

    private Map<String, Object> option(String value, String label) {
        return Map.of("value", value, "label", label);
    }

    private Map<String, Object> control(String value, String label) {
        return Map.of("value", value, "label", label, "dragLabel", label);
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

    public record StatusReq(@NotNull Boolean enabled) {
    }

    public record OptionReq(
            @NotBlank @Size(max = 64) String itemValue,
            @NotBlank @Size(max = 120) String itemLabel
    ) {
    }

    public record TableLayoutReq(
            @NotBlank @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{1,63}$", message = "布局字段格式不正确") String fieldKey,
            @Size(max = 100) String title,
            Integer width,
            Boolean visible,
            Integer sort,
            String align,
            String fixed,
            Boolean wrapAfter
    ) {
    }

    public record FormFieldReq(
            @NotBlank @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{1,63}$", message = "字段标识格式不正确") String fieldKey,
            @NotBlank @Size(max = 100) String label,
            @NotBlank String controlType,
            Boolean required,
            Boolean formVisible,
            Boolean tableVisible,
            String placeholder,
            String defaultValue,
            List<OptionReq> options,
            Integer sort,
            Integer span,
            String dataSourceType,
            String dataSourceCode,
            Map<String, Object> templateConfig
    ) {
    }

    public record FormReq(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{2,64}$", message = "表单编码格式不正确") String code,
            @NotBlank String bizType,
            @NotBlank String renderMode,
            @Size(max = 64) String category,
            Boolean approvalEnabled,
            Long processId,
            Long managerId,
            List<Long> visibleMemberIds,
            @NotNull Boolean enabled,
            @Size(max = 500) String description,
            @NotEmpty List<FormFieldReq> fields,
            List<TableLayoutReq> tableLayout
    ) {
    }

    public record RecordSubmitReq(
            @Size(max = 120) String title,
            Long projectId,
            @NotNull Map<String, Object> data
    ) {
    }

    public record ConditionBranchReq(
            String branchKey,
            @Size(max = 100) String branchName,
            @NotBlank String fieldKey,
            @NotBlank String operator,
            @Size(max = 120) String compareValue,
            @NotBlank String nextNodeKey,
            Integer sort
    ) {
    }

    public record ProcessNodeReq(
            String nodeKey,
            @NotBlank @Size(max = 100) String nodeName,
            @NotBlank String nodeType,
            String approverType,
            Long approverUserId,
            Long approverRoleId,
            Long approverDeptId,
            Integer approverLevel,
            Integer sort,
            @Size(max = 255) String remark,
            String nextNodeKey,
            String approvalMode,
            List<Long> ccUserIds,
            List<Long> ccRoleIds,
            List<Long> ccDeptIds,
            List<ConditionBranchReq> branches,
            String defaultNextNodeKey
    ) {
    }

    public record ProcessReq(
            @NotNull Long formId,
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{2,64}$", message = "流程编码格式不正确") String code,
            @NotBlank String bizType,
            @NotNull Boolean enabled,
            @Size(max = 500) String description,
            @NotEmpty List<ProcessNodeReq> nodes
    ) {
    }

    public record ProcessPreviewReq(Map<String, Object> data) {
    }

    public record ProcessStartReq(
            @Size(max = 120) String title,
            @NotNull Map<String, Object> data
    ) {
    }

    public record ApprovalTemplateReq(
            @NotBlank @Size(max = 128) String name,
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_:-]{2,64}$", message = "模板编码仅支持字母、数字、下划线、中划线、冒号") String code,
            @Size(max = 255) String description,
            @NotBlank String moduleCode,
            @NotEmpty List<Long> formIds,
            @NotNull Boolean enabled,
            ApprovalScopeReq visibleScope,
            ApprovalScopeReq manageScope,
            ApprovalScopeReq submitScope,
            ApprovalScopeReq editScope,
            List<ApprovalFieldPermissionReq> fieldPermissions
    ) {
    }

    public record ApprovalScopeReq(
            List<Long> roleIds,
            List<Long> deptIds,
            List<Long> userIds
    ) {
    }

    public record ApprovalFieldPermissionReq(
            @NotNull Long formId,
            @NotBlank String fieldKey,
            @NotNull Boolean visible,
            @NotNull Boolean editable
    ) {
    }

    public record ApprovalScopeCfg(
            List<Long> roleIds,
            List<Long> deptIds,
            List<Long> userIds
    ) {
    }

    public record ApprovalFieldPermissionCfg(
            Long formId,
            String fieldKey,
            Boolean visible,
            Boolean editable
    ) {
    }

    public record ApprovalReadyForm(
            WfFormDefinition form,
            WfProcessDefinition process
    ) {
    }

    public record TaskActionReq(@Size(max = 255) String comment) {
    }

    public record OptionCfg(String itemValue, String itemLabel) {
    }

    public record TableLayoutCfg(
            String fieldKey,
            String title,
            Integer width,
            Boolean visible,
            Integer sort,
            String align,
            String fixed,
            Boolean wrapAfter
    ) {
    }

    public record FormFieldCfg(
            String fieldKey,
            String label,
            String controlType,
            Boolean required,
            Boolean formVisible,
            Boolean tableVisible,
            String placeholder,
            String defaultValue,
            List<OptionCfg> options,
            Integer sort,
            Integer span,
            String dataSourceType,
            String dataSourceCode,
            Map<String, Object> templateConfig
    ) {
        public FormFieldCfg(
                String fieldKey,
                String label,
                String controlType,
                Boolean required,
                Boolean formVisible,
                Boolean tableVisible,
                String placeholder,
                String defaultValue,
                List<OptionCfg> options,
                Integer sort,
                Integer span,
                String dataSourceType,
                String dataSourceCode
        ) {
            this(fieldKey, label, controlType, required, formVisible, tableVisible, placeholder, defaultValue, options, sort, span, dataSourceType, dataSourceCode, null);
        }
    }

    public record ConditionBranchCfg(
            String branchKey,
            String branchName,
            String fieldKey,
            String operator,
            String compareValue,
            String nextNodeKey,
            Integer sort
    ) {
    }

    public record ProcessNodeCfg(
            String nodeKey,
            String nodeName,
            String nodeType,
            String approverType,
            Long approverUserId,
            Long approverRoleId,
            Long approverDeptId,
            Integer approverLevel,
            Integer sort,
            String remark,
            String nextNodeKey,
            String approvalMode,
            List<Long> ccUserIds,
            List<Long> ccRoleIds,
            List<Long> ccDeptIds,
            List<ConditionBranchCfg> branches,
            String defaultNextNodeKey
    ) {
        public ProcessNodeCfg(
                String nodeKey,
                String nodeName,
                String nodeType,
                String approverType,
                Long approverUserId,
                Long approverRoleId,
                Long approverDeptId,
                Integer sort,
                String remark,
                String nextNodeKey,
                String approvalMode,
                List<Long> ccUserIds,
                List<Long> ccRoleIds,
                List<Long> ccDeptIds,
                List<ConditionBranchCfg> branches,
                String defaultNextNodeKey
        ) {
            this(nodeKey, nodeName, nodeType, approverType, approverUserId, approverRoleId, approverDeptId, null, sort, remark, nextNodeKey, approvalMode, ccUserIds, ccRoleIds, ccDeptIds, branches, defaultNextNodeKey);
        }
    }

    private record ConditionDecision(String nextNodeKey, String branchName, String summary) {
    }

    private record CcRecipient(Long userId, String userName, String sourceType, Long sourceId, String sourceName) {
    }
}
