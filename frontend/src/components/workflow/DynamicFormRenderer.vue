<template>
  <div class="dynamic-form-renderer">
    <el-empty v-if="!sortedFields.length" description="暂无字段配置" :image-size="80" />

    <el-empty v-else-if="viewMode === 'table' && !tableColumns.length" description="当前表格布局未配置可见列" :image-size="80" />

    <div v-else-if="viewMode === 'table'" class="preview-table">
      <section
        v-for="(row, rowIndex) in tableRows"
        :key="`table-row-${rowIndex}`"
        class="table-layout-row"
      >
        <div class="table-layout-head" :style="rowGridStyle(row)">
          <div
            v-for="column in row"
            :key="`head-${column.field.fieldKey}`"
            class="table-layout-head-cell"
            :style="cellTextStyle(column.layout.align)"
          >
            <span class="table-layout-head-label">
              <span v-if="column.field.required" class="required-mark">*</span>
              <span>{{ column.layout.title || column.field.label }}</span>
            </span>
          </div>
        </div>
        <div class="table-layout-body" :style="rowGridStyle(row)">
          <div
            v-for="column in row"
            :key="`body-${column.field.fieldKey}`"
            class="table-layout-body-cell"
            :style="cellTextStyle(column.layout.align)"
          >
            <template v-if="column.field.controlType === 'INPUT'">
              <el-input
                :model-value="valueOf(column.field)"
                :placeholder="column.field.placeholder || `请输入${column.field.label}`"
                :disabled="isFieldDisabled(column.field)"
                @update:model-value="updateField(column.field.fieldKey, $event)"
              />
            </template>

            <template v-else-if="column.field.controlType === 'TEXTAREA'">
              <el-input
                type="textarea"
                :rows="3"
                :model-value="valueOf(column.field)"
                :placeholder="column.field.placeholder || `请输入${column.field.label}`"
                :disabled="isFieldDisabled(column.field)"
                @update:model-value="updateField(column.field.fieldKey, $event)"
              />
            </template>

            <template v-else-if="column.field.controlType === 'NUMBER' || column.field.controlType === 'AMOUNT'">
              <el-input-number
                :model-value="numberValueOf(column.field)"
                :min="0"
                :step="column.field.controlType === 'AMOUNT' ? 100 : 1"
                :precision="column.field.controlType === 'AMOUNT' ? 2 : 0"
                :disabled="isFieldDisabled(column.field)"
                controls-position="right"
                class="full-width"
                @update:model-value="updateField(column.field.fieldKey, $event)"
              />
            </template>

            <template v-else-if="column.field.controlType === 'SELECT' || column.field.controlType === 'USER' || column.field.controlType === 'DEPT'">
              <el-select
                :model-value="valueOf(column.field)"
                :placeholder="column.field.placeholder || `请选择${column.field.label}`"
                :disabled="isFieldDisabled(column.field)"
                clearable
                filterable
                class="full-width"
                @update:model-value="updateField(column.field.fieldKey, $event)"
              >
                <el-option
                  v-for="option in optionsFor(column.field)"
                  :key="option.value"
                  :label="option.label"
                  :value="option.value"
                />
              </el-select>
            </template>

            <template v-else-if="column.field.controlType === 'MULTI_SELECT'">
              <el-select
                :model-value="arrayValueOf(column.field)"
                multiple
                collapse-tags
                collapse-tags-tooltip
                :placeholder="column.field.placeholder || `请选择${column.field.label}`"
                :disabled="isFieldDisabled(column.field)"
                class="full-width"
                @update:model-value="updateField(column.field.fieldKey, $event)"
              >
                <el-option
                  v-for="option in optionsFor(column.field)"
                  :key="option.value"
                  :label="option.label"
                  :value="option.value"
                />
              </el-select>
            </template>

            <template v-else-if="column.field.controlType === 'RADIO'">
              <el-radio-group
                :model-value="valueOf(column.field)"
                :disabled="isFieldDisabled(column.field)"
                @update:model-value="updateField(column.field.fieldKey, $event)"
              >
                <el-radio v-for="option in optionsFor(column.field)" :key="option.value" :value="option.value">
                  {{ option.label }}
                </el-radio>
              </el-radio-group>
            </template>

            <template v-else-if="column.field.controlType === 'CHECKBOX'">
              <el-checkbox-group
                :model-value="arrayValueOf(column.field)"
                :disabled="isFieldDisabled(column.field)"
                @update:model-value="updateField(column.field.fieldKey, $event)"
              >
                <el-checkbox v-for="option in optionsFor(column.field)" :key="option.value" :value="option.value">
                  {{ option.label }}
                </el-checkbox>
              </el-checkbox-group>
            </template>

            <template v-else-if="column.field.controlType === 'SWITCH'">
              <el-switch
                :model-value="Boolean(valueOf(column.field))"
                :disabled="isFieldDisabled(column.field)"
                @update:model-value="updateField(column.field.fieldKey, $event)"
              />
            </template>

            <template v-else-if="column.field.controlType === 'DATE' || column.field.controlType === 'DATETIME'">
              <el-date-picker
                :model-value="valueOf(column.field)"
                :type="column.field.controlType === 'DATE' ? 'date' : 'datetime'"
                :value-format="column.field.controlType === 'DATE' ? 'YYYY-MM-DD' : 'YYYY-MM-DD HH:mm:ss'"
                :disabled="isFieldDisabled(column.field)"
                class="full-width"
                @update:model-value="updateField(column.field.fieldKey, $event)"
              />
            </template>

            <template v-else-if="column.field.controlType === 'RICH_TABLE'">
              <RichTableField
                :model-value="richTableValueOf(column.field)"
                :template-config="column.field.templateConfig"
                :disabled="isFieldDisabled(column.field)"
                hide-summary
                @update:model-value="updateField(column.field.fieldKey, $event)"
              />
            </template>

            <template v-else>
              <el-input
                :model-value="valueOf(column.field)"
                :placeholder="column.field.placeholder || `请输入${column.field.label}`"
                :disabled="isFieldDisabled(column.field)"
                @update:model-value="updateField(column.field.fieldKey, $event)"
              />
            </template>

            <div
              v-if="needsDynamicSource(column.field) && !optionsFor(column.field).length && !isFieldDisabled(column.field)"
              class="field-tip"
            >
              当前数据源暂无可选项
            </div>
          </div>
        </div>
      </section>
    </div>

    <el-form v-else label-position="top" class="renderer-form">
      <el-row :gutter="16">
        <el-col
          v-for="field in formFields"
          :key="field.fieldKey"
          :span="normalizeSpan(field.span)"
        >
          <el-form-item :label="field.label" :required="field.required">
            <template v-if="field.controlType === 'INPUT'">
              <el-input
                :model-value="valueOf(field)"
                :placeholder="field.placeholder || `请输入${field.label}`"
                :disabled="isFieldDisabled(field)"
                @update:model-value="updateField(field.fieldKey, $event)"
              />
            </template>

            <template v-else-if="field.controlType === 'TEXTAREA'">
              <el-input
                type="textarea"
                :rows="4"
                :model-value="valueOf(field)"
                :placeholder="field.placeholder || `请输入${field.label}`"
                :disabled="isFieldDisabled(field)"
                @update:model-value="updateField(field.fieldKey, $event)"
              />
            </template>

            <template v-else-if="field.controlType === 'NUMBER' || field.controlType === 'AMOUNT'">
              <el-input-number
                :model-value="numberValueOf(field)"
                :min="0"
                :step="field.controlType === 'AMOUNT' ? 100 : 1"
                :precision="field.controlType === 'AMOUNT' ? 2 : 0"
                :disabled="isFieldDisabled(field)"
                controls-position="right"
                class="full-width"
                @update:model-value="updateField(field.fieldKey, $event)"
              />
            </template>

            <template v-else-if="field.controlType === 'SELECT' || field.controlType === 'USER' || field.controlType === 'DEPT'">
              <el-select
                :model-value="valueOf(field)"
                :placeholder="field.placeholder || `请选择${field.label}`"
                :disabled="isFieldDisabled(field)"
                clearable
                filterable
                class="full-width"
                @update:model-value="updateField(field.fieldKey, $event)"
              >
                <el-option
                  v-for="option in optionsFor(field)"
                  :key="option.value"
                  :label="option.label"
                  :value="option.value"
                />
              </el-select>
            </template>

            <template v-else-if="field.controlType === 'MULTI_SELECT'">
              <el-select
                :model-value="arrayValueOf(field)"
                multiple
                collapse-tags
                collapse-tags-tooltip
                :placeholder="field.placeholder || `请选择${field.label}`"
                :disabled="isFieldDisabled(field)"
                class="full-width"
                @update:model-value="updateField(field.fieldKey, $event)"
              >
                <el-option
                  v-for="option in optionsFor(field)"
                  :key="option.value"
                  :label="option.label"
                  :value="option.value"
                />
              </el-select>
            </template>

            <template v-else-if="field.controlType === 'RADIO'">
              <el-radio-group
                :model-value="valueOf(field)"
                :disabled="isFieldDisabled(field)"
                @update:model-value="updateField(field.fieldKey, $event)"
              >
                <el-radio v-for="option in optionsFor(field)" :key="option.value" :value="option.value">
                  {{ option.label }}
                </el-radio>
              </el-radio-group>
            </template>

            <template v-else-if="field.controlType === 'CHECKBOX'">
              <el-checkbox-group
                :model-value="arrayValueOf(field)"
                :disabled="isFieldDisabled(field)"
                @update:model-value="updateField(field.fieldKey, $event)"
              >
                <el-checkbox v-for="option in optionsFor(field)" :key="option.value" :value="option.value">
                  {{ option.label }}
                </el-checkbox>
              </el-checkbox-group>
            </template>

            <template v-else-if="field.controlType === 'SWITCH'">
              <el-switch
                :model-value="Boolean(valueOf(field))"
                :disabled="isFieldDisabled(field)"
                @update:model-value="updateField(field.fieldKey, $event)"
              />
            </template>

            <template v-else-if="field.controlType === 'DATE' || field.controlType === 'DATETIME'">
              <el-date-picker
                :model-value="valueOf(field)"
                :type="field.controlType === 'DATE' ? 'date' : 'datetime'"
                :value-format="field.controlType === 'DATE' ? 'YYYY-MM-DD' : 'YYYY-MM-DD HH:mm:ss'"
                :disabled="isFieldDisabled(field)"
                class="full-width"
                @update:model-value="updateField(field.fieldKey, $event)"
              />
            </template>

            <template v-else-if="field.controlType === 'RICH_TABLE'">
              <RichTableField
                :model-value="richTableValueOf(field)"
                :template-config="field.templateConfig"
                :disabled="isFieldDisabled(field)"
                @update:model-value="updateField(field.fieldKey, $event)"
              />
            </template>

            <template v-else>
              <el-input
                :model-value="valueOf(field)"
                :placeholder="field.placeholder || `请输入${field.label}`"
                :disabled="isFieldDisabled(field)"
                @update:model-value="updateField(field.fieldKey, $event)"
              />
            </template>

            <div
              v-if="needsDynamicSource(field) && !optionsFor(field).length && !isFieldDisabled(field)"
              class="field-tip"
            >
              当前数据源暂无可选项
            </div>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import request from '@/utils/request'
import RichTableField from '@/components/workflow/RichTableField.vue'
import { normalizeRichTableValue, type RichTableTemplate } from '@/utils/richTable'

type OptionItem = {
  itemValue?: string
  itemLabel?: string
  value?: string | number
  label?: string
}

type SchemaField = {
  fieldKey: string
  label: string
  controlType: string
  required?: boolean
  formVisible?: boolean
  tableVisible?: boolean
  placeholder?: string
  defaultValue?: unknown
  options?: OptionItem[]
  sort?: number
  span?: number
  dataSourceType?: string
  dataSourceCode?: string
  templateConfig?: Partial<RichTableTemplate> | Record<string, unknown>
}

type TableLayoutItem = {
  fieldKey: string
  title?: string
  width?: number
  visible?: boolean
  sort?: number
  align?: string
  fixed?: string
  wrapAfter?: boolean
}

type LookupUser = {
  id: number | string
  name?: string
  displayName?: string
  deptName?: string
}

type LookupDept = {
  id: number | string
  name: string
  children?: LookupDept[]
}

type FieldAccess = {
  visible?: boolean
  editable?: boolean
}

const props = withDefaults(defineProps<{
  fields: SchemaField[]
  modelValue: Record<string, unknown>
  mode?: 'form' | 'table'
  layout?: TableLayoutItem[]
  users?: LookupUser[]
  depts?: LookupDept[]
  fieldAccessMap?: Record<string, FieldAccess>
  disabled?: boolean
}>(), {
  mode: 'form',
  layout: () => [],
  users: () => [],
  depts: () => [],
  fieldAccessMap: () => ({}),
  disabled: false
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: Record<string, unknown>): void
}>()

const sourceMap = ref<Record<string, Array<{ value: string | number; label: string }>>>({})

const sortedFields = computed(() =>
  [...(props.fields || [])].sort((left, right) => Number(left.sort || 0) - Number(right.sort || 0))
)

const fieldAccessOf = (fieldKey: string) => props.fieldAccessMap?.[fieldKey] || {}

const isFieldVisible = (field: SchemaField, mode: 'form' | 'table') => {
  const access = fieldAccessOf(field.fieldKey)
  if (access.visible === false) {
    return false
  }
  return mode === 'table' ? field.tableVisible !== false : field.formVisible !== false
}

const isFieldDisabled = (field: SchemaField) => {
  const access = fieldAccessOf(field.fieldKey)
  return props.disabled || access.editable === false
}

const formFields = computed(() => sortedFields.value.filter(field => isFieldVisible(field, 'form')))
const tableFields = computed(() => sortedFields.value.filter(field => isFieldVisible(field, 'table')))
const viewMode = computed(() => props.mode)
const tableColumns = computed(() => {
  const fieldMap = new Map(tableFields.value.map(field => [field.fieldKey, field]))
  const columns: Array<{ field: SchemaField; layout: TableLayoutItem }> = []
  const usedKeys = new Set<string>()

  ;[...(props.layout || [])]
    .sort((left, right) => Number(left.sort || 0) - Number(right.sort || 0))
    .forEach(item => {
      const field = fieldMap.get(item.fieldKey)
      if (!field || item.visible === false || usedKeys.has(item.fieldKey)) {
        return
      }
      usedKeys.add(item.fieldKey)
      columns.push({
        field,
        layout: {
          fieldKey: item.fieldKey,
          title: item.title || '',
          width: Number(item.width || 180),
          visible: item.visible !== false,
          sort: item.sort || columns.length + 1,
          align: (item.align || 'LEFT').toUpperCase(),
          fixed: (item.fixed || 'NONE').toUpperCase(),
          wrapAfter: item.wrapAfter === true
        }
      })
    })

  tableFields.value.forEach(field => {
    if (usedKeys.has(field.fieldKey)) {
      return
    }
    columns.push({
      field,
      layout: {
        fieldKey: field.fieldKey,
        title: '',
        width: 180,
        visible: true,
        sort: columns.length + 1,
        align: 'LEFT',
        fixed: 'NONE',
        wrapAfter: false
      }
    })
  })

  return columns
})
const tableRows = computed(() => {
  const rows: Array<Array<{ field: SchemaField; layout: TableLayoutItem }>> = []
  let currentRow: Array<{ field: SchemaField; layout: TableLayoutItem }> = []

  tableColumns.value.forEach(column => {
    currentRow.push(column)
    if (column.layout.wrapAfter === true) {
      rows.push(currentRow)
      currentRow = []
    }
  })

  if (currentRow.length) {
    rows.push(currentRow)
  }

  return rows
})

const sourceCodes = computed(() => {
  const codes = sortedFields.value
    .map(field => field.dataSourceType === 'BIZ' ? field.dataSourceCode : '')
    .filter((code): code is string => Boolean(code))
  return Array.from(new Set(codes))
})

const flatDeptOptions = computed(() => {
  const result: Array<{ value: string | number; label: string }> = []
  const walk = (nodes: LookupDept[], prefix = '') => {
    nodes.forEach(node => {
      const label = prefix ? `${prefix} / ${node.name}` : node.name
      result.push({ value: node.id, label })
      if (node.children?.length) {
        walk(node.children, label)
      }
    })
  }
  walk(props.depts || [])
  return result
})

const userOptions = computed(() =>
  (props.users || []).map(user => ({
    value: user.id,
    label: user.deptName ? `${user.displayName || user.name || user.id} / ${user.deptName}` : String(user.displayName || user.name || user.id)
  }))
)

const loadDynamicSources = async () => {
  if (!sourceCodes.value.length) {
    sourceMap.value = {}
    return
  }
  try {
    const res = await request.get('/api/forms/data-sources', {
      params: { codes: sourceCodes.value.join(',') }
    })
    sourceMap.value = res?.data?.data?.sources || {}
  } catch {
    sourceMap.value = {}
  }
}

const needsDynamicSource = (field: SchemaField) => field.dataSourceType === 'BIZ' && !!field.dataSourceCode

const normalizeSpan = (span?: number) => {
  const value = Number(span || 12)
  if (value <= 0) {
    return 12
  }
  return value > 24 ? 24 : value
}

const valueOf = (field: SchemaField) => {
  const value = props.modelValue?.[field.fieldKey]
  if (field.controlType === 'RICH_TABLE') {
    return normalizeRichTableValue(field.templateConfig as Partial<RichTableTemplate>, value as Partial<RichTableTemplate>)
  }
  return value === undefined || value === null || value === ''
    ? field.defaultValue ?? defaultByType(field.controlType)
    : value
}

const richTableValueOf = (field: SchemaField) =>
  normalizeRichTableValue(field.templateConfig as Partial<RichTableTemplate>, props.modelValue?.[field.fieldKey] as Partial<RichTableTemplate>)

const numberValueOf = (field: SchemaField) => {
  const value = valueOf(field)
  return value === '' || value === null || value === undefined ? undefined : Number(value)
}

const arrayValueOf = (field: SchemaField) => {
  const value = valueOf(field)
  return Array.isArray(value) ? value : []
}

const defaultByType = (controlType: string) => {
  if (controlType === 'MULTI_SELECT' || controlType === 'CHECKBOX') {
    return []
  }
  if (controlType === 'SWITCH') {
    return false
  }
  return ''
}

const optionsFor = (field: SchemaField) => {
  if (field.controlType === 'USER') {
    return userOptions.value
  }
  if (field.controlType === 'DEPT') {
    return flatDeptOptions.value
  }
  if (needsDynamicSource(field)) {
    return sourceMap.value[field.dataSourceCode || ''] || []
  }
  return (field.options || []).map(option => ({
    value: option.itemValue ?? option.value ?? '',
    label: option.itemLabel ?? option.label ?? option.itemValue ?? option.value ?? ''
  }))
}

const updateField = (fieldKey: string, value: unknown) => {
  emit('update:modelValue', {
    ...(props.modelValue || {}),
    [fieldKey]: value
  })
}

const columnAlign = (align?: string) => {
  const value = (align || 'LEFT').toUpperCase()
  if (value === 'CENTER') {
    return 'center'
  }
  if (value === 'RIGHT') {
    return 'right'
  }
  return 'left'
}

const rowGridStyle = (row: Array<{ field: SchemaField; layout: TableLayoutItem }>) => ({
  gridTemplateColumns: row.map(column => `minmax(160px, ${Math.max(Number(column.layout.width || 180), 160)}px)`).join(' ')
})

const cellTextStyle = (align?: string) => ({
  textAlign: columnAlign(align) as 'left' | 'center' | 'right'
})

onMounted(loadDynamicSources)

watch(sourceCodes, loadDynamicSources, { deep: true })
</script>

<style scoped>
.preview-table {
  display: flex;
  flex-direction: column;
  gap: 16px;
  width: 100%;
}

.table-layout-row {
  border: 1px solid #e6ebf3;
  border-radius: 16px;
  overflow: auto hidden;
  background: #fff;
}

.table-layout-head,
.table-layout-body {
  display: grid;
  min-width: 100%;
}

.table-layout-head {
  background: #f7f9fc;
}

.table-layout-head-cell,
.table-layout-body-cell {
  min-width: 0;
  padding: 14px 12px;
  border-right: 1px solid #e6ebf3;
}

.table-layout-head-cell:last-child,
.table-layout-body-cell:last-child {
  border-right: none;
}

.table-layout-head-cell {
  font-weight: 600;
  color: #66758a;
  border-bottom: 1px solid #e6ebf3;
}

.table-layout-head-label {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.required-mark {
  color: var(--el-color-danger);
  font-weight: 700;
}

.table-layout-body-cell {
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-height: 96px;
}

.table-layout-body-cell :deep(.el-date-editor),
.table-layout-body-cell :deep(.el-date-editor.el-input),
.table-layout-body-cell :deep(.el-date-editor.el-input__wrapper) {
  width: 100%;
}

.table-layout-body-cell :deep(.el-date-editor .el-input__wrapper) {
  width: 100%;
}

.renderer-form {
  width: 100%;
}

.full-width {
  width: 100%;
}

.field-tip {
  margin-top: 8px;
  font-size: 12px;
  color: #8a95a6;
}
</style>
