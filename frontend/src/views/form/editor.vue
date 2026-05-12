<template>
  <div class="form-editor-page">
    <section class="page-hero">
      <div class="hero-copy">
        <p class="hero-kicker">Form Studio</p>
        <h1>{{ pageTitle }}</h1>
        <p>统一为单画布设计工作区，左侧放控件，中间直接编排并实时预览，右侧集中配置表单、字段和表格列属性。</p>
      </div>
      <div class="hero-actions">
        <el-button @click="goBack">返回列表</el-button>
        <el-button @click="openPreview">预览</el-button>
        <el-button v-if="editor.id && hasPerm('workflow:start')" @click="openTester">测试提交</el-button>
        <el-button
          v-if="(editor.id && hasPerm('form:update')) || (!editor.id && hasPerm('form:create'))"
          type="primary"
          :loading="saving"
          @click="saveForm"
        >
          保存
        </el-button>
      </div>
    </section>

    <div class="studio-shell">
      <aside class="studio-panel toolbox-panel">
        <div class="panel-header">
          <div>
            <h3>控件库</h3>
            <p>拖拽控件到中间画布即可新增字段。</p>
          </div>
          <el-tag size="small" effect="plain">{{ lookup.controlTypes.length }} 个控件</el-tag>
        </div>

        <div class="palette-list">
          <button
            v-for="item in lookup.controlTypes"
            :key="item.value"
            type="button"
            class="palette-item"
            draggable="true"
            @dragstart="startPaletteDrag(item.value)"
            @click="appendField(item.value)"
          >
            <strong>{{ item.dragLabel || item.label }}</strong>
            <span>{{ item.value }}</span>
          </button>
        </div>
      </aside>

      <section class="studio-panel workspace-panel" @dragover.prevent @drop="dropOnCanvas">
        <div class="workspace-toolbar">
          <div>
            <h3>统一画布</h3>
            <p>字段预览、排序和布局调整都直接在同一画布完成，所见即所得。</p>
          </div>
          <div class="toolbar-actions">
            <el-tag effect="plain">{{ editor.fields.length }} 个字段</el-tag>
            <el-tag type="info" effect="plain">{{ visibleColumnCount }} 个可见列</el-tag>
            <el-radio-group v-model="canvasMode" size="small">
              <el-radio-button
                v-for="item in canvasModeOptions"
                :key="item.value"
                :value="item.value"
              >
                {{ item.label }}
              </el-radio-button>
            </el-radio-group>
          </div>
        </div>

        <section class="canvas-stage">
          <div class="section-head">
            <div>
              <h4>{{ canvasMode === 'form' ? '表单设计画布' : '表格设计画布' }}</h4>
              <p>{{ canvasMode === 'form' ? '直接在字段卡片中预览控件，拖拽或点击按钮即可排序。' : '列预览、顺序、显隐和换行控制都合并在这里处理。' }}</p>
            </div>
            <span class="mode-chip">{{ canvasMode === 'form' ? '表单模式' : '表格模式' }}</span>
          </div>

          <el-empty
            v-if="canvasMode === 'form' && !editor.fields.length"
            description="从左侧拖入控件开始设计表单"
            :image-size="72"
          />
          <el-empty
            v-else-if="canvasMode === 'table' && !tableColumns.length"
            description="当前没有可配置的表格列"
            :image-size="72"
          />

          <div v-else-if="canvasMode === 'form'" class="canvas-form-grid">
            <el-row :gutter="16">
              <el-col
                v-for="(field, index) in editor.fields"
                :key="field.fieldKey"
                :span="normalizeFieldSpan(field.span)"
              >
                <article
                  class="canvas-card field-canvas-card"
                  :class="{ active: currentField?.fieldKey === field.fieldKey }"
                  draggable="true"
                  @dragstart="startStructureDrag(index)"
                  @dragover.prevent
                  @drop="dropOnStructure(index)"
                  @click="selectField(index)"
                >
                  <div class="canvas-card-toolbar">
                    <div class="canvas-card-meta">
                      <span class="drag-handle">::</span>
                      <strong>{{ index + 1 }}. {{ field.label }}</strong>
                      <span>{{ field.fieldKey }}</span>
                    </div>
                    <div class="canvas-card-actions">
                      <el-button link type="primary" @click.stop="moveField(index, -1)">上移</el-button>
                      <el-button link type="primary" @click.stop="moveField(index, 1)">下移</el-button>
                      <el-button link type="danger" @click.stop="removeField(index)">删除</el-button>
                    </div>
                  </div>

                  <div class="canvas-card-tags">
                    <el-tag size="small" :type="field.required ? 'warning' : 'info'" effect="plain">
                      {{ field.required ? '必填' : '选填' }}
                    </el-tag>
                    <el-tag size="small" type="primary" effect="plain">栅格 {{ field.span }}</el-tag>
                    <el-tag size="small" :type="field.tableVisible ? 'success' : 'info'" effect="plain">
                      {{ field.tableVisible ? '表格可见' : '仅表单' }}
                    </el-tag>
                  </div>

                  <div class="canvas-card-preview">
                    <DynamicFormRenderer
                      v-model="previewData"
                      :fields="[field]"
                      mode="form"
                      :layout="[]"
                      :users="lookup.users"
                      :depts="lookup.depts"
                      disabled
                    />
                  </div>
                </article>
              </el-col>
            </el-row>
          </div>

          <div v-else class="canvas-sheet">
            <div class="canvas-sheet-toolbar">
              <div class="canvas-sheet-copy">
                <strong>表格设计画布</strong>
                <p>像 Excel 一样直接在中间横向排布列，支持拖拽排序、拖动列边缘调宽、点击列头直接编辑。</p>
              </div>
              <div class="canvas-sheet-actions">
                <el-button link type="primary" @click="restoreAllColumns">恢复全部列</el-button>
                <el-button link type="primary" @click="resetStructure">重置列布局</el-button>
              </div>
            </div>

            <div class="sheet-scroll">
              <section
                v-for="(row, rowIndex) in tableCanvasRows"
                :key="`sheet-row-${rowIndex}`"
                class="sheet-block"
              >
                <div class="sheet-block-index">
                  <span>第 {{ rowIndex + 1 }} 行</span>
                  <small>{{ row.length }} 列</small>
                </div>

                <div class="sheet-grid" :style="tableCanvasRowStyle(row)">
                  <article
                    v-for="column in row"
                    :key="column.layout.fieldKey"
                    class="sheet-column"
                    :class="{
                      active: currentColumn?.layout.fieldKey === column.layout.fieldKey,
                      hidden: column.layout.visible === false
                    }"
                    :style="tableCanvasCellStyle(column.layout)"
                    draggable="true"
                    @dragstart="startColumnDrag(column.layout.fieldKey)"
                    @dragover.prevent
                    @drop="dropOnColumn(column.layout.fieldKey)"
                    @click="selectColumn(column.layout.fieldKey)"
                  >
                    <header class="sheet-column-head">
                      <div class="sheet-column-order">
                        <span class="drag-handle">::</span>
                        <span>{{ columnIndexOf(column.layout.fieldKey) + 1 }}</span>
                      </div>
                      <div class="sheet-column-copy">
                        <strong>
                          <span v-if="column.field.required" class="required-mark">*</span>
                          {{ column.layout.title || column.field.label }}
                        </strong>
                        <span>{{ column.field.fieldKey }}</span>
                      </div>
                      <div class="sheet-column-status">
                        <el-tag size="small" type="primary" effect="plain">{{ column.layout.width || 180 }}px</el-tag>
                        <el-tag size="small" :type="column.layout.visible === false ? 'info' : 'success'" effect="plain">
                          {{ column.layout.visible === false ? '隐藏' : '显示' }}
                        </el-tag>
                      </div>
                      <button
                        type="button"
                        class="sheet-column-resizer"
                        title="拖动调整列宽"
                        @mousedown="startColumnResize(column.layout.fieldKey, $event)"
                      />
                    </header>

                    <div class="sheet-column-tools">
                      <el-button link type="primary" @click.stop="moveColumnByField(column.layout.fieldKey, -1)">上移</el-button>
                      <el-button link type="primary" @click.stop="moveColumnByField(column.layout.fieldKey, 1)">下移</el-button>
                      <el-button link type="primary" @click.stop="toggleColumnWrap(column.layout.fieldKey)">
                        {{ column.layout.wrapAfter ? '取消换行' : '本列后换行' }}
                      </el-button>
                      <el-button
                        link
                        :type="column.layout.visible === false ? 'success' : 'danger'"
                        @click.stop="toggleColumnVisible(column.layout.fieldKey)"
                      >
                        {{ column.layout.visible === false ? '恢复' : '隐藏' }}
                      </el-button>
                    </div>

                    <div class="sheet-column-preview">
                      <DynamicFormRenderer
                        v-model="previewData"
                        :fields="[column.field]"
                        mode="table"
                        :layout="[singleColumnLayout(column)]"
                        :users="lookup.users"
                        :depts="lookup.depts"
                        disabled
                      />
                    </div>

                    <footer class="sheet-column-foot">
                      <span>{{ alignLabel(column.layout.align) }}</span>
                      <span>{{ column.layout.wrapAfter ? '本列后换行' : '连续排列' }}</span>
                    </footer>
                  </article>
                </div>
              </section>
            </div>
          </div>

          <div class="canvas-footer">
            <el-button link type="primary" @click="resetStructure">
              {{ canvasMode === 'form' ? '按字段顺序同步表格列' : '重置列布局' }}
            </el-button>
            <span>{{ canvasMode === 'form' ? '支持拖拽控件到画布或拖拽字段卡片重排。' : '支持拖拽列卡片重排，也可在右侧继续精细配置。' }}</span>
          </div>
        </section>
      </section>

      <aside class="studio-panel inspector-panel">
        <div class="panel-header">
          <div>
            <h3>属性面板</h3>
            <p>所有设置统一收敛到右侧，不再重复配置。</p>
          </div>
        </div>

        <el-tabs v-model="inspectorTab" stretch class="inspector-tabs">
          <el-tab-pane label="表单配置" name="form">
            <el-form label-position="top" class="inspector-form">
              <el-form-item label="表单名称" required>
                <el-input v-model="editor.name" maxlength="100" placeholder="请输入表单名称" />
              </el-form-item>
              <el-form-item label="表单编码" required>
                <el-input v-model="editor.code" maxlength="64" placeholder="例如 leave_form" />
              </el-form-item>
              <el-form-item label="业务类型" required>
                <el-select v-model="editor.bizType" class="full-width">
                  <el-option v-for="item in lookup.bizTypes" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
              <el-form-item label="表单分类">
                <el-select
                  v-model="editor.category"
                  class="full-width"
                  filterable
                  allow-create
                  default-first-option
                  clearable
                  placeholder="请选择或输入分类"
                >
                  <el-option v-for="item in lookup.categories" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
              <el-form-item label="渲染模式" required>
                <el-select v-model="editor.renderMode" class="full-width">
                  <el-option v-for="item in lookup.renderModes" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
              <el-form-item label="审批流程">
                <div class="approval-config">
                  <el-switch
                    v-model="editor.approvalEnabled"
                    inline-prompt
                    active-text="审批"
                    inactive-text="直提"
                  />
                  <p>关闭后提交直接入库，不进入待办；开启后必须绑定已配置流程模板。</p>
                </div>
              </el-form-item>
              <el-form-item v-if="editor.approvalEnabled" label="绑定流程模板" required>
                <el-select
                  v-model="editor.processId"
                  class="full-width"
                  clearable
                  filterable
                  :disabled="!editor.id"
                  :placeholder="editor.id ? '请选择已配置流程模板' : '请先保存表单，再创建并绑定流程模板'"
                >
                  <el-option
                    v-for="item in bindableProcesses"
                    :key="item.id"
                    :label="`${item.name} / ${item.code}（ID:${item.id}）`"
                    :value="item.id"
                  />
                </el-select>
                <p class="field-tip">
                  {{ editor.id ? (bindableProcesses.length ? '仅可绑定当前表单下已启用的流程模板。' : '当前表单还没有可绑定流程，请先去流程引擎创建。') : '首次新建表单后，可到流程引擎创建模板，再回来开启审批。' }}
                </p>
              </el-form-item>
              <el-form-item label="表单管理员">
                <el-select v-model="editor.managerId" class="full-width" clearable filterable placeholder="请选择管理员">
                  <el-option
                    v-for="user in lookup.users"
                    :key="user.id"
                    :label="`${user.displayName || user.name} / ${user.deptName}（ID:${user.id}）`"
                    :value="user.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="可见成员">
                <el-select
                  v-model="editor.visibleMemberIds"
                  class="full-width"
                  clearable
                  filterable
                  multiple
                  collapse-tags
                  collapse-tags-tooltip
                  placeholder="留空表示全员可见"
                >
                  <el-option
                    v-for="user in lookup.users"
                    :key="user.id"
                    :label="`${user.displayName || user.name} / ${user.deptName}（ID:${user.id}）`"
                    :value="user.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="启用状态">
                <el-switch v-model="editor.enabled" />
              </el-form-item>
              <el-form-item label="表单说明">
                <el-input v-model="editor.description" type="textarea" :rows="4" maxlength="500" show-word-limit />
              </el-form-item>
            </el-form>
          </el-tab-pane>

          <el-tab-pane :label="canvasMode === 'form' ? '字段属性' : '列属性'" name="detail">
            <template v-if="canvasMode === 'form'">
              <el-empty v-if="!currentField" description="请选择中间画布中的字段" :image-size="72" />

              <el-form v-else label-position="top" class="inspector-form">
                <el-form-item label="字段标题" required>
                  <el-input v-model="currentField.label" maxlength="100" />
                </el-form-item>
                <el-form-item label="字段标识" required>
                  <el-input
                    :model-value="currentField.fieldKey"
                    maxlength="64"
                    @update:model-value="updateFieldKey(String($event || ''))"
                  />
                </el-form-item>
                <el-form-item v-if="currentField.controlType !== 'RICH_TABLE'" label="占位提示">
                  <el-input v-model="currentField.placeholder" maxlength="120" />
                </el-form-item>
                <el-form-item v-if="currentField.controlType !== 'RICH_TABLE'" label="默认值">
                  <el-input v-model="currentField.defaultValue" maxlength="120" />
                </el-form-item>
                <el-form-item label="表单栅格">
                  <el-slider v-model="currentField.span" :min="6" :max="24" :step="6" show-stops />
                </el-form-item>
                <el-form-item label="可见性与校验">
                  <div class="switch-group">
                    <el-switch v-model="currentField.required" active-text="必填" />
                    <el-switch v-model="currentField.formVisible" active-text="表单显示" />
                    <el-switch v-model="currentField.tableVisible" active-text="表格显示" />
                  </div>
                </el-form-item>
                <template v-if="supportsOptions(currentField.controlType)">
                  <el-form-item label="选项来源">
                    <el-radio-group v-model="currentField.dataSourceType">
                      <el-radio-button
                        v-for="item in lookup.dataSourceTypes"
                        :key="item.value"
                        :value="item.value"
                      >
                        {{ item.label }}
                      </el-radio-button>
                    </el-radio-group>
                  </el-form-item>
                  <el-form-item v-if="currentField.dataSourceType === 'BIZ'" label="业务数据源" required>
                    <el-select v-model="currentField.dataSourceCode" class="full-width" placeholder="请选择业务数据源">
                      <el-option
                        v-for="item in lookup.dataSources"
                        :key="item.value"
                        :label="item.label"
                        :value="item.value"
                      />
                    </el-select>
                  </el-form-item>
                </template>
                <el-form-item
                  v-if="supportsOptions(currentField.controlType) && currentField.dataSourceType !== 'BIZ'"
                  label="选项配置"
                >
                  <div class="option-list">
                    <div v-for="(option, index) in currentField.options" :key="`${currentField.fieldKey}-${index}`" class="option-row">
                      <el-input v-model="option.itemLabel" placeholder="显示名称" />
                      <el-input v-model="option.itemValue" placeholder="值" />
                      <el-button link type="danger" @click="removeOption(index)">删除</el-button>
                    </div>
                    <el-button link type="primary" @click="appendOption">新增选项</el-button>
                  </div>
                </el-form-item>
                <template v-if="currentField.controlType === 'RICH_TABLE'">
                  <el-form-item label="表格模板">
                    <div class="rich-table-config">
                      <div class="rich-table-config-copy">
                        <strong>{{ currentFieldTemplateSummary }}</strong>
                        <p>支持复杂表头、合并单元格、多行文本和边框样式，提交与审批将直接复用该快照结构。</p>
                      </div>
                      <el-button type="primary" plain @click="openRichTableEditor">编辑模板</el-button>
                    </div>
                  </el-form-item>
                </template>
              </el-form>
            </template>

            <template v-else>
              <el-empty v-if="!currentColumn" description="请选择中间画布中的列" :image-size="72" />

              <el-form v-else label-position="top" class="inspector-form">
                <el-form-item label="绑定字段">
                  <el-input :model-value="`${currentColumn.field.label} (${currentColumn.field.fieldKey})`" disabled />
                </el-form-item>
                <el-form-item label="列标题">
                  <el-input
                    :model-value="currentColumn.layout.title || ''"
                    maxlength="100"
                    placeholder="留空则使用字段标题"
                    @update:model-value="patchColumn(currentColumn.layout.fieldKey, { title: String($event || '') })"
                  />
                </el-form-item>
                <el-form-item label="列宽">
                  <el-input-number
                    :model-value="currentColumn.layout.width || 180"
                    :min="120"
                    :max="480"
                    :step="20"
                    class="full-width"
                    @update:model-value="patchColumn(currentColumn.layout.fieldKey, { width: Number($event || 180) })"
                  />
                </el-form-item>
                <el-form-item label="对齐方式">
                  <el-radio-group
                    :model-value="currentColumn.layout.align || 'LEFT'"
                    @update:model-value="patchColumn(currentColumn.layout.fieldKey, { align: String($event || 'LEFT') })"
                  >
                    <el-radio-button value="LEFT">左对齐</el-radio-button>
                    <el-radio-button value="CENTER">居中</el-radio-button>
                    <el-radio-button value="RIGHT">右对齐</el-radio-button>
                  </el-radio-group>
                </el-form-item>
                <el-form-item label="固定位置">
                  <el-radio-group
                    :model-value="currentColumn.layout.fixed || 'NONE'"
                    @update:model-value="patchColumn(currentColumn.layout.fieldKey, { fixed: String($event || 'NONE') })"
                  >
                    <el-radio-button value="NONE">不固定</el-radio-button>
                    <el-radio-button value="LEFT">固定左侧</el-radio-button>
                    <el-radio-button value="RIGHT">固定右侧</el-radio-button>
                  </el-radio-group>
                </el-form-item>
                <el-form-item label="显示状态">
                  <el-switch
                    :model-value="currentColumn.layout.visible !== false"
                    active-text="显示"
                    inactive-text="隐藏"
                    @update:model-value="patchColumn(currentColumn.layout.fieldKey, { visible: $event })"
                  />
                </el-form-item>
                <el-form-item label="换行控制">
                  <el-switch
                    :model-value="currentColumn.layout.wrapAfter === true"
                    active-text="本列后换行"
                    inactive-text="连续排列"
                    @update:model-value="patchColumn(currentColumn.layout.fieldKey, { wrapAfter: $event })"
                  />
                </el-form-item>
              </el-form>
            </template>
          </el-tab-pane>
        </el-tabs>
      </aside>
    </div>

    <el-drawer v-model="testerVisible" title="测试表单提交" size="560px">
      <div class="tester-body">
        <el-input v-model="testerTitle" placeholder="请输入提交标题，留空则默认表单名称" />
        <DynamicFormRenderer
          v-model="testerData"
          :fields="editor.fields"
          :mode="canvasMode"
          :layout="editor.tableLayout"
          :users="lookup.users"
          :depts="lookup.depts"
        />
        <div class="tester-actions">
          <el-button @click="testerVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitting" @click="submitTester">提交测试数据</el-button>
        </div>
      </div>
    </el-drawer>

    <el-dialog
      v-model="previewVisible"
      title="表单预览"
      width="960px"
      destroy-on-close
    >
      <div class="preview-panel">
        <div class="preview-panel-head">
          <div>
            <strong>{{ editor.name || '未命名表单' }}</strong>
            <p>预览当前设计稿的最终渲染效果，未保存内容也会实时生效。</p>
          </div>
          <el-radio-group
            v-if="previewModeOptions.length > 1"
            v-model="previewMode"
            size="small"
          >
            <el-radio-button
              v-for="item in previewModeOptions"
              :key="item.value"
              :value="item.value"
            >
              {{ item.label }}
            </el-radio-button>
          </el-radio-group>
        </div>

        <DynamicFormRenderer
          v-model="previewData"
          :fields="editor.fields"
          :mode="previewMode"
          :layout="editor.tableLayout"
          :users="lookup.users"
          :depts="lookup.depts"
        />
      </div>
      <template #footer>
        <el-button @click="previewVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="richTableEditorVisible"
      title="编辑富文本表格模板"
      width="92%"
      top="4vh"
      class="rich-table-editor-dialog"
      destroy-on-close
    >
      <RichTableTemplateEditor
        v-if="currentField?.controlType === 'RICH_TABLE'"
        v-model="currentField.templateConfig"
      />
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { hasPerm } from '@/utils/auth'
import DynamicFormRenderer from '@/components/workflow/DynamicFormRenderer.vue'
import RichTableTemplateEditor from '@/components/workflow/RichTableTemplateEditor.vue'
import { createRichTableTemplate, normalizeRichTableTemplate, normalizeRichTableValue } from '@/utils/richTable'

type OptionItem = {
  itemLabel: string
  itemValue: string
}

type FormField = {
  fieldKey: string
  label: string
  controlType: string
  required: boolean
  formVisible: boolean
  tableVisible: boolean
  placeholder: string
  defaultValue: any
  options: OptionItem[]
  sort: number
  span: number
  dataSourceType: string
  dataSourceCode: string
  templateConfig: Record<string, any>
}

type TableLayoutItem = {
  fieldKey: string
  title: string
  width: number
  visible: boolean
  sort: number
  align: string
  fixed: string
  wrapAfter: boolean
}

type StructureItem = {
  key: string
  title: string
  subtitle: string
  tags: Array<{ label: string; type?: 'success' | 'warning' | 'info' | 'danger' | 'primary' }>
  visible?: boolean
  wrapAfter?: boolean
}

const route = useRoute()
const router = useRouter()

const saving = ref(false)
const submitting = ref(false)
const testerVisible = ref(false)
const previewVisible = ref(false)
const richTableEditorVisible = ref(false)
const testerData = ref<Record<string, any>>({})
const testerTitle = ref('')
const previewData = ref<Record<string, any>>({})
const canvasMode = ref<'form' | 'table'>('form')
const previewMode = ref<'form' | 'table'>('form')
const inspectorTab = ref<'form' | 'detail'>('form')
const currentFieldIndex = ref(0)
const currentColumnKey = ref('')
const dragState = reactive({
  type: '' as 'palette' | 'field' | 'column' | '',
  controlType: '',
  index: -1
})
const resizeState = reactive({
  fieldKey: '',
  startX: 0,
  startWidth: 180,
  active: false
})

const lookup = reactive({
  bizTypes: [] as any[],
  renderModes: [] as any[],
  controlTypes: [] as any[],
  dataSourceTypes: [] as any[],
  dataSources: [] as any[],
  categories: [] as any[],
  processTemplates: [] as any[],
  users: [] as any[],
  roles: [] as any[],
  depts: [] as any[]
})

const editor = reactive({
  id: null as number | null,
  name: '',
  code: '',
  bizType: 'GENERAL',
  category: '',
  renderMode: 'FORM_TABLE',
  approvalEnabled: false,
  processId: undefined as number | undefined,
  managerId: undefined as number | undefined,
  visibleMemberIds: [] as number[],
  enabled: true,
  description: '',
  fields: [] as FormField[],
  tableLayout: [] as TableLayoutItem[]
})

const supportsOptions = (controlType: string) =>
  ['SELECT', 'MULTI_SELECT', 'RADIO', 'CHECKBOX'].includes(controlType)

const sceneMode = computed(() => String(route.query.scene || ''))
const pageTitle = computed(() => {
  if (editor.id) {
    return `编辑表单：${editor.name || editor.code || editor.id}`
  }
  return sceneMode.value === 'hazard' ? '新建隐患排查表单' : '新建表单'
})
const currentField = computed(() => editor.fields[currentFieldIndex.value] || null)
const currentFieldTemplateSummary = computed(() => {
  if (currentField.value?.controlType !== 'RICH_TABLE') {
    return ''
  }
  const template = normalizeRichTableTemplate(currentField.value.templateConfig)
  return `当前模板 ${template.rowCount} 行 × ${template.colCount} 列`
})
const bindableProcesses = computed(() =>
  (lookup.processTemplates || []).filter((item: any) => editor.id && item.formId === editor.id)
)

const applyScenePreset = () => {
  if (sceneMode.value !== 'hazard' || editor.id) {
    return
  }
  editor.bizType = 'HAZARD_CUSTOM'
  if (!editor.category) {
    editor.category = '隐患排查'
  }
}

const canvasModeOptions = computed(() => {
  if (editor.renderMode === 'FORM') {
    return [{ label: '表单画布', value: 'form' as const }]
  }
  if (editor.renderMode === 'TABLE') {
    return [{ label: '表格画布', value: 'table' as const }]
  }
  return [
    { label: '表单画布', value: 'form' as const },
    { label: '表格画布', value: 'table' as const }
  ]
})

const previewModeOptions = computed(() => {
  if (editor.renderMode === 'FORM') {
    return [{ label: '表单模式', value: 'form' as const }]
  }
  if (editor.renderMode === 'TABLE') {
    return [{ label: '表格模式', value: 'table' as const }]
  }
  return [
    { label: '表单模式', value: 'form' as const },
    { label: '表格模式', value: 'table' as const }
  ]
})

const tableColumns = computed(() =>
  editor.tableLayout
    .map(layout => {
      const field = editor.fields.find(item => item.fieldKey === layout.fieldKey)
      return field ? { field, layout } : null
    })
    .filter((item): item is { field: FormField; layout: TableLayoutItem } => Boolean(item))
)

const currentColumn = computed(() =>
  tableColumns.value.find(item => item.layout.fieldKey === currentColumnKey.value) || null
)

const visibleColumnCount = computed(() =>
  tableColumns.value.filter(item => item.layout.visible !== false).length
)
const tableCanvasRows = computed(() => {
  const rows: Array<Array<{ field: FormField; layout: TableLayoutItem }>> = []
  let currentRow: Array<{ field: FormField; layout: TableLayoutItem }> = []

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

const normalizeFieldSpan = (span?: number) => {
  const value = Number(span || 12)
  if (value <= 0) {
    return 12
  }
  return value > 24 ? 24 : value
}

const singleColumnLayout = (column: { field: FormField; layout: TableLayoutItem }): TableLayoutItem => ({
  fieldKey: column.layout.fieldKey,
  title: column.layout.title || '',
  width: Number(column.layout.width || 180),
  visible: true,
  sort: 1,
  align: column.layout.align || 'LEFT',
  fixed: 'NONE',
  wrapAfter: false
})

const structureItems = computed<StructureItem[]>(() => {
  if (canvasMode.value === 'form') {
    return editor.fields.map(field => ({
      key: field.fieldKey,
      title: field.label,
      subtitle: `${field.fieldKey} · ${controlTypeLabel(field.controlType)}`,
      tags: [
        { label: field.required ? '必填' : '选填', type: field.required ? 'warning' : 'info' },
        { label: `栅格 ${field.span}`, type: 'primary' },
        { label: field.tableVisible ? '表格可见' : '仅表单', type: field.tableVisible ? 'success' : 'info' }
      ]
    }))
  }
  return tableColumns.value.map(item => ({
    key: item.layout.fieldKey,
    title: item.layout.title || item.field.label,
    subtitle: `${item.field.fieldKey} · ${controlTypeLabel(item.field.controlType)}`,
    visible: item.layout.visible !== false,
    wrapAfter: item.layout.wrapAfter === true,
    tags: [
      { label: `${item.layout.width || 180}px`, type: 'primary' },
      { label: alignLabel(item.layout.align), type: 'info' },
      { label: item.layout.wrapAfter ? '本列后换行' : '连续排列', type: item.layout.wrapAfter ? 'warning' : 'success' }
    ]
  }))
})

const createField = (controlType: string): FormField => {
  const index = editor.fields.length + 1
  return {
    fieldKey: `field_${Date.now()}_${index}`,
    label: `${controlTypeLabel(controlType)}${index}`,
    controlType,
    required: false,
    formVisible: true,
    tableVisible: ['INPUT', 'NUMBER', 'AMOUNT', 'SELECT', 'DATE', 'DATETIME', 'USER', 'DEPT'].includes(controlType),
    placeholder: '',
    defaultValue: ['MULTI_SELECT', 'CHECKBOX'].includes(controlType) ? [] : controlType === 'SWITCH' ? false : '',
    options: supportsOptions(controlType)
      ? [
          { itemLabel: '选项一', itemValue: 'OPTION_1' },
          { itemLabel: '选项二', itemValue: 'OPTION_2' }
        ]
      : [],
    sort: index,
    span: ['TEXTAREA', 'RICH_TABLE'].includes(controlType) ? 24 : 12,
    dataSourceType: 'STATIC',
    dataSourceCode: '',
    templateConfig: controlType === 'RICH_TABLE' ? createRichTableTemplate() : {}
  }
}

const createLayoutItem = (field: FormField, sort: number): TableLayoutItem => ({
  fieldKey: field.fieldKey,
  title: '',
  width: 180,
  visible: field.tableVisible !== false,
  sort,
  align: 'LEFT',
  fixed: 'NONE',
  wrapAfter: false
})

const resequenceFields = () => {
  editor.fields.forEach((field, index) => {
    field.sort = index + 1
  })
}

const resequenceColumns = () => {
  editor.tableLayout.forEach((item, index) => {
    item.sort = index + 1
  })
}

const syncTableLayout = (incoming?: any[]) => {
  const source = incoming || editor.tableLayout || []
  const fieldMap = new Map(editor.fields.map(field => [field.fieldKey, field]))
  const existingMap = new Map(source.map((item: any) => [item.fieldKey, item]))
  const next: TableLayoutItem[] = []

  source.forEach((item: any) => {
    const field = fieldMap.get(item.fieldKey)
    if (!field) {
      return
    }
    next.push({
      fieldKey: field.fieldKey,
      title: item.title || '',
      width: Number(item.width || 180),
      visible: field.tableVisible === false ? false : item.visible !== false,
      sort: next.length + 1,
      align: (item.align || 'LEFT').toUpperCase(),
      fixed: (item.fixed || 'NONE').toUpperCase(),
      wrapAfter: item.wrapAfter === true
    })
  })

  editor.fields.forEach(field => {
    if (existingMap.has(field.fieldKey)) {
      return
    }
    if (field.tableVisible !== false) {
      next.push({
        fieldKey: field.fieldKey,
        title: '',
        width: 180,
        visible: true,
        sort: next.length + 1,
        align: 'LEFT',
        fixed: 'NONE',
        wrapAfter: false
      })
    }
  })

  editor.tableLayout = next
  resequenceColumns()

  if (!editor.tableLayout.some(item => item.fieldKey === currentColumnKey.value)) {
    currentColumnKey.value = editor.tableLayout[0]?.fieldKey || ''
  }
}

const ensureCanvasMode = () => {
  const allowed = canvasModeOptions.value.map(item => item.value)
  if (!allowed.includes(canvasMode.value)) {
    canvasMode.value = allowed[0]
  }
}

const selectField = (index: number) => {
  currentFieldIndex.value = index
  inspectorTab.value = 'detail'
}

const updateFieldKey = (value: string) => {
  if (!currentField.value) {
    return
  }
  const previousKey = currentField.value.fieldKey
  currentField.value.fieldKey = value
  if (!previousKey || previousKey === value) {
    return
  }
  editor.tableLayout = editor.tableLayout.map(item =>
    item.fieldKey === previousKey
      ? { ...item, fieldKey: value }
      : item
  )
  if (currentColumnKey.value === previousKey) {
    currentColumnKey.value = value
  }
}

const selectColumn = (fieldKey: string) => {
  currentColumnKey.value = fieldKey
  inspectorTab.value = 'detail'
}

const columnIndexOf = (fieldKey: string) =>
  editor.tableLayout.findIndex(item => item.fieldKey === fieldKey)

const tableCanvasRowStyle = (row: Array<{ field: FormField; layout: TableLayoutItem }>) => ({
  gridTemplateColumns: row
    .map(column => `minmax(180px, ${Math.max(180, Number(column.layout.width || 180))}px)`)
    .join(' ')
})

const tableCanvasCellStyle = (layout: TableLayoutItem) => ({
  minWidth: `${Math.max(180, Number(layout.width || 180))}px`
})

const selectStructure = (item: StructureItem) => {
  if (canvasMode.value === 'form') {
    const index = editor.fields.findIndex(field => field.fieldKey === item.key)
    if (index !== -1) {
      selectField(index)
    }
    return
  }
  selectColumn(item.key)
}

const isStructureActive = (item: StructureItem) =>
  canvasMode.value === 'form'
    ? currentField.value?.fieldKey === item.key
    : currentColumn.value?.layout.fieldKey === item.key

const resetEditor = () => {
  editor.id = null
  editor.name = ''
  editor.code = ''
  editor.bizType = 'GENERAL'
  editor.category = ''
  editor.renderMode = 'FORM_TABLE'
  editor.approvalEnabled = false
  editor.processId = undefined
  editor.managerId = undefined
  editor.visibleMemberIds = []
  editor.enabled = true
  editor.description = ''
  editor.fields = [createField('INPUT')]
  resequenceFields()
  syncTableLayout()
  previewData.value = {}
  canvasMode.value = 'form'
  currentFieldIndex.value = 0
  currentColumnKey.value = editor.tableLayout[0]?.fieldKey || ''
  inspectorTab.value = 'form'
}

const normalizeDetail = (detail: any) => {
  editor.id = detail.id ?? null
  editor.name = detail.name || ''
  editor.code = detail.code || ''
  editor.bizType = detail.bizType || 'GENERAL'
  editor.category = detail.category || ''
  editor.renderMode = detail.renderMode || 'FORM_TABLE'
  editor.approvalEnabled = detail.approvalEnabled === true
  editor.processId = detail.processId || undefined
  editor.managerId = detail.managerId || undefined
  editor.visibleMemberIds = detail.visibleMemberIds || []
  editor.enabled = detail.enabled !== false
  editor.description = detail.description || ''
  editor.fields = (detail.fields || []).map((field: any, index: number) => ({
    fieldKey: field.fieldKey || `field_${index + 1}`,
    label: field.label || `字段${index + 1}`,
    controlType: field.controlType || 'INPUT',
    required: field.required === true,
    formVisible: field.formVisible !== false,
    tableVisible: field.tableVisible !== false,
    placeholder: field.placeholder || '',
    defaultValue: field.defaultValue ?? '',
    options: (field.options || []).map((option: any) => ({
      itemLabel: option.itemLabel || option.label || '',
      itemValue: option.itemValue || option.value || ''
    })),
    sort: Number(field.sort || index + 1),
    span: Number(field.span || 12),
    dataSourceType: field.dataSourceType || 'STATIC',
    dataSourceCode: field.dataSourceCode || '',
    templateConfig: field.controlType === 'RICH_TABLE' ? normalizeRichTableTemplate(field.templateConfig) : {}
  }))
  resequenceFields()
  syncTableLayout(detail.tableLayout || [])
  previewData.value = {}
  ensureCanvasMode()
  currentFieldIndex.value = 0
  currentColumnKey.value = editor.tableLayout[0]?.fieldKey || ''
}

const loadLookup = async () => {
  const res = await request.get('/api/forms/lookup')
  const data = res?.data?.data || {}
  lookup.bizTypes = data.bizTypes || []
  lookup.renderModes = data.renderModes || []
  lookup.controlTypes = data.controlTypes || []
  lookup.dataSourceTypes = data.dataSourceTypes || []
  lookup.dataSources = data.dataSources || []
  lookup.categories = data.categories || []
  lookup.processTemplates = data.processTemplates || []
  lookup.users = data.users || []
  lookup.roles = data.roles || []
  lookup.depts = data.depts || []
}

const loadDetail = async () => {
  const id = route.params.id
  if (!id) {
    resetEditor()
    return
  }
  const res = await request.get(`/api/forms/${id}`)
  normalizeDetail(res?.data?.data?.detail || {})
}

const appendField = (controlType: string, insertIndex?: number) => {
  const nextField = createField(controlType)
  const targetIndex = insertIndex === undefined ? editor.fields.length : insertIndex
  editor.fields.splice(targetIndex, 0, nextField)
  resequenceFields()
  syncTableLayout()
  selectField(targetIndex)
  if (canvasMode.value === 'table') {
    selectColumn(nextField.fieldKey)
  }
}

const startPaletteDrag = (controlType: string) => {
  dragState.type = 'palette'
  dragState.controlType = controlType
  dragState.index = -1
}

const startStructureDrag = (index: number) => {
  dragState.type = canvasMode.value === 'form' ? 'field' : 'column'
  dragState.controlType = ''
  dragState.index = index
}

const startColumnDrag = (fieldKey: string) => {
  dragState.type = 'column'
  dragState.controlType = ''
  dragState.index = columnIndexOf(fieldKey)
}

const dropOnColumn = (fieldKey: string) => {
  const index = columnIndexOf(fieldKey)
  if (index === -1) {
    dragState.type = ''
    return
  }
  dropOnStructure(index)
}

const dropOnCanvas = () => {
  if (dragState.type === 'palette' && dragState.controlType) {
    appendField(dragState.controlType)
  }
  dragState.type = ''
}

const dropOnStructure = (index: number) => {
  if (canvasMode.value === 'form') {
    if (dragState.type === 'palette' && dragState.controlType) {
      appendField(dragState.controlType, index + 1)
    }
    if (dragState.type === 'field' && dragState.index !== -1 && dragState.index !== index) {
      const [field] = editor.fields.splice(dragState.index, 1)
      editor.fields.splice(index, 0, field)
      resequenceFields()
      syncTableLayout()
      selectField(index)
    }
  } else {
    if (dragState.type === 'column' && dragState.index !== -1 && dragState.index !== index) {
      const [column] = editor.tableLayout.splice(dragState.index, 1)
      editor.tableLayout.splice(index, 0, column)
      resequenceColumns()
      selectColumn(column.fieldKey)
    }
  }
  dragState.type = ''
}

const moveField = (index: number, offset: number) => {
  const nextIndex = index + offset
  if (nextIndex < 0 || nextIndex >= editor.fields.length) {
    return
  }
  const [field] = editor.fields.splice(index, 1)
  editor.fields.splice(nextIndex, 0, field)
  resequenceFields()
  syncTableLayout()
  selectField(nextIndex)
}

const removeField = (index: number) => {
  const removed = editor.fields[index]
  editor.fields.splice(index, 1)
  resequenceFields()
  syncTableLayout()
  if (removed && currentColumnKey.value === removed.fieldKey) {
    currentColumnKey.value = editor.tableLayout[0]?.fieldKey || ''
  }
  currentFieldIndex.value = Math.max(0, Math.min(currentFieldIndex.value, editor.fields.length - 1))
  inspectorTab.value = editor.fields.length ? 'detail' : 'form'
}

const moveColumn = (index: number, offset: number) => {
  const nextIndex = index + offset
  if (nextIndex < 0 || nextIndex >= editor.tableLayout.length) {
    return
  }
  const [column] = editor.tableLayout.splice(index, 1)
  editor.tableLayout.splice(nextIndex, 0, column)
  resequenceColumns()
  selectColumn(column.fieldKey)
}

const moveColumnByField = (fieldKey: string, offset: number) => {
  const index = columnIndexOf(fieldKey)
  if (index === -1) {
    return
  }
  moveColumn(index, offset)
}

const patchColumn = (fieldKey: string, payload: Partial<TableLayoutItem>) => {
  editor.tableLayout = editor.tableLayout.map(item => item.fieldKey === fieldKey ? { ...item, ...payload } : item)
  resequenceColumns()
}

const toggleColumnVisible = (fieldKey: string) => {
  const item = editor.tableLayout.find(column => column.fieldKey === fieldKey)
  if (!item) {
    return
  }
  patchColumn(fieldKey, { visible: item.visible === false })
}

const toggleColumnWrap = (fieldKey: string) => {
  const item = editor.tableLayout.find(column => column.fieldKey === fieldKey)
  if (!item) {
    return
  }
  patchColumn(fieldKey, { wrapAfter: item.wrapAfter !== true })
}

const removeColumn = (index: number) => {
  const item = editor.tableLayout[index]
  if (!item) {
    return
  }
  patchColumn(item.fieldKey, { visible: item.visible === false })
  selectColumn(item.fieldKey)
}

const restoreAllColumns = () => {
  editor.tableLayout = editor.tableLayout.map(item => ({
    ...item,
    visible: true
  }))
  resequenceColumns()
  if (!currentColumnKey.value && editor.tableLayout.length) {
    currentColumnKey.value = editor.tableLayout[0].fieldKey
  }
}

const startColumnResize = (fieldKey: string, event: MouseEvent) => {
  const item = editor.tableLayout.find(column => column.fieldKey === fieldKey)
  if (!item) {
    return
  }
  resizeState.fieldKey = fieldKey
  resizeState.startX = event.clientX
  resizeState.startWidth = Number(item.width || 180)
  resizeState.active = true
  window.addEventListener('mousemove', handleColumnResize)
  window.addEventListener('mouseup', stopColumnResize)
}

const handleColumnResize = (event: MouseEvent) => {
  if (!resizeState.active || !resizeState.fieldKey) {
    return
  }
  const nextWidth = Math.max(180, Math.min(520, resizeState.startWidth + event.clientX - resizeState.startX))
  patchColumn(resizeState.fieldKey, { width: nextWidth })
}

const stopColumnResize = () => {
  if (!resizeState.active) {
    return
  }
  resizeState.active = false
  resizeState.fieldKey = ''
  window.removeEventListener('mousemove', handleColumnResize)
  window.removeEventListener('mouseup', stopColumnResize)
}

const resetStructure = () => {
  if (canvasMode.value === 'form') {
    syncTableLayout()
    ElMessage.success('表格列顺序已按字段顺序重新整理')
    return
  }
  syncTableLayout(editor.fields.filter(field => field.tableVisible !== false).map((field: FormField, index: number) => createLayoutItem(field, index + 1)))
  selectColumn(editor.tableLayout[0]?.fieldKey || '')
  ElMessage.success('列布局已重置')
}

const appendOption = () => {
  if (!currentField.value) {
    return
  }
  currentField.value.options.push({
    itemLabel: `选项${currentField.value.options.length + 1}`,
    itemValue: `OPTION_${currentField.value.options.length + 1}`
  })
}

const removeOption = (index: number) => {
  currentField.value?.options.splice(index, 1)
}

const openRichTableEditor = () => {
  if (!currentField.value || currentField.value.controlType !== 'RICH_TABLE') {
    return
  }
  currentField.value.templateConfig = normalizeRichTableTemplate(currentField.value.templateConfig)
  richTableEditorVisible.value = true
}

const validateEditor = () => {
  if (!editor.name.trim()) {
    return '请输入表单名称'
  }
  if (!editor.code.trim()) {
    return '请输入表单编码'
  }
  if (!editor.fields.length) {
    return '请至少配置一个字段'
  }
  if (editor.approvalEnabled) {
    if (!editor.id) {
      return '请先创建表单，再创建并绑定流程模板'
    }
    if (!editor.processId) {
      return '启用审批流程时必须绑定流程模板'
    }
  }
  const keys = new Set<string>()
  for (const field of editor.fields) {
    if (!field.label.trim()) {
      return '字段标题不能为空'
    }
    if (!field.fieldKey.trim()) {
      return '字段标识不能为空'
    }
    if (keys.has(field.fieldKey.trim())) {
      return '字段标识不能重复'
    }
    keys.add(field.fieldKey.trim())
    if (field.controlType === 'RICH_TABLE') {
      const template = normalizeRichTableTemplate(field.templateConfig)
      if (!template.cells.length) {
        return `字段“${field.label}”未配置表格模板`
      }
    }
    if (supportsOptions(field.controlType) && field.dataSourceType === 'BIZ' && !field.dataSourceCode) {
      return `字段“${field.label}”未选择业务数据源`
    }
    if (supportsOptions(field.controlType) && field.dataSourceType !== 'BIZ' && field.options.some(option => !option.itemLabel.trim() || !option.itemValue.trim())) {
      return `字段“${field.label}”存在空选项`
    }
  }
  return ''
}

const saveForm = async () => {
  const message = validateEditor()
  if (message) {
    ElMessage.warning(message)
    return
  }

  saving.value = true
  try {
    const payload = {
      name: editor.name.trim(),
      code: editor.code.trim(),
      bizType: editor.bizType,
      category: editor.category?.trim() || undefined,
      renderMode: editor.renderMode,
      approvalEnabled: editor.approvalEnabled,
      processId: editor.approvalEnabled ? editor.processId : undefined,
      managerId: editor.managerId,
      visibleMemberIds: editor.visibleMemberIds,
      enabled: editor.enabled,
      description: editor.description?.trim() || undefined,
      fields: editor.fields.map((field, index) => ({
        fieldKey: field.fieldKey.trim(),
        label: field.label.trim(),
        controlType: field.controlType,
        required: field.required,
        formVisible: field.formVisible,
        tableVisible: field.tableVisible,
        placeholder: field.placeholder?.trim() || undefined,
        defaultValue: Array.isArray(field.defaultValue) ? field.defaultValue : field.defaultValue ?? undefined,
        options: supportsOptions(field.controlType) && field.dataSourceType !== 'BIZ'
          ? field.options.map(option => ({
              itemLabel: option.itemLabel.trim(),
              itemValue: option.itemValue.trim()
            }))
          : [],
        sort: index + 1,
        span: field.span,
        dataSourceType: supportsOptions(field.controlType) ? field.dataSourceType : 'STATIC',
        dataSourceCode: supportsOptions(field.controlType) && field.dataSourceType === 'BIZ' ? field.dataSourceCode : undefined,
        templateConfig: field.controlType === 'RICH_TABLE' ? normalizeRichTableTemplate(field.templateConfig) : undefined
      })),
      tableLayout: editor.tableLayout.map((item, index) => ({
        fieldKey: item.fieldKey,
        title: item.title?.trim() || undefined,
        width: Number(item.width || 180),
        visible: item.visible !== false,
        sort: index + 1,
        align: item.align,
        fixed: item.fixed,
        wrapAfter: item.wrapAfter === true
      }))
    }

    const res = editor.id
      ? await request.put(`/api/forms/${editor.id}`, payload)
      : await request.post('/api/forms', payload)

    if (res?.data?.code !== 200) {
      ElMessage.error(res?.data?.msg || '保存失败')
      return
    }

    const createdId = res?.data?.data?.id || editor.id
    ElMessage.success(editor.id ? '表单已更新' : '表单已创建')
    if (createdId && !editor.id) {
      await router.replace(sceneMode.value === 'hazard' ? `/system/forms/${createdId}/edit?scene=hazard` : `/system/forms/${createdId}/edit`)
      return
    }
    if (createdId) {
      await loadDetail()
    }
  } finally {
    saving.value = false
  }
}

const openTester = () => {
  testerData.value = {}
  testerTitle.value = ''
  testerVisible.value = true
}

const submitTester = async () => {
  if (!editor.id) {
    return
  }
  submitting.value = true
  try {
    const res = await request.post(`/api/forms/${editor.id}/records`, {
      title: testerTitle.value.trim() || undefined,
      data: JSON.parse(JSON.stringify(testerData.value))
    })
    if (res?.data?.code === 200) {
      ElMessage.success(res?.data?.data?.requiresApproval ? '审批已发起' : '测试数据已提交')
      testerVisible.value = false
      return
    }
    ElMessage.error(res?.data?.msg || '提交失败')
  } finally {
    submitting.value = false
  }
}

const goBack = () => {
  router.push(sceneMode.value === 'hazard' ? '/system/forms?scene=hazard' : '/system/forms')
}

const controlTypeLabel = (value: string) => lookup.controlTypes.find(item => item.value === value)?.label || value

const buildPreviewSeed = () =>
  editor.fields.reduce<Record<string, any>>((result, field) => {
    if (field.controlType === 'RICH_TABLE') {
      result[field.fieldKey] = normalizeRichTableValue(field.templateConfig, field.defaultValue)
      return result
    }
    if (Array.isArray(field.defaultValue)) {
      result[field.fieldKey] = [...field.defaultValue]
      return result
    }
    result[field.fieldKey] = field.defaultValue ?? (['MULTI_SELECT', 'CHECKBOX'].includes(field.controlType) ? [] : field.controlType === 'SWITCH' ? false : '')
    return result
  }, {})

const openPreview = () => {
  previewMode.value = editor.renderMode === 'TABLE' ? 'table' : 'form'
  previewData.value = buildPreviewSeed()
  previewVisible.value = true
}

const alignLabel = (value?: string) => {
  if (value === 'CENTER') {
    return '居中'
  }
  if (value === 'RIGHT') {
    return '右对齐'
  }
  return '左对齐'
}

onMounted(async () => {
  await loadLookup()
  if (route.params.id) {
    await loadDetail()
  } else {
    resetEditor()
    applyScenePreset()
  }
})

watch(
  () => route.params.id,
  async () => {
    if (route.params.id) {
      await loadDetail()
      return
    }
    resetEditor()
    applyScenePreset()
  }
)

watch(
  () => editor.renderMode,
  () => {
    ensureCanvasMode()
    const allowed = previewModeOptions.value.map(item => item.value)
    if (!allowed.includes(previewMode.value)) {
      previewMode.value = allowed[0]
    }
  }
)

watch(
  () => editor.approvalEnabled,
  value => {
    if (!value) {
      editor.processId = undefined
    }
  }
)

watch(
  bindableProcesses,
  value => {
    if (!editor.processId) {
      return
    }
    if (!value.some((item: any) => item.id === editor.processId)) {
      editor.processId = undefined
    }
  },
  { deep: true }
)

watch(
  () => editor.fields.map(field => ({
    fieldKey: field.fieldKey,
    label: field.label,
    tableVisible: field.tableVisible
  })),
  () => {
    syncTableLayout()
  },
  { deep: true }
)

watch(
  () => canvasMode.value,
  value => {
    if (value === 'form') {
      if (!currentField.value && editor.fields.length) {
        currentFieldIndex.value = 0
      }
    } else if (!currentColumn.value && editor.tableLayout.length) {
      currentColumnKey.value = editor.tableLayout[0].fieldKey
    }
  },
  { immediate: true }
)

onBeforeUnmount(() => {
  stopColumnResize()
})
</script>

<style scoped>
.form-editor-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.page-hero {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  padding: 28px 30px;
  border-radius: 24px;
  background:
    radial-gradient(circle at top left, rgba(41, 98, 255, 0.16), transparent 28%),
    linear-gradient(135deg, #f8fbff, #eef4ff 44%, #f9fbff 100%);
  border: 1px solid #d8e4ff;
}

.hero-copy {
  max-width: 760px;
}

.hero-kicker {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: #2b5cff;
}

.rich-table-config {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  border: 1px solid #dbe5f2;
  border-radius: 14px;
  background: linear-gradient(135deg, #fbfdff, #f5f9ff 72%);
}

.rich-table-config-copy {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.rich-table-config-copy strong {
  color: #1f2937;
}

.rich-table-config-copy p {
  margin: 0;
  color: #6b7280;
  line-height: 1.6;
}

.preview-panel {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-height: 240px;
}

.preview-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 18px;
  border: 1px solid #dbe5f2;
  border-radius: 16px;
  background: linear-gradient(135deg, #fbfdff, #f4f8ff 72%);
}

.preview-panel-head strong {
  color: #1f2937;
  font-size: 16px;
}

.preview-panel-head p {
  margin: 6px 0 0;
  color: #6b7280;
  line-height: 1.6;
}

:deep(.rich-table-editor-dialog .el-dialog__body) {
  padding-top: 8px;
}

.hero-copy h1 {
  margin: 0;
  font-size: 30px;
  color: #1f2d3d;
}

.hero-copy p:last-child,
.panel-header p,
.workspace-toolbar p,
.section-head p,
.structure-copy p {
  color: #7c8ba1;
}

.hero-actions,
.toolbar-actions,
.structure-main,
.structure-actions,
.switch-group,
.option-row,
.tester-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.studio-shell {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr) 360px;
  gap: 16px;
  min-height: 760px;
}

.studio-panel {
  border: 1px solid #e6edf7;
  border-radius: 24px;
  padding: 18px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(248, 251, 255, 0.98));
  box-shadow: 0 14px 32px rgba(24, 52, 88, 0.06);
}

.panel-header,
.workspace-toolbar,
.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.panel-header {
  margin-bottom: 16px;
}

.panel-header h3,
.workspace-toolbar h3,
.section-head h4 {
  margin: 0;
  color: #1f2d3d;
}

.workspace-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.palette-list,
.structure-list,
.inspector-form,
.approval-config,
.option-list,
.tester-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.palette-item,
.structure-card {
  padding: 14px;
  border-radius: 18px;
  border: 1px solid #dde6f3;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: all 0.2s ease;
}

.palette-item {
  width: 100%;
}

.palette-item:hover,
.structure-card:hover,
.structure-card.active {
  border-color: #4b7cff;
  box-shadow: 0 12px 24px rgba(75, 124, 255, 0.12);
}

.palette-item strong,
.structure-copy strong {
  display: block;
  color: #1f2d3d;
}

.palette-item span {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  color: #7c8ba1;
}

.canvas-stage {
  border: 1px solid #e6edf7;
  border-radius: 20px;
  padding: 16px;
  background: linear-gradient(180deg, #ffffff, #fbfdff);
}

.mode-chip {
  display: inline-flex;
  align-items: center;
  height: 28px;
  padding: 0 12px;
  border-radius: 999px;
  background: rgba(75, 124, 255, 0.1);
  color: #3567ef;
  font-size: 12px;
  font-weight: 600;
}

.canvas-form-grid,
.canvas-sheet {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-top: 16px;
}

.canvas-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 100%;
  padding: 14px;
  border-radius: 18px;
  border: 1px solid #dde6f3;
  background: #fff;
  cursor: pointer;
  transition: all 0.2s ease;
}

.canvas-card:hover,
.canvas-card.active {
  border-color: #4b7cff;
  box-shadow: 0 12px 24px rgba(75, 124, 255, 0.12);
}

.canvas-card.hidden {
  opacity: 0.6;
}

.field-canvas-card {
  min-height: 220px;
}

.canvas-card-toolbar,
.canvas-card-meta,
.canvas-card-actions,
.canvas-card-tags,
.canvas-footer {
  display: flex;
  align-items: center;
  gap: 10px;
}

.canvas-card-toolbar,
.canvas-footer {
  justify-content: space-between;
}

.canvas-card-meta {
  min-width: 0;
  flex: 1;
}

.canvas-card-meta strong,
.canvas-card-meta span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.canvas-card-meta strong {
  color: #1f2d3d;
}

.canvas-card-meta span {
  font-size: 12px;
  color: #7c8ba1;
}

.drag-handle {
  color: #9aa7ba;
  font-weight: 700;
  letter-spacing: 1px;
  cursor: grab;
}

.canvas-card-actions {
  justify-content: flex-end;
  flex-wrap: wrap;
}

.canvas-card-tags {
  flex-wrap: wrap;
}

.canvas-card-preview {
  flex: 1;
  padding: 12px;
  border-radius: 14px;
  background: #f8fbff;
  border: 1px solid #edf2fb;
}

.canvas-card-preview :deep(.renderer-form .el-form-item),
.canvas-card-preview :deep(.table-layout-row) {
  margin-bottom: 0;
}

.canvas-card-preview :deep(.el-input__wrapper),
.canvas-card-preview :deep(.el-textarea__inner),
.canvas-card-preview :deep(.el-select__wrapper),
.canvas-card-preview :deep(.el-input-number),
.canvas-card-preview :deep(.el-date-editor.el-input),
.canvas-card-preview :deep(.el-date-editor) {
  pointer-events: none;
}

.canvas-footer {
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px dashed #dde6f3;
  color: #7c8ba1;
  font-size: 12px;
}

.required-mark {
  color: #ff5a5f;
  margin-right: 4px;
}

.canvas-sheet-toolbar,
.sheet-block-index,
.sheet-column-head,
.sheet-column-order,
.sheet-column-status,
.sheet-column-tools,
.sheet-column-foot {
  display: flex;
  align-items: center;
  gap: 10px;
}

.canvas-sheet-toolbar {
  justify-content: space-between;
  padding: 14px 16px;
  border: 1px solid #e4ecf8;
  border-radius: 18px;
  background: linear-gradient(180deg, #fbfdff, #f5f8ff);
}

.canvas-sheet-copy {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.canvas-sheet-copy strong {
  color: #1f2d3d;
}

.canvas-sheet-copy p {
  margin: 0;
  color: #7c8ba1;
  line-height: 1.6;
}

.sheet-scroll {
  overflow-x: auto;
  padding-bottom: 4px;
}

.sheet-block {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sheet-block + .sheet-block {
  margin-top: 14px;
}

.sheet-block-index {
  justify-content: space-between;
  padding: 0 2px;
  color: #7c8ba1;
  font-size: 12px;
}

.sheet-grid {
  display: grid;
  gap: 12px;
  align-items: stretch;
  min-width: max-content;
}

.sheet-column {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 240px;
  padding: 14px 14px 12px;
  border: 1px solid #d7e4f8;
  border-radius: 18px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.98), rgba(245, 249, 255, 0.98));
  box-shadow: 0 8px 24px rgba(33, 60, 105, 0.08);
  cursor: pointer;
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.sheet-column:hover,
.sheet-column.active {
  border-color: #4b7cff;
  box-shadow: 0 14px 28px rgba(75, 124, 255, 0.16);
  transform: translateY(-1px);
}

.sheet-column.hidden {
  opacity: 0.58;
}

.sheet-column-head {
  align-items: flex-start;
  padding-right: 12px;
}

.sheet-column-order {
  flex: 0 0 auto;
  font-size: 12px;
  color: #7c8ba1;
}

.sheet-column-copy {
  min-width: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.sheet-column-copy strong,
.sheet-column-copy span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sheet-column-copy strong {
  color: #1f2d3d;
  font-size: 15px;
}

.sheet-column-copy span {
  color: #8b98ab;
  font-size: 12px;
}

.sheet-column-status {
  flex-wrap: wrap;
  justify-content: flex-end;
}

.sheet-column-resizer {
  position: absolute;
  top: 10px;
  right: 4px;
  width: 8px;
  height: calc(100% - 20px);
  border: 0;
  background: transparent;
  cursor: col-resize;
}

.sheet-column-resizer::before {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 3px;
  width: 2px;
  border-radius: 999px;
  background: linear-gradient(180deg, rgba(75, 124, 255, 0), rgba(75, 124, 255, 0.55), rgba(75, 124, 255, 0));
}

.sheet-column-tools {
  flex-wrap: wrap;
  padding: 10px 12px;
  border-radius: 14px;
  background: rgba(244, 247, 253, 0.92);
}

.sheet-column-preview {
  flex: 1;
  padding: 12px;
  border: 1px solid #e8eef9;
  border-radius: 14px;
  background: #fff;
}

.sheet-column-preview :deep(.table-layout-head),
.sheet-column-preview :deep(.field-tip) {
  display: none;
}

.sheet-column-preview :deep(.preview-table),
.sheet-column-preview :deep(.table-layout-row),
.sheet-column-preview :deep(.table-layout-body) {
  display: block;
}

.sheet-column-preview :deep(.table-layout-body-cell) {
  min-height: auto;
  padding: 0;
  border: 0;
  background: transparent;
}

.sheet-column-preview :deep(.el-input__wrapper),
.sheet-column-preview :deep(.el-textarea__inner),
.sheet-column-preview :deep(.el-select__wrapper),
.sheet-column-preview :deep(.el-input-number),
.sheet-column-preview :deep(.el-date-editor.el-input),
.sheet-column-preview :deep(.el-date-editor) {
  pointer-events: none;
}

.sheet-column-foot {
  justify-content: space-between;
  color: #7c8ba1;
  font-size: 12px;
}

.inspector-panel :deep(.el-tabs__nav-wrap::after) {
  background-color: #edf2fb;
}

.inspector-tabs {
  min-height: 100%;
}

.full-width {
  width: 100%;
}

.approval-config p,
.field-tip {
  margin: 0;
  font-size: 12px;
  color: #7c8ba1;
}

.tester-actions {
  justify-content: flex-end;
}

@media (max-width: 1440px) {
  .studio-shell {
    grid-template-columns: 220px minmax(0, 1fr) 320px;
  }
}

@media (max-width: 1200px) {
  .studio-shell {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 900px) {
  .page-hero {
    flex-direction: column;
  }

  .workspace-toolbar,
  .section-head,
  .panel-header,
  .canvas-card-toolbar,
  .canvas-footer,
  .canvas-sheet-toolbar {
    flex-direction: column;
  }

  .sheet-grid {
    grid-template-columns: minmax(220px, 1fr) !important;
  }
}
</style>
