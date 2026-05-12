package com.yanran.oa.modules.system.support;

import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FieldPermissionMetadataService {
    private final List<ModuleMeta> modules = List.of(
            new ModuleMeta("project", "项目基础信息", List.of(
                    field("basic", "name", "项目名称"),
                    field("basic", "shortName", "项目简称"),
                    field("basic", "code", "项目编码"),
                    field("org", "deptId", "所属部门"),
                    field("org", "managerId", "项目负责人"),
                    field("customer", "customerName", "客户名称"),
                    field("basic", "projectType", "项目类型"),
                    field("basic", "region", "项目区域"),
                    field("basic", "location", "项目地址"),
                    field("status", "status", "项目状态"),
                    field("status", "stage", "当前阶段"),
                    field("status", "progressPercent", "完成进度"),
                    field("status", "riskLevel", "风险等级"),
                    field("finance", "contractAmount", "合同金额"),
                    field("status", "safeDays", "安全天数"),
                    field("schedule", "startDate", "开工日期"),
                    field("schedule", "plannedEndDate", "计划完工"),
                    field("schedule", "actualEndDate", "实际完工"),
                    field("partner", "constructionUnit", "建设单位"),
                    field("partner", "supervisionUnit", "监理单位"),
                    field("partner", "builderUnit", "施工单位"),
                    field("basic", "overview", "项目说明")
            )),
            new ModuleMeta("project_progress", "项目进度", List.of(
                    field("progress", "progressDate", "更新日期"),
                    field("progress", "progressPercent", "完成进度"),
                    field("progress", "stage", "当前阶段"),
                    field("progress", "riskLevel", "风险等级"),
                    field("progress", "issueCount", "待办事项"),
                    field("progress", "summary", "进度说明")
            )),
            new ModuleMeta("project_member", "项目成员", List.of(
                    field("member", "userId", "选择成员"),
                    field("member", "memberRole", "项目角色"),
                    field("member", "dutyDesc", "职责说明"),
                    field("member", "mobile", "联系电话"),
                    field("member", "joinedOn", "加入日期"),
                    field("member", "sort", "排序")
            )),
            new ModuleMeta("user", "用户信息", List.of(
                    field("org", "tenantId", "所属租户"),
                    field("org", "deptId", "所属部门"),
                    field("account", "username", "登录账号"),
                    field("account", "realName", "姓名"),
                    field("account", "mobile", "手机号"),
                    field("account", "email", "邮箱"),
                    field("account", "password", "密码"),
                    field("account", "enabled", "账号状态"),
                    field("org", "roleIds", "角色分配")
            ))
    );

    private final Map<String, ModuleMeta> moduleMap = modules.stream()
            .collect(Collectors.toMap(ModuleMeta::moduleCode, item -> item, (left, right) -> left, LinkedHashMap::new));

    public List<ModuleMeta> modules() {
        return modules;
    }

    public boolean hasModule(String moduleCode) {
        return moduleMap.containsKey(moduleCode);
    }

    public boolean hasField(String moduleCode, String fieldKey) {
        ModuleMeta moduleMeta = moduleMap.get(moduleCode);
        if (moduleMeta == null) {
            return false;
        }
        return moduleMeta.fields().stream().anyMatch(field -> Objects.equals(field.fieldKey(), fieldKey));
    }

    public Set<String> fieldKeys(List<String> moduleCodes) {
        if (moduleCodes == null || moduleCodes.isEmpty()) {
            return Set.of();
        }
        return moduleCodes.stream()
                .map(moduleMap::get)
                .filter(Objects::nonNull)
                .flatMap(module -> module.fields().stream())
                .map(FieldMeta::fieldKey)
                .collect(Collectors.toSet());
    }

    public List<Map<String, Object>> moduleMaps() {
        return modules.stream().map(module -> Map.<String, Object>of(
                "moduleCode", module.moduleCode(),
                "moduleName", module.moduleName(),
                "fields", module.fields().stream().map(field -> Map.<String, Object>of(
                        "groupName", field.groupName(),
                        "fieldKey", field.fieldKey(),
                        "fieldLabel", field.fieldLabel(),
                        "visible", field.defaultVisible(),
                        "editable", field.defaultEditable()
                )).toList()
        )).toList();
    }

    public AccessControlService.FieldAccess defaultAccess(String moduleCode, String fieldKey) {
        ModuleMeta moduleMeta = moduleMap.get(moduleCode);
        if (moduleMeta == null) {
            return new AccessControlService.FieldAccess(true, true);
        }
        return moduleMeta.fields().stream()
                .filter(field -> Objects.equals(field.fieldKey(), fieldKey))
                .findFirst()
                .map(field -> new AccessControlService.FieldAccess(field.defaultVisible(), field.defaultEditable()))
                .orElseGet(() -> new AccessControlService.FieldAccess(true, true));
    }

    private static FieldMeta field(String groupName, String fieldKey, String fieldLabel) {
        return new FieldMeta(groupName, fieldKey, fieldLabel, true, true);
    }

    public record ModuleMeta(String moduleCode, String moduleName, List<FieldMeta> fields) {
    }

    public record FieldMeta(
            String groupName,
            String fieldKey,
            String fieldLabel,
            boolean defaultVisible,
            boolean defaultEditable
    ) {
    }
}
