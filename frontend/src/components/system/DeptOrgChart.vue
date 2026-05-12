<template>
  <div class="dept-org-chart">
    <div
      class="org-root-dropzone"
      @dragover.prevent
      @drop.prevent="emit('root-drop', draggingId)"
    >
      拖拽到这里可移动为顶级部门
    </div>

    <div v-if="!nodes.length" class="org-empty">
      暂无组织架构数据
    </div>

    <div v-else class="org-chart-list">
      <DeptOrgChartNode
        v-for="node in nodes"
        :key="node.id"
        :node="node"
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
</template>

<script setup lang="ts">
import DeptOrgChartNode from './DeptOrgChartNode.vue'

defineProps<{
  nodes: any[]
  collapsedIds: number[]
  draggingId: number | null
}>()

const emit = defineEmits<{
  (e: 'toggle', id: number): void
  (e: 'edit', node: any): void
  (e: 'create-child', node: any): void
  (e: 'move', payload: { dragId: number | null; targetId: number }): void
  (e: 'drag-start', id: number): void
  (e: 'root-drop', dragId: number | null): void
}>()
</script>

<style scoped>
.dept-org-chart {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.org-root-dropzone {
  padding: 14px 16px;
  border: 1px dashed #bcd0f5;
  border-radius: 16px;
  background: linear-gradient(135deg, #fbfdff, #f4f8ff 72%);
  color: #5972a6;
  text-align: center;
}

.org-empty {
  padding: 48px 16px;
  text-align: center;
  color: #8a94a6;
}

.org-chart-list {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: center;
  gap: 24px;
}
</style>
