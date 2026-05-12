<template>
  <div class="layout-designer">
    <section class="panel-card">
      <div class="panel-head">
        <strong>字段面板</strong>
        <span>拖拽字段到中间画布，或点击直接加入表格布局</span>
      </div>
      <div class="palette-list">
        <button
          v-for="field in paletteFields"
          :key="field.fieldKey"
          type="button"
          class="palette-item"
          draggable="true"
          @dragstart="startPaletteDrag(field.fieldKey)"
          @click="handlePaletteClick(field.fieldKey)"
        >
          <div class="palette-copy">
            <strong>{{ field.label }}</strong>
            <span>{{ field.fieldKey }}</span>
          </div>
          <el-tag size="small" :type="isInLayout(field.fieldKey) ? 'success' : 'info'" effect="plain">
            {{ isInLayout(field.fieldKey) ? '已加入' : '可加入' }}
          </el-tag>
        </button>
      </div>
    </section>

    <section class="panel-card canvas-card" @dragover.prevent @drop="dropOnCanvas">
      <div class="panel-head">
        <strong>表格画布</strong>
        <div class="head-actions">
          <el-button link type="primary" @click="resetToDefault">重置默认布局</el-button>
          <el-button link type="primary" @click="showAllColumns">全部显示</el-button>
        </div>
      </div>

      <el-empty v-if="!sortedLayout.length" description="将左侧字段拖到这里开始设计表格布局" :image-size="88" />

      <div v-else class="canvas-list">
        <article
          v-for="(item, index) in sortedLayout"
          :key="item.fieldKey"
          class="canvas-item"
          :class="{ active: currentFieldKey === item.fieldKey, muted: item.visible === false }"
          draggable="true"
          @dragstart="startLayoutDrag(item.fieldKey)"
          @dragover.prevent
          @drop="dropOnItem(index)"
          @click="currentFieldKey = item.fieldKey"
        >
          <div class="canvas-item-head">
            <div>
              <strong>{{ item.title || fieldLabel(item.fieldKey) }}</strong>
              <p>{{ item.fieldKey }} · {{ fieldType(item.fieldKey) }}</p>
            </div>
            <el-tag size="small" effect="plain">{{ item.visible === false ? '隐藏' : '显示' }}</el-tag>
          </div>

          <div class="canvas-meta">
            <span>宽度 {{ item.width || 180 }} px</span>
            <span>{{ alignLabel(item.align) }}</span>
            <span>{{ fixedLabel(item.fixed) }}</span>
            <span>{{ item.wrapAfter ? '本列后换行' : '连续排列' }}</span>
          </div>

          <div class="canvas-slider">
            <span>列宽</span>
            <el-slider
              :model-value="item.width || 180"
              :min="120"
              :max="480"
              :step="20"
              @update:model-value="patchLayout(item.fieldKey, { width: Number($event || 180) })"
            />
          </div>

          <div class="canvas-actions">
            <el-switch
              :model-value="item.visible !== false"
              inline-prompt
              active-text="显"
              inactive-text="隐"
              @update:model-value="patchLayout(item.fieldKey, { visible: $event })"
            />
            <div class="action-links">
              <el-button link type="primary" @click.stop="patchLayout(item.fieldKey, { wrapAfter: item.wrapAfter !== true })">
                {{ item.wrapAfter ? '取消换行' : '设置换行' }}
              </el-button>
              <el-button link type="primary" @click.stop="moveItem(index, -1)">左移</el-button>
              <el-button link type="primary" @click.stop="moveItem(index, 1)">右移</el-button>
              <el-button link type="danger" @click.stop="removeItem(item.fieldKey)">移出</el-button>
            </div>
          </div>
        </article>
      </div>
    </section>

    <section class="panel-card">
      <div class="panel-head">
        <strong>列属性</strong>
        <span>{{ currentItem ? '配置当前选中列的标题、宽度和定位' : '请选择一个列卡片' }}</span>
      </div>

      <el-empty v-if="!currentItem" description="请选择画布中的列" :image-size="72" />

      <el-form v-else label-position="top" class="property-form">
        <el-form-item label="绑定字段">
          <el-input :model-value="`${fieldLabel(currentItem.fieldKey)} (${currentItem.fieldKey})`" disabled />
        </el-form-item>
        <el-form-item label="列标题">
          <el-input
            :model-value="currentItem.title || ''"
            maxlength="100"
            placeholder="留空则使用字段标题"
            @update:model-value="patchLayout(currentItem.fieldKey, { title: $event })"
          />
        </el-form-item>
        <el-form-item label="列宽">
          <el-input-number
            :model-value="currentItem.width || 180"
            :min="120"
            :max="480"
            :step="20"
            class="full-width"
            @update:model-value="patchLayout(currentItem.fieldKey, { width: Number($event || 180) })"
          />
        </el-form-item>
        <el-form-item label="对齐方式">
          <el-radio-group
            :model-value="(currentItem.align || 'LEFT').toUpperCase()"
            @update:model-value="patchLayout(currentItem.fieldKey, { align: String($event || 'LEFT') })"
          >
            <el-radio-button value="LEFT">左对齐</el-radio-button>
            <el-radio-button value="CENTER">居中</el-radio-button>
            <el-radio-button value="RIGHT">右对齐</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="固定位置">
          <el-radio-group
            :model-value="(currentItem.fixed || 'NONE').toUpperCase()"
            @update:model-value="patchLayout(currentItem.fieldKey, { fixed: String($event || 'NONE') })"
          >
            <el-radio-button value="NONE">不固定</el-radio-button>
            <el-radio-button value="LEFT">固定左侧</el-radio-button>
            <el-radio-button value="RIGHT">固定右侧</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="显示状态">
          <el-switch
            :model-value="currentItem.visible !== false"
            active-text="显示"
            inactive-text="隐藏"
            @update:model-value="patchLayout(currentItem.fieldKey, { visible: $event })"
          />
        </el-form-item>
        <el-form-item label="换行控制">
          <el-switch
            :model-value="currentItem.wrapAfter === true"
            active-text="本列后换行"
            inactive-text="连续排列"
            @update:model-value="patchLayout(currentItem.fieldKey, { wrapAfter: $event })"
          />
        </el-form-item>
      </el-form>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'

type SchemaField = {
  fieldKey: string
  label: string
  controlType: string
  tableVisible?: boolean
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

const props = defineProps<{
  fields: SchemaField[]
  modelValue: TableLayoutItem[]
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: TableLayoutItem[]): void
}>()

const currentFieldKey = ref('')
const dragState = ref<{ type: 'palette' | 'layout' | ''; fieldKey: string }>({ type: '', fieldKey: '' })

const paletteFields = computed(() => props.fields || [])
const fieldMap = computed(() => new Map((props.fields || []).map(field => [field.fieldKey, field])))
const sortedLayout = computed(() =>
  [...(props.modelValue || [])].sort((left, right) => Number(left.sort || 0) - Number(right.sort || 0))
)
const currentItem = computed(() => sortedLayout.value.find(item => item.fieldKey === currentFieldKey.value) || null)

const defaultItem = (fieldKey: string, sort: number): TableLayoutItem => ({
  fieldKey,
  title: '',
  width: 180,
  visible: true,
  sort,
  align: 'LEFT',
  fixed: 'NONE',
  wrapAfter: false
})

const emitLayout = (list: TableLayoutItem[]) => {
  emit('update:modelValue', list.map((item, index) => ({
    ...item,
    width: Number(item.width || 180),
    visible: item.visible !== false,
    sort: index + 1,
    align: (item.align || 'LEFT').toUpperCase(),
    fixed: (item.fixed || 'NONE').toUpperCase(),
    wrapAfter: item.wrapAfter === true
  })))
}

const isInLayout = (fieldKey: string) => sortedLayout.value.some(item => item.fieldKey === fieldKey)

const fieldLabel = (fieldKey: string) => fieldMap.value.get(fieldKey)?.label || fieldKey
const fieldType = (fieldKey: string) => fieldMap.value.get(fieldKey)?.controlType || 'INPUT'

const handlePaletteClick = (fieldKey: string) => {
  if (isInLayout(fieldKey)) {
    currentFieldKey.value = fieldKey
    return
  }
  emitLayout([...sortedLayout.value, defaultItem(fieldKey, sortedLayout.value.length + 1)])
  currentFieldKey.value = fieldKey
}

const patchLayout = (fieldKey: string, payload: Partial<TableLayoutItem>) => {
  emitLayout(sortedLayout.value.map(item => item.fieldKey === fieldKey ? { ...item, ...payload } : item))
}

const startPaletteDrag = (fieldKey: string) => {
  dragState.value = { type: 'palette', fieldKey }
}

const startLayoutDrag = (fieldKey: string) => {
  dragState.value = { type: 'layout', fieldKey }
}

const dropOnCanvas = () => {
  if (dragState.value.type === 'palette' && dragState.value.fieldKey) {
    handlePaletteClick(dragState.value.fieldKey)
  }
  dragState.value = { type: '', fieldKey: '' }
}

const dropOnItem = (index: number) => {
  if (dragState.value.type === 'palette' && dragState.value.fieldKey) {
    if (!isInLayout(dragState.value.fieldKey)) {
      const next = [...sortedLayout.value]
      next.splice(index, 0, defaultItem(dragState.value.fieldKey, index + 1))
      emitLayout(next)
      currentFieldKey.value = dragState.value.fieldKey
    } else {
      currentFieldKey.value = dragState.value.fieldKey
    }
  }
  if (dragState.value.type === 'layout' && dragState.value.fieldKey) {
    const fromIndex = sortedLayout.value.findIndex(item => item.fieldKey === dragState.value.fieldKey)
    if (fromIndex !== -1 && fromIndex !== index) {
      const next = [...sortedLayout.value]
      const [moved] = next.splice(fromIndex, 1)
      next.splice(index, 0, moved)
      emitLayout(next)
      currentFieldKey.value = moved.fieldKey
    }
  }
  dragState.value = { type: '', fieldKey: '' }
}

const moveItem = (index: number, offset: number) => {
  const nextIndex = index + offset
  if (nextIndex < 0 || nextIndex >= sortedLayout.value.length) {
    return
  }
  const next = [...sortedLayout.value]
  const [moved] = next.splice(index, 1)
  next.splice(nextIndex, 0, moved)
  emitLayout(next)
  currentFieldKey.value = moved.fieldKey
}

const removeItem = (fieldKey: string) => {
  emitLayout(sortedLayout.value.filter(item => item.fieldKey !== fieldKey))
  if (currentFieldKey.value === fieldKey) {
    currentFieldKey.value = sortedLayout.value.find(item => item.fieldKey !== fieldKey)?.fieldKey || ''
  }
}

const resetToDefault = () => {
  const next = (props.fields || [])
    .filter(field => field.tableVisible !== false)
    .map((field, index) => defaultItem(field.fieldKey, index + 1))
  emitLayout(next)
  currentFieldKey.value = next[0]?.fieldKey || ''
}

const showAllColumns = () => {
  emitLayout(sortedLayout.value.map(item => ({ ...item, visible: true })))
}

const alignLabel = (align?: string) => {
  const value = (align || 'LEFT').toUpperCase()
  if (value === 'CENTER') {
    return '居中'
  }
  if (value === 'RIGHT') {
    return '右对齐'
  }
  return '左对齐'
}

const fixedLabel = (fixed?: string) => {
  const value = (fixed || 'NONE').toUpperCase()
  if (value === 'LEFT') {
    return '固定左侧'
  }
  if (value === 'RIGHT') {
    return '固定右侧'
  }
  return '不固定'
}

watch(
  sortedLayout,
  value => {
    if (!value.length) {
      currentFieldKey.value = ''
      return
    }
    if (!value.some(item => item.fieldKey === currentFieldKey.value)) {
      currentFieldKey.value = value[0].fieldKey
    }
  },
  { immediate: true, deep: true }
)
</script>

<style scoped>
.layout-designer {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr) 320px;
  gap: 16px;
}

.panel-card {
  min-height: 420px;
  padding: 18px;
  border: 1px solid #d8e2ef;
  border-radius: 18px;
  background: linear-gradient(180deg, #ffffff, #f7fafc);
}

.panel-head,
.head-actions,
.canvas-item-head,
.canvas-actions,
.action-links {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.panel-head {
  margin-bottom: 14px;
}

.panel-head span,
.palette-copy span,
.canvas-item-head p,
.canvas-meta,
.canvas-slider span {
  color: #738195;
}

.palette-list,
.canvas-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.palette-item,
.canvas-item {
  width: 100%;
  padding: 14px;
  border-radius: 16px;
  border: 1px solid #d8e2ef;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: all 0.2s ease;
}

.palette-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.palette-item:hover,
.canvas-item:hover,
.canvas-item.active {
  border-color: #2f7cff;
  box-shadow: 0 12px 28px rgba(47, 124, 255, 0.12);
}

.palette-copy,
.canvas-item-head > div {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.canvas-card {
  background:
    linear-gradient(180deg, rgba(47, 124, 255, 0.04), rgba(47, 124, 255, 0)),
    linear-gradient(180deg, #ffffff, #f8fbff);
}

.canvas-item {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.canvas-item.muted {
  opacity: 0.72;
}

.canvas-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 12px;
}

.canvas-slider :deep(.el-slider) {
  margin-left: 0;
  margin-right: 0;
}

.full-width {
  width: 100%;
}

@media (max-width: 1280px) {
  .layout-designer {
    grid-template-columns: 1fr;
  }
}
</style>
