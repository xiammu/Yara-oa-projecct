import type { FormInstance } from 'element-plus'
import { ElMessage } from 'element-plus'

type ValidateErrorItem = {
  message?: string
}

type ValidateFields = Record<string, ValidateErrorItem[]>

const firstInvalidResult = (error: unknown) => {
  const fields = ((error as { fields?: ValidateFields })?.fields || error || {}) as ValidateFields
  const field = Object.keys(fields)[0]
  const message = field ? fields[field]?.[0]?.message : ''
  return { field, message }
}

export const validateElForm = async (formRef?: FormInstance, fallbackMessage = '请完善表单信息') => {
  if (!formRef) {
    return true
  }
  try {
    await formRef.validate()
    return true
  } catch (error) {
    const { field, message } = firstInvalidResult(error)
    if (field) {
      formRef.scrollToField?.(field)
    }
    ElMessage.error(message || fallbackMessage)
    return false
  }
}
