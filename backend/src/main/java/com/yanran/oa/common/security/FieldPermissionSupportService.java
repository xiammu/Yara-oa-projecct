package com.yanran.oa.common.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yanran.oa.modules.project.entity.ScmProject;
import com.yanran.oa.modules.project.service.ScmProjectService;
import com.yanran.oa.modules.system.entity.SysRoleFieldPermission;
import com.yanran.oa.modules.system.entity.SysUser;
import com.yanran.oa.modules.system.entity.SysUserRole;
import com.yanran.oa.modules.system.service.SysUserRoleService;
import com.yanran.oa.modules.system.service.SysUserService;
import com.yanran.oa.modules.system.support.AccessControlService;
import com.yanran.oa.modules.system.support.FieldPermissionMetadataService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FieldPermissionSupportService {
    private final AccessControlService accessControlService;
    private final FieldPermissionMetadataService metadataService;
    private final ObjectMapper objectMapper;
    private final ScmProjectService projectService;
    private final SysUserService userService;
    private final SysUserRoleService userRoleService;

    public FieldPermissionSupportService(
            AccessControlService accessControlService,
            FieldPermissionMetadataService metadataService,
            ObjectMapper objectMapper,
            ScmProjectService projectService,
            SysUserService userService,
            SysUserRoleService userRoleService
    ) {
        this.accessControlService = accessControlService;
        this.metadataService = metadataService;
        this.objectMapper = objectMapper;
        this.projectService = projectService;
        this.userService = userService;
        this.userRoleService = userRoleService;
    }

    public String deniedMessage(List<String> modules, Object payload, Long entityId) {
        if (modules == null || modules.isEmpty() || payload == null) {
            return null;
        }
        Map<String, Object> payloadMap = objectMapper.convertValue(payload, new TypeReference<>() {
        });
        if (payloadMap == null || payloadMap.isEmpty()) {
            return null;
        }
        Map<String, Object> existingValues = entityId == null ? Map.of() : existingValues(modules, entityId);
        for (String moduleCode : modules) {
            Map<String, AccessControlService.FieldAccess> fieldAccessMap = accessControlService.currentFieldPermissions(moduleCode);
            Set<String> fieldKeys = metadataService.fieldKeys(List.of(moduleCode));
            for (String fieldKey : fieldKeys) {
                if (!payloadMap.containsKey(fieldKey)) {
                    continue;
                }
                AccessControlService.FieldAccess access = fieldAccessMap.getOrDefault(fieldKey, new AccessControlService.FieldAccess(true, true));
                if (access.editable()) {
                    continue;
                }
                Object incomingValue = normalize(payloadMap.get(fieldKey));
                Object existingValue = normalize(existingValues.get(fieldKey));
                if (!Objects.equals(incomingValue, existingValue)) {
                    return "字段“" + fieldLabel(moduleCode, fieldKey) + "”无编辑权限";
                }
            }
        }
        return null;
    }

    public Object filterResponse(List<String> modules, Object body) {
        if (body == null || modules == null || modules.isEmpty()) {
            return body;
        }
        Set<String> fieldKeys = metadataService.fieldKeys(modules);
        if (fieldKeys.isEmpty()) {
            return body;
        }
        Map<String, AccessControlService.FieldAccess> accessMap = accessControlService.currentFieldPermissions(modules);
        return filterValue(body, fieldKeys, accessMap);
    }

    private Object filterValue(Object value, Set<String> fieldKeys, Map<String, AccessControlService.FieldAccess> accessMap) {
        if (value instanceof Map<?, ?> rawMap) {
            LinkedHashMap<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                String key = String.valueOf(entry.getKey());
                if (fieldKeys.contains(key) && !accessMap.getOrDefault(key, new AccessControlService.FieldAccess(true, true)).visible()) {
                    continue;
                }
                result.put(key, filterValue(entry.getValue(), fieldKeys, accessMap));
            }
            return result;
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream()
                    .map(item -> filterValue(item, fieldKeys, accessMap))
                    .collect(Collectors.toList());
        }
        return value;
    }

    private Map<String, Object> existingValues(List<String> modules, Long entityId) {
        if (modules.contains("project")) {
            ScmProject project = projectService.getById(entityId);
            if (project != null) {
                LinkedHashMap<String, Object> values = new LinkedHashMap<>();
                values.put("deptId", project.getDeptId());
                values.put("managerId", project.getManagerId());
                values.put("name", project.getName());
                values.put("shortName", project.getShortName());
                values.put("code", project.getCode());
                values.put("location", project.getLocation());
                values.put("customerName", project.getCustomerName());
                values.put("projectType", project.getProjectType());
                values.put("region", project.getRegion());
                values.put("status", project.getStatus());
                values.put("stage", project.getStage());
                values.put("progressPercent", project.getProgressPercent());
                values.put("riskLevel", project.getRiskLevel());
                values.put("overview", project.getOverview());
                values.put("contractAmount", project.getContractAmount());
                values.put("constructionUnit", project.getConstructionUnit());
                values.put("supervisionUnit", project.getSupervisionUnit());
                values.put("builderUnit", project.getBuilderUnit());
                values.put("startDate", project.getStartDate());
                values.put("plannedEndDate", project.getPlannedEndDate());
                values.put("actualEndDate", project.getActualEndDate());
                values.put("safeDays", project.getSafeDays());
                return values;
            }
        }
        if (modules.contains("user")) {
            SysUser user = userService.getById(entityId);
            if (user != null) {
                List<Long> roleIds = userRoleService.list(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, entityId))
                        .stream()
                        .filter(item -> Objects.equals(item.getTenantId(), user.getTenantId()))
                        .map(SysUserRole::getRoleId)
                        .distinct()
                        .toList();
                LinkedHashMap<String, Object> values = new LinkedHashMap<>();
                values.put("tenantId", user.getTenantId());
                values.put("deptId", user.getDeptId());
                values.put("username", user.getUsername());
                values.put("realName", user.getRealName());
                values.put("mobile", user.getMobile());
                values.put("email", user.getEmail());
                values.put("password", user.getPassword());
                values.put("enabled", user.getEnabled());
                values.put("roleIds", roleIds);
                return values;
            }
        }
        return Map.of();
    }

    private String fieldLabel(String moduleCode, String fieldKey) {
        return metadataService.modules().stream()
                .filter(module -> Objects.equals(module.moduleCode(), moduleCode))
                .flatMap(module -> module.fields().stream())
                .filter(field -> Objects.equals(field.fieldKey(), fieldKey))
                .map(FieldPermissionMetadataService.FieldMeta::fieldLabel)
                .findFirst()
                .orElse(fieldKey);
    }

    private Object normalize(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String stringValue) {
            return stringValue.trim();
        }
        if (value instanceof Number numberValue) {
            return new BigDecimal(numberValue.toString()).stripTrailingZeros().toPlainString();
        }
        if (value instanceof Boolean || value instanceof LocalDate || value instanceof LocalDateTime) {
            return value.toString();
        }
        if (value instanceof Collection<?> collection) {
            List<String> result = new ArrayList<>();
            for (Object item : collection) {
                Object normalized = normalize(item);
                if (normalized != null) {
                    result.add(String.valueOf(normalized));
                }
            }
            return result.stream().sorted().toList();
        }
        if (value.getClass().isArray()) {
            Object[] array = (Object[]) value;
            List<String> result = new ArrayList<>();
            for (Object item : array) {
                Object normalized = normalize(item);
                if (normalized != null) {
                    result.add(String.valueOf(normalized));
                }
            }
            return result.stream().sorted().toList();
        }
        if (value instanceof Map<?, ?> mapValue) {
            LinkedHashMap<String, Object> result = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : mapValue.entrySet()) {
                result.put(String.valueOf(entry.getKey()), normalize(entry.getValue()));
            }
            return result;
        }
        return String.valueOf(value);
    }
}
