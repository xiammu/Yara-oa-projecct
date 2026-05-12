package com.yanran.oa.modules.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.yanran.oa.modules.system.entity.SysOption;
import com.yanran.oa.modules.system.mapper.SysOptionMapper;
import com.yanran.oa.modules.system.service.SysOptionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SysOptionServiceImpl extends ServiceImpl<SysOptionMapper, SysOption> implements SysOptionService {
    @Override
    public List<SysOption> listByTypeCodes(Collection<String> typeCodes, boolean includeDisabled) {
        LambdaQueryWrapper<SysOption> wrapper = new LambdaQueryWrapper<SysOption>()
                .orderByAsc(SysOption::getTypeCode)
                .orderByAsc(SysOption::getSort)
                .orderByAsc(SysOption::getId);
        if (typeCodes != null && !typeCodes.isEmpty()) {
            wrapper.in(SysOption::getTypeCode, typeCodes.stream().filter(Objects::nonNull).map(String::trim).filter(value -> !value.isBlank()).toList());
        }
        if (!includeDisabled) {
            wrapper.eq(SysOption::getEnabled, true);
        }
        return list(wrapper);
    }

    @Override
    public Map<String, List<SysOption>> groupedOptions(Collection<String> typeCodes, boolean includeDisabled) {
        return listByTypeCodes(typeCodes, includeDisabled).stream()
                .collect(Collectors.groupingBy(SysOption::getTypeCode, LinkedHashMap::new, Collectors.toList()));
    }

    @Override
    public Set<String> enabledValues(String typeCode) {
        if (typeCode == null || typeCode.isBlank()) {
            return Set.of();
        }
        return list(new LambdaQueryWrapper<SysOption>()
                .eq(SysOption::getTypeCode, typeCode.trim())
                .eq(SysOption::getEnabled, true)
                .orderByAsc(SysOption::getSort)
                .orderByAsc(SysOption::getId)).stream()
                .map(SysOption::getItemValue)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    @Override
    @Transactional
    public void replaceGroup(String typeCode, String typeName, List<SysOption> items) {
        remove(new LambdaQueryWrapper<SysOption>().eq(SysOption::getTypeCode, typeCode));
        if (items == null || items.isEmpty()) {
            return;
        }
        List<SysOption> normalized = items.stream().map(item -> {
            SysOption option = new SysOption();
            option.setTypeCode(typeCode);
            option.setTypeName(typeName);
            option.setItemValue(item.getItemValue());
            option.setItemLabel(item.getItemLabel());
            option.setSort(item.getSort() == null ? 0 : item.getSort());
            option.setEnabled(item.getEnabled() == null || item.getEnabled());
            option.setRemark(item.getRemark());
            return option;
        }).toList();
        saveBatch(normalized);
    }
}
