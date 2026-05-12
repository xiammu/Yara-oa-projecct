import { ElMessage } from 'element-plus'
import { hasRichTableContent, normalizeRichTableTemplate } from '@/utils/richTable'

type DynamicField = {
  fieldKey: string
  label: string
  controlType: string
  required?: boolean
  formVisible?: boolean
  tableVisible?: boolean
  templateConfig?: Record<string, unknown>
}

type ValidateResult = {
  valid: boolean
  fieldKey?: string
  message?: string
}

const isArrayControl = (controlType: string) => ['MULTI_SELECT', 'CHECKBOX'].includes(controlType)

const isChoiceControl = (controlType: string) =>
  ['SELECT', 'MULTI_SELECT', 'RADIO', 'CHECKBOX', 'USER', 'DEPT', 'DATE', 'DATETIME'].includes(controlType)

const isNumberControl = (controlType: string) => ['NUMBER', 'AMOUNT'].includes(controlType)

const actionText = (controlType: string) => {
  if (isChoiceControl(controlType)) {
    return '请选择'
  }
  if (controlType === 'SWITCH') {
    return '请确认'
  }
  return '请填写'
}

const isEmptyValue = (field: DynamicField, value: unknown) => {
  if (field.controlType === 'RICH_TABLE') {
    return !hasRichTableContent((value || field.templateConfig) as any)
  }
  if (field.controlType === 'SWITCH') {
    return value === null || value === undefined
  }
  if (isArrayControl(field.controlType)) {
    return !Array.isArray(value) || value.length === 0
  }
  if (isNumberControl(field.controlType)) {
    return value === null || value === undefined || value === ''
  }
  return value === null || value === undefined || String(value).trim() === ''
}

const isInvalidValue = (field: DynamicField, value: unknown) => {
  if (!field.required && (value === null || value === undefined || value === '')) {
    return false
  }
  if (field.controlType === 'RICH_TABLE') {
    const normalized = normalizeRichTableTemplate((value || field.templateConfig) as any)
    return !normalized.cells.length || normalized.rowCount <= 0 || normalized.colCount <= 0
  }
  if (isArrayControl(field.controlType) && value !== undefined && value !== null && !Array.isArray(value)) {
    return true
  }
  if (isNumberControl(field.controlType) && value !== null && value !== undefined && value !== '' && Number.isNaN(Number(value))) {
    return true
  }
  return false
}

export const validateDynamicForm = (
  fields: DynamicField[] = [],
  data: Record<string, unknown> = {},
  mode: 'form' | 'table' = 'form'
): ValidateResult => {
  const visibleFields = fields.filter(field => {
    if (mode === 'table') {
      return field.tableVisible !== false
    }
    return field.formVisible !== false
  })

  for (const field of visibleFields) {
    const value = data?.[field.fieldKey]
    if (field.required && isEmptyValue(field, value)) {
      return {
        valid: false,
        fieldKey: field.fieldKey,
        message: `${actionText(field.controlType)}“${field.label}”`
      }
    }
    if (isInvalidValue(field, value)) {
      return {
        valid: false,
        fieldKey: field.fieldKey,
        message: `请正确填写“${field.label}”`
      }
    }
  }

  return { valid: true }
}

export const ensureDynamicFormValid = (
  fields: DynamicField[] = [],
  data: Record<string, unknown> = {},
  mode: 'form' | 'table' = 'form'
) => {
  const result = validateDynamicForm(fields, data, mode)
  if (!result.valid) {
    ElMessage.error(result.message || '请完善表单信息')
  }
  return result.valid
}
