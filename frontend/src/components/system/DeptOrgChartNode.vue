<template>
  <div class="dept-org-node">
    <div
      class="dept-node-card"
      :class="{ dragging: draggingId === node.id }"
      draggable="true"
      @dragstart="emit('drag-start', node.id)"
      @dragend="emit('drag-start', 0)"
      @dragover.prevent
      @drop.stop="emit('move', { dragId: draggingId, targetId: node.id })"
    >
      <div class="dept-node-head">
        <button
          v-if="hasChildren"
          type="button"
          class="collapse-button"
          @click.stop="emit('toggle', node.id)"
        >
          {{ collapsed ? '+' : '-' }}
        </button>
        <span v-else class="collapse-placeholder" />
        <div class="dept-node-copy">
          <strong>
            <span class="node-type-icon" :class="node.orgCategory === 'EXTERNAL' ? 'node-type-external' : 'node-type-internal'">
              {{ node.orgCategory === 'EXTERNAL' ? '外' : '内' }}
            </span>
            {{ node.name }}
          </strong>
          <span>{{ node.orgCategory === 'EXTERNAL' ? `对接人：${node.externalContactName || '-'}` : `负责人：${node.leaderName || '-'}` }}</span>
        </div>
      </div>

      <div class="dept-node-meta">
        <el-tag size="small" :type="node.orgCategory === 'EXTERNAL' ? 'warning' : 'primary'" effect="plain">
          {{ node.orgCategory === 'EXTERNAL' ? '外部组织' : '内部组织' }}
        </el-tag>
        <el-tag size="small" :type="node.enabled ? 'success' : 'info'" effect="plain">
          {{ node.enabled ? '启用' : '停用' }}
        </el-tag>
        <el-tag size="small" effect="plain">排序 {{ node.sort || 0 }}</el-tag>
      </div>

      <div class="dept-node-actions">
        <el-button v-if="node.orgCategory !== 'EXTERNAL'" link type="primary" @click.stop="emit('create-child', node)">新增下级</el-button>
        <el-button link type="primary" @click.stop="emit('edit', node)">编辑</el-button>
      </div>
    </div>

    <div v-if="hasChildren && !collapsed" class="dept-node-children">
      <div class="dept-node-connector" />
      <div class="dept-node-children-list">
        <DeptOrgChartNode
          v-for="child in node.children"
          :key="child.id"
          :node="child"
          :collapsed-ids="collapsedIds"
          :dragging-id="draggingId"
          @toggle="emit('toggle', $event)"
          @edit="emit('edit', $event)"
          @create-child="emit('create-child', $event)"
          @move="emit('move', $event)"
          @drag-start="emit('drag-start', $event)"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

defineOptions({ name: 'DeptOrgChartNode' })

const props = defineProps<{
  node: any
  collapsedIds: number[]
  draggingId: number | null
}>()

const emit = defineEmits<{
  (e: 'toggle', id: number): void
  (e: 'edit', node: any): void
  (e: 'create-child', node: any): void
  (e: 'move', payload: { dragId: number | null; targetId: number }): void
  (e: 'drag-start', id: number): void
}>()

const hasChildren = computed(() => Array.isArray(props.node?.children) && props.node.children.length > 0)
const collapsed = computed(() => props.collapsedIds.includes(props.node.id))
</script>

<style scoped>
.dept-org-node {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}

.dept-node-card {
  width: 240px;
  padding: 16px;
  border: 1px solid #dbe5f2;
  border-radius: 18px;
  background: linear-gradient(180deg, #ffffff, #f8fbff);
  box-shadow: 0 12px 28px rgba(25, 65, 138, 0.08);
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.dept-node-card.dragging {
  opacity: 0.58;
}

.dept-node-card:hover {
  border-color: #5b87ff;
  box-shadow: 0 16px 32px rgba(49, 102, 231, 0.16);
  transform: translateY(-2px);
}

.dept-node-head {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.collapse-button,
.collapse-placeholder {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  flex: 0 0 26px;
}

.collapse-button {
  border: 1px solid #b9caeb;
  background: #fff;
  color: #3567ef;
  cursor: pointer;
}

.collapse-placeholder {
  display: inline-block;
}

.dept-node-copy {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.dept-node-copy strong {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #1f2937;
  line-height: 1.4;
}

.node-type-icon {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.node-type-internal {
  color: #1d4ed8;
  background: #dbeafe;
}

.node-type-external {
  color: #b45309;
  background: #fef3c7;
}

.dept-node-copy span {
  color: #6b7280;
  font-size: 13px;
}

.dept-node-meta,
.dept-node-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.dept-node-children {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.dept-node-connector {
  width: 2px;
  height: 18px;
  background: linear-gradient(180deg, #bfd1f3, #dce7fa);
}

.dept-node-children-list {
  display: flex;
  align-items: flex-start;
  justify-content: center;
  gap: 18px;
  flex-wrap: wrap;
}
</style>
