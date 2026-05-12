package com.yanran.oa.modules.system.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.yanran.oa.modules.system.entity.SysOption;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface SysOptionService extends IService<SysOption> {
    List<SysOption> listByTypeCodes(Collection<String> typeCodes, boolean includeDisabled);

    Map<String, List<SysOption>> groupedOptions(Collection<String> typeCodes, boolean includeDisabled);

    Set<String> enabledValues(String typeCode);

    void replaceGroup(String typeCode, String typeName, List<SysOption> items);
}
