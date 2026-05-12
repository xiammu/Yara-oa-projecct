<template>
  <div class="rich-table-template-editor" @mouseup="finishSelection" @mouseleave="finishSelection">
    <section class="template-toolbar">
      <div class="toolbar-copy">
        <h4>富文本表格模板</h4>
        <p>支持表头样式、合并单元格和多行文本，适合安全检查单、巡检记录等复杂表格。</p>
      </div>
      <div class="toolbar-actions">
        <el-tag effect="plain">行 {{ template.rowCount }}</el-tag>
        <el-tag effect="plain">列 {{ template.colCount }}</el-tag>
        <el-button @click="appendRow">新增行</el-button>
        <el-button @click="appendColumn">新增列</el-button>
        <el-button type="primary" plain :disabled="!selection || !canMerge" @click="mergeSelectionAction">合并单元格</el-button>
        <el-button plain :disabled="!selectedCell || !canSplit" @click="splitSelectionAction">拆分单元格</el-button>
        <el-button @click="resetTemplateAction">重置模板</el-button>
      </div>
    </section>

    <div class="template-workspace">
      <section class="template-canvas">
        <div class="canvas-tip">
          拖拽框选单元格后可合并，单击可编辑属性；第一行默认作为表头。
        </div>
        <div class="canvas-shell">
          <table class="canvas-grid">
            <tbody>
              <tr v-for="(row, rowIndex) in rows" :key="`row-${rowIndex}`">
                <component
                  :is="cell.anchor.header ? 'th' : 'td'"
                  v-for="cell in row"
                  v-if="cell.isAnchor"
                  :key="cell.anchor.id"
                  :rowspan="cell.anchor.rowspan"
                  :colspan="cell.anchor.colspan"
                  class="canvas-cell"
                  :class="{
                    selected: isSelected(cell.anchor),
                    merged: cell.anchor.rowspan > 1 || cell.anchor.colspan > 1
                  }"
                  :style="cellStyle(cell.anchor)"
                  @mousedown.prevent="startSelection(cell.anchor)"
                  @mouseenter="extendSelection(cell.anchor)"
                  @click.stop="selectCell(cell.anchor)"
                >
                  <div class="cell-inner">
                    <div class="cell-label">{{ cell.anchor.row }},{{ cell.anchor.col }}</div>
                    <div class="cell-text">{{ cell.anchor.text || cell.anchor.placeholder || '空白单元格' }}</div>
                  </div>
                </component>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <aside class="template-inspector">
        <el-empty v-if="!selectedCell" description="点击左侧单元格后可编辑属性" :image-size="72" />
        <el-form v-else label-position="top" class="inspector-form">
          <el-form-item label="选中单元格">
            <el-input :model-value="`${selectedCell.row} 行 ${selectedCell.col} 列`" disabled />
          </el-form-item>
          <el-form-item label="内容">
            <el-input
              :model-value="selectedCell.text"
              type="textarea"
              :rows="4"
              placeholder="请输入单元格内容"
              @update:model-value="patchSelected({ text: String($event || '') })"
            />
          </el-form-item>
          <el-form-item label="占位提示">
            <el-input
              :model-value="selectedCell.placeholder || ''"
              placeholder="未填写时展示"
              @update:model-value="patchSelected({ placeholder: String($event || '') })"
            />
          </el-form-item>
          <el-form-item label="文字对齐">
            <el-radio-group
              :model-value="selectedCell.align || 'left'"
              @update:model-value="patchSelected({ align: String($event || 'left') as any })"
            >
              <el-radio-button value="left">左对齐</el-radio-button>
              <el-radio-button value="center">居中</el-radio-button>
              <el-radio-button value="right">右对齐</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="垂直对齐">
            <el-radio-group
              :model-value="selectedCell.verticalAlign || 'top'"
              @update:model-value="patchSelected({ verticalAlign: String($event || 'top') as any })"
            >
              <el-radio-button value="top">顶端</el-radio-button>
              <el-radio-button value="middle">居中</el-radio-button>
              <el-radio-button value="bottom">底部</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="边框样式">
            <el-select
              :model-value="selectedCell.borderStyle || 'solid'"
              class="full-width"
              @update:model-value="patchSelected({ borderStyle: String($event || 'solid') as any })"
            >
              <el-option label="实线" value="solid" />
              <el-option label="虚线" value="dashed" />
              <el-option label="点线" value="dotted" />
              <el-option label="无边框" value="none" />
            </el-select>
          </el-form-item>
          <div class="color-grid">
            <el-form-item label="背景色">
              <el-color-picker
                :model-value="selectedCell.backgroundColor || '#ffffff'"
                @update:model-value="patchSelected({ backgroundColor: String($event || '#ffffff') })"
              />
            </el-form-item>
            <el-form-item label="文字色">
              <el-color-picker
                :model-value="selectedCell.color || '#1f2937'"
                @update:model-value="patchSelected({ color: String($event || '#1f2937') })"
              />
            </el-form-item>
            <el-form-item label="边框色">
              <el-color-picker
                :model-value="selectedCell.borderColor || '#d6dde8'"
                @update:model-value="patchSelected({ borderColor: String($event || '#d6dde8') })"
              />
            </el-form-item>
          </div>
          <el-form-item label="最小高度">
            <el-input-number
              :model-value="selectedCell.minHeight || 64"
              :min="32"
              :max="220"
              class="full-width"
              @update:model-value="patchSelected({ minHeight: Number($event || 64) })"
            />
          </el-form-item>
          <el-form-item label="字体大小">
            <el-input-number
              :model-value="selectedCell.fontSize || 14"
              :min="12"
              :max="28"
              class="full-width"
              @update:model-value="patchSelected({ fontSize: Number($event || 14) })"
            />
          </el-form-item>
          <el-form-item label="属性开关">
            <div class="switch-group">
              <el-switch
                :model-value="selectedCell.header === true"
                active-text="表头"
                @update:model-value="patchSelected({ header: $event === true })"
              />
              <el-switch
                :model-value="selectedCell.bold === true"
                active-text="加粗"
                @update:model-value="patchSelected({ bold: $event === true })"
              />
              <el-switch
                :model-value="selectedCell.readOnly === true"
                active-text="只读"
                @update:model-value="patchSelected({ readOnly: $event === true })"
              />
            </div>
          </el-form-item>
          <div class="inspector-hint">
            合并区域会继承左上角单元格样式；拆分后保留左上角内容。
          </div>
        </el-form>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import {
  appendRichTableColumn,
  appendRichTableRow,
  buildRichTableGrid,
  mergeRichTableSelection,
  normalizeRichTableSelection,
  normalizeRichTableTemplate,
  patchRichTableCell,
  resetRichTableTemplate,
  splitRichTableCell,
  type RichTableCell,
  type RichTableSelection,
  type RichTableTemplate
} from '@/utils/richTable'

const props = defineProps<{
  modelValue?: Partial<RichTableTemplate> | Record<string, unknown> | null
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: RichTableTemplate): void
}>()

const selection = ref<RichTableSelection | null>(null)
const selectedAnchor = ref<{ row: number; col: number } | null>(null)
const dragSelecting = ref(false)

const template = computed(() => normalizeRichTableTemplate(props.modelValue as Partial<RichTableTemplate>))
const rows = computed(() => buildRichTableGrid(template.value).grid)
const selectedCell = computed(() => {
  if (!selectedAnchor.value) {
    return null
  }
  return template.value.cells.find(cell => cell.row === selectedAnchor.value?.row && cell.col === selectedAnchor.value?.col) || null
})
const canMerge = computed(() => {
  if (!selection.value) {
    return false
  }
  const area = (selection.value.endRow - selection.value.startRow + 1) * (selection.value.endCol - selection.value.startCol + 1)
  return area > 1
})
const canSplit = computed(() => Boolean(selectedCell.value && (selectedCell.value.rowspan > 1 || selectedCell.value.colspan > 1)))

const updateTemplate = (value: RichTableTemplate) => {
  emit('update:modelValue', normalizeRichTableTemplate(value))
}

const selectCell = (cell: RichTableCell) => {
  selectedAnchor.value = { row: cell.row, col: cell.col }
  selection.value = normalizeRichTableSelection(cell.row, cell.col, cell.row, cell.col)
}

const startSelection = (cell: RichTableCell) => {
  dragSelecting.value = true
  selectCell(cell)
}

const extendSelection = (cell: RichTableCell) => {
  if (!dragSelecting.value || !selectedAnchor.value) {
    return
  }
  selection.value = normalizeRichTableSelection(
    selectedAnchor.value.row,
    selectedAnchor.value.col,
    cell.row,
    cell.col
  )
}

const finishSelection = () => {
  dragSelecting.value = false
}

const isSelected = (cell: RichTableCell) =>
  Boolean(selection.value) &&
  cell.row >= selection.value!.startRow &&
  cell.row <= selection.value!.endRow &&
  cell.col >= selection.value!.startCol &&
  cell.col <= selection.value!.endCol

const patchSelected = (payload: Partial<RichTableCell>) => {
  if (!selectedCell.value) {
    return
  }
  updateTemplate(patchRichTableCell(template.value, selectedCell.value.row, selectedCell.value.col, payload))
}

const appendRow = () => {
  updateTemplate(appendRichTableRow(template.value))
}

const appendColumn = () => {
  updateTemplate(appendRichTableColumn(template.value))
}

const mergeSelectionAction = () => {
  if (!selection.value) {
    return
  }
  const next = mergeRichTableSelection(template.value, selection.value)
  updateTemplate(next)
  const anchor = next.cells.find(cell => cell.row === selection.value?.startRow && cell.col === selection.value?.startCol)
  if (anchor) {
    selectCell(anchor)
  }
}

const splitSelectionAction = () => {
  if (!selectedCell.value) {
    return
  }
  const next = splitRichTableCell(template.value, selectedCell.value.row, selectedCell.value.col)
  updateTemplate(next)
  const anchor = next.cells.find(cell => cell.row === selectedCell.value?.row && cell.col === selectedCell.value?.col)
  if (anchor) {
    selectCell(anchor)
  }
}

const resetTemplateAction = () => {
  const next = resetRichTableTemplate()
  updateTemplate(next)
  const firstCell = next.cells[0]
  if (firstCell) {
    selectCell(firstCell)
  }
}

const cellStyle = (cell: RichTableCell) => ({
  textAlign: cell.align || 'left',
  verticalAlign: cell.verticalAlign || 'top',
  backgroundColor: cell.backgroundColor || '#ffffff',
  color: cell.color || '#1f2937',
  borderStyle: cell.borderStyle || 'solid',
  borderColor: cell.borderColor || '#d6dde8',
  fontWeight: cell.bold ? 600 : 400,
  fontSize: `${cell.fontSize || 14}px`,
  minHeight: `${cell.minHeight || 64}px`
})

watch(
  () => template.value.cells.length,
  () => {
    if (!selectedCell.value && template.value.cells.length) {
      selectCell(template.value.cells[0])
    }
  },
  { immediate: true }
)
</script>

<style scoped>
.rich-table-template-editor {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 640px;
}

.template-toolbar {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 20px;
  border: 1px solid #dce5f2;
  border-radius: 18px;
  background: linear-gradient(135deg, #fbfdff, #f3f7fe 72%);
}

.toolbar-copy h4 {
  margin: 0 0 6px;
  font-size: 18px;
  color: #1f2937;
}

.toolbar-copy p {
  margin: 0;
  color: #6b7280;
  font-size: 13px;
}

.toolbar-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
  justify-content: flex-end;
}

.template-workspace {
  display: grid;
  grid-template-columns: minmax(0, 1.7fr) minmax(320px, 0.9fr);
  gap: 16px;
  min-height: 0;
}

.template-canvas,
.template-inspector {
  border: 1px solid #dce5f2;
  border-radius: 18px;
  background: #fff;
}

.template-canvas {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 18px;
}

.canvas-tip {
  color: #6b7280;
  font-size: 13px;
}

.canvas-shell {
  flex: 1;
  overflow: auto;
  border-radius: 16px;
  background:
    linear-gradient(135deg, rgba(56, 120, 255, 0.05), transparent 30%),
    #f8fbff;
  padding: 12px;
}

.canvas-grid {
  width: 100%;
  min-width: 720px;
  border-collapse: collapse;
  table-layout: fixed;
  background: #fff;
}

.canvas-cell {
  min-width: 100px;
  padding: 0;
  border-width: 1px;
  cursor: pointer;
  transition: box-shadow 0.18s ease, transform 0.18s ease;
}

.canvas-cell.selected {
  box-shadow: inset 0 0 0 2px rgba(59, 130, 246, 0.72);
}

.canvas-cell.merged {
  background-image: linear-gradient(135deg, rgba(59, 130, 246, 0.08), transparent 60%);
}

.cell-inner {
  min-height: inherit;
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.cell-label {
  font-size: 11px;
  color: #94a3b8;
}

.cell-text {
  white-space: pre-wrap;
  word-break: break-word;
  line-height: 1.6;
}

.template-inspector {
  padding: 18px;
}

.inspector-form {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.switch-group {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.color-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.inspector-hint {
  font-size: 12px;
  color: #7b8794;
  line-height: 1.6;
}

@media (max-width: 1280px) {
  .template-workspace {
    grid-template-columns: 1fr;
  }
}
</style>
