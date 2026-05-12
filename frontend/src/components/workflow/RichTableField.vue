<template>
  <div class="rich-table-field" :class="{ readonly: isReadonly }">
    <div v-if="summary && !hideSummary" class="rich-table-summary">
      <span>{{ summary }}</span>
    </div>

    <div class="rich-table-shell">
      <table class="rich-table-grid">
        <tbody>
          <tr v-for="(row, rowIndex) in rows" :key="`row-${rowIndex}`">
            <component
              :is="cell.header ? 'th' : 'td'"
              v-for="cell in row"
              :key="cell.id"
              :rowspan="cell.rowspan"
              :colspan="cell.colspan"
              class="rich-table-cell"
              :style="cellStyle(cell)"
            >
              <div class="rich-table-cell-wrap">
                <el-input
                  v-if="!isReadonly && !cell.readOnly"
                  :model-value="cell.text"
                  type="textarea"
                  resize="none"
                  autosize
                  :placeholder="cell.placeholder || '请输入内容'"
                  @update:model-value="updateCell(cell, String($event || ''))"
                />
                <div v-else class="rich-table-cell-text" :class="{ muted: !cell.text }">
                  {{ cell.text || cell.placeholder || (isReadonly ? '-' : '') }}
                </div>
              </div>
            </component>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import {
  buildRichTableRows,
  normalizeRichTableValue,
  patchRichTableCell,
  summarizeRichTable,
  type RichTableCell,
  type RichTableTemplate
} from '@/utils/richTable'

const props = withDefaults(defineProps<{
  modelValue?: Partial<RichTableTemplate> | Record<string, unknown> | null
  templateConfig?: Partial<RichTableTemplate> | Record<string, unknown> | null
  disabled?: boolean
  hideSummary?: boolean
}>(), {
  modelValue: () => ({}),
  templateConfig: () => ({}),
  disabled: false,
  hideSummary: false
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: RichTableTemplate): void
}>()

const normalizedValue = computed(() => normalizeRichTableValue(props.templateConfig as Partial<RichTableTemplate>, props.modelValue as Partial<RichTableTemplate>))
const rows = computed(() => buildRichTableRows(normalizedValue.value))
const isReadonly = computed(() => props.disabled)
const summary = computed(() => summarizeRichTable(normalizedValue.value))

const cellStyle = (cell: RichTableCell) => ({
  textAlign: cell.align || 'left',
  verticalAlign: cell.verticalAlign || 'top',
  borderStyle: cell.borderStyle || 'solid',
  borderColor: cell.borderColor || '#d6dde8',
  backgroundColor: cell.backgroundColor || '#ffffff',
  color: cell.color || '#1f2937',
  fontWeight: cell.bold ? 600 : 400,
  fontSize: `${cell.fontSize || 14}px`,
  minHeight: `${cell.minHeight || 64}px`
})

const updateCell = (cell: RichTableCell, text: string) => {
  emit('update:modelValue', patchRichTableCell(normalizedValue.value, cell.row, cell.col, { text }))
}
</script>

<style scoped>
.rich-table-field {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.rich-table-summary {
  display: flex;
  justify-content: flex-end;
  font-size: 12px;
  color: #7b8794;
}

.rich-table-shell {
  overflow-x: auto;
  border: 1px solid #d9e3f0;
  border-radius: 14px;
  background: #fff;
}

.rich-table-grid {
  width: 100%;
  min-width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
}

.rich-table-cell {
  min-width: 120px;
  padding: 0;
  border-width: 1px;
  border-color: #d6dde8;
  border-style: solid;
}

.rich-table-cell-wrap {
  min-height: inherit;
}

.rich-table-cell :deep(.el-textarea__inner) {
  min-height: inherit !important;
  padding: 10px 12px;
  border: none;
  border-radius: 0;
  background: transparent;
  box-shadow: none;
}

.rich-table-cell-text {
  min-height: inherit;
  padding: 10px 12px;
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
}

.rich-table-cell-text.muted {
  color: #98a2b3;
}

.readonly .rich-table-shell {
  background: #fcfdff;
}
</style>
