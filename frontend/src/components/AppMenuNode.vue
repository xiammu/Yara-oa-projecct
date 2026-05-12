<template>
  <el-sub-menu v-if="hasChildren" :index="node.key">
    <template #title>{{ node.name }}</template>
    <AppMenuNode
      v-for="child in node.children"
      :key="child.key"
      :node="child"
    />
  </el-sub-menu>
  <el-menu-item v-else :index="node.path">
    {{ node.name }}
  </el-menu-item>
</template>

<script lang="ts">
import { computed, defineComponent, type PropType } from 'vue'

export type SidebarMenuNode = {
  key: string
  name: string
  path: string
  children: SidebarMenuNode[]
}

export default defineComponent({
  name: 'AppMenuNode',
  props: {
    node: {
      type: Object as PropType<SidebarMenuNode>,
      required: true
    }
  },
  setup(props) {
    const hasChildren = computed(() => Array.isArray(props.node.children) && props.node.children.length > 0)
    return {
      hasChildren
    }
  }
})
</script>
