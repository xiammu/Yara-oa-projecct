<template>
  <div class="workflow-page">
    <section class="page-hero">
      <div class="hero-copy">
        <p class="hero-kicker">Workflow Engine</p>
        <h1>{{ isEditorMode ? editorTitle : '流程引擎' }}</h1>
        <p>{{ isEditorMode ? editorDesc : '统一维护审批节点、条件分支、抄送配置和实例追踪，流程发起后会自动复制当时的表单结构与流程图，确保历史单据永久稳定。' }}</p>
      </div>
      <div class="hero-actions">
        <el-button @click="refreshCurrent">{{ isEditorMode ? '刷新页面' : '刷新' }}</el-button>
        <template v-if="isEditorMode">
          <el-button @click="goBack">返回列表</el-button>
          <el-button
            v-if="(editor.id && hasPerm('workflow:update')) || (!editor.id && hasPerm('workflow:create'))"
            type="primary"
            :loading="saving"
            @click="saveProcess"
          >
            {{ editor.id ? '保存流程' : '创建流程' }}
          </el-button>
        </template>
        <el-button v-else-if="hasPerm('workflow:create')" type="primary" @click="createNewProcess">新建流程</el-button>
      </div>
    </section>

    <template v-if="!isEditorMode">
      <section class="summary-grid">
        <article v-for="item in summaryCards" :key="item.label" class="summary-card">
          <span>{{ item.label }}</span>
          <strong>{{ item.value }}</strong>
          <small>{{ item.tip }}</small>
        </article>
      </section>

      <el-tabs v-model="activeTab" class="workflow-tabs">
        <el-tab-pane label="流程设计" name="design">
          <el-card shadow="never" class="table-card">
            <template #header>
              <div class="card-head">
                <div>
                  <h3>流程目录</h3>
                  <p>列表内维护当前租户的流程定义，编辑或新增流程统一进入二级页面处理。</p>
                </div>
              </div>
            </template>

            <el-table
              v-loading="loading.processes"
              :data="processes"
              border
              @row-click="handleProcessRowClick"
            >
              <el-table-column prop="name" label="流程名称" min-width="190" />
              <el-table-column prop="code" label="流程编码" min-width="180" />
              <el-table-column label="业务类型" min-width="140">
                <template #default="{ row }">{{ bizTypeLabel(row.bizType) }}</template>
              </el-table-column>
              <el-table-column prop="formName" label="关联表单" min-width="180" />
              <el-table-column label="节点概况" min-width="180">
                <template #default="{ row }">{{ row.nodeCount }} 个审批节点 / {{ row.conditionCount || 0 }} 个条件节点</template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.enabled ? 'success' : 'info'">
                    {{ row.enabled ? '启用' : '停用' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="updateTime" label="更新时间" min-width="170">
                <template #default="{ row }">{{ formatDateTime(row.updateTime) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="220" fixed="right">
                <template #default="{ row }">
                  <el-button v-if="hasPerm('workflow:update')" link type="primary" @click.stop="openProcessEditor(row.id)">编辑</el-button>
                  <el-button v-if="hasPerm('workflow:update')" link type="warning" @click.stop="toggleStatus(row)">
                    {{ row.enabled ? '停用' : '启用' }}
                  </el-button>
                  <el-button v-if="hasPerm('workflow:delete')" link type="danger" @click.stop="removeProcess(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </el-tab-pane>

        <el-tab-pane label="任务中心" name="tasks">
          <el-card shadow="never" class="table-card">
            <template #header>
              <div class="card-head">
                <div>
                  <h3>审批任务</h3>
                  <p>直接在列表内处理待办与已办任务。</p>
                </div>
                <el-radio-group v-model="taskTab" size="small" @change="loadTasks">
                  <el-radio-button value="TODO">待办</el-radio-button>
                  <el-radio-button value="DONE">已办</el-radio-button>
                </el-radio-group>
              </div>
            </template>

            <el-table v-loading="loading.tasks" :data="tasks" border>
              <el-table-column prop="serialNo" label="流程编号" min-width="150" />
              <el-table-column prop="title" label="标题" min-width="220" />
              <el-table-column prop="nodeName" label="当前节点" min-width="140" />
              <el-table-column prop="status" label="状态" width="110" />
              <el-table-column prop="createTime" label="任务时间" min-width="170">
                <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="220" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openInstance(row.instanceId)">详情</el-button>
                  <template v-if="taskTab === 'TODO'">
                    <el-button v-if="hasPerm('workflow:task:approve')" link type="success" @click="openActionDialog(row, 'approve')">通过</el-button>
                    <el-button v-if="hasPerm('workflow:task:reject')" link type="danger" @click="openActionDialog(row, 'reject')">驳回</el-button>
                  </template>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </el-tab-pane>

        <el-tab-pane label="实例追踪" name="instances">
          <el-card shadow="never" class="table-card">
            <template #header>
              <div class="card-head">
                <div>
                  <h3>流程实例</h3>
                  <p>列表查看真实流转快照、审批轨迹和抄送记录。</p>
                </div>
              </div>
            </template>

            <el-table v-loading="loading.instances" :data="instances" border>
              <el-table-column prop="serialNo" label="流程编号" min-width="150" />
              <el-table-column prop="title" label="标题" min-width="220" />
              <el-table-column label="类型" width="110">
                <template #default="{ row }">
                  <el-tag size="small" :type="row.sourceType === 'RECORD' ? 'success' : 'warning'">
                    {{ row.sourceType === 'RECORD' ? '直接提交' : '审批流程' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="bizType" label="业务类型" width="140">
                <template #default="{ row }">{{ bizTypeLabel(row.bizType) }}</template>
              </el-table-column>
              <el-table-column prop="starterName" label="发起人" width="120" />
              <el-table-column prop="currentNodeName" label="当前节点" min-width="140" />
              <el-table-column prop="status" label="状态" width="110" />
              <el-table-column prop="pendingCount" label="待处理数" width="110" />
              <el-table-column prop="startTime" label="发起时间" min-width="170">
                <template #default="{ row }">{{ formatDateTime(row.startTime) }}</template>
              </el-table-column>
              <el-table-column prop="finishTime" label="完成时间" min-width="170">
                <template #default="{ row }">{{ formatDateTime(row.finishTime) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="120" fixed="right">
                <template #default="{ row }">
                  <el-button v-if="row.sourceType !== 'RECORD'" link type="primary" @click="openInstance(row.id)">详情</el-button>
                  <el-tag v-else size="small" type="success">已入库</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </el-card>
        </el-tab-pane>
      </el-tabs>
    </template>

    <template v-else>
      <div class="editor-layout">
        <el-card shadow="never" class="editor-card">
          <template #header>
            <div class="card-head">
              <div>
                <h3>{{ editor.id ? '流程基础信息' : '新建流程' }}</h3>
                <p>支持顺序审批、条件路由、会签/或签审批和节点级抄送。</p>
              </div>
            </div>
          </template>

          <el-form label-width="88px">
            <div class="base-grid">
              <el-form-item label="流程名称" required>
                <el-input v-model="editor.name" maxlength="100" />
              </el-form-item>
              <el-form-item label="流程编码" required>
                <el-input v-model="editor.code" maxlength="64" />
              </el-form-item>
              <el-form-item label="关联表单" required>
                <el-select v-model="editor.formId" class="full-width">
                  <el-option
                    v-for="item in lookup.forms"
                    :key="item.id"
                    :label="`${item.name} / ${item.code}（ID:${item.id}）`"
                    :value="item.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="业务类型" required>
                <el-select v-model="editor.bizType" class="full-width">
                  <el-option v-for="item in lookup.bizTypes" :key="item.value" :label="item.label" :value="item.value" />
                </el-select>
              </el-form-item>
              <el-form-item label="启用状态">
                <el-switch v-model="editor.enabled" />
              </el-form-item>
              <el-form-item label="流程说明" class="wide">
                <el-input v-model="editor.description" type="textarea" :rows="3" maxlength="500" show-word-limit />
              </el-form-item>
            </div>
          </el-form>
        </el-card>

        <div class="designer-grid">
          <section class="panel-card">
            <div class="panel-head">
              <strong>节点面板</strong>
              <span>按需插入审批节点或条件分支</span>
            </div>
            <div class="palette-grid single-column">
              <button type="button" class="palette-item" @click="appendApprovalNode('ROLE')">
                <strong>角色审批</strong>
                <span>适合部门负责人、财务、人事等角色</span>
              </button>
              <button type="button" class="palette-item" @click="appendApprovalNode('USER')">
                <strong>指定用户审批</strong>
                <span>适合固定审批人场景</span>
              </button>
              <button type="button" class="palette-item" @click="appendApprovalNode('DEPT_MANAGER')">
                <strong>部门主管审批</strong>
                <span>自动匹配发起人所属部门负责人</span>
              </button>
              <button type="button" class="palette-item" @click="appendApprovalNode('MULTI_LEVEL_DEPT_MANAGER')">
                <strong>连续多级主管</strong>
                <span>向上递归匹配多级部门负责人</span>
              </button>
              <button type="button" class="palette-item" @click="appendApprovalNode('INITIATOR')">
                <strong>发起人确认</strong>
                <span>适合流程结束前自检确认</span>
              </button>
              <button type="button" class="palette-item accent" @click="appendConditionNode">
                <strong>条件分支</strong>
                <span>根据表单字段自动切换审批路线</span>
              </button>
            </div>
          </section>

          <section class="panel-card">
            <div class="panel-head">
              <strong>节点编排</strong>
              <span>{{ editor.nodes.length }} 个节点，开始与结束节点由系统自动补齐</span>
            </div>

            <el-empty v-if="!editor.nodes.length" description="请先添加节点" :image-size="80" />

            <div v-else class="node-list">
              <div
                v-for="(node, index) in editor.nodes"
                :key="node.nodeKey"
                class="node-item"
                :class="{ active: currentNodeIndex === index }"
                @click="currentNodeIndex = index"
              >
                <div class="node-head">
                  <div>
                    <strong>{{ node.nodeName }}</strong>
                    <p>{{ nodeTypeLabel(node.nodeType) }} · {{ nodeSummary(node) }}</p>
                  </div>
                  <el-tag size="small" :type="node.nodeType === 'CONDITION' ? 'info' : 'warning'">第 {{ index + 1 }} 步</el-tag>
                </div>
                <div class="node-route">{{ nodeRouteLabel(node) }}</div>
                <div class="node-actions">
                  <el-button link type="primary" @click.stop="moveNode(index, -1)">上移</el-button>
                  <el-button link type="primary" @click.stop="moveNode(index, 1)">下移</el-button>
                  <el-button link type="danger" @click.stop="removeNode(index)">删除</el-button>
                </div>
              </div>
            </div>
          </section>

          <section class="panel-card">
            <div class="panel-head">
              <strong>节点属性</strong>
              <span>{{ currentNode ? '修改当前节点配置' : '请选择一个节点' }}</span>
            </div>

            <el-empty v-if="!currentNode" description="请选择流程节点" :image-size="72" />

            <el-form v-else label-position="top" class="property-form">
              <el-form-item label="节点名称" required>
                <el-input v-model="currentNode.nodeName" maxlength="100" />
              </el-form-item>

              <template v-if="currentNode.nodeType === 'APPROVAL'">
                <el-form-item label="审批类型" required>
                  <el-select v-model="currentNode.approverType" class="full-width">
                    <el-option v-for="item in lookup.approverTypes" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </el-form-item>
                <el-form-item label="审批方式" required>
                  <el-select v-model="currentNode.approvalMode" class="full-width">
                    <el-option v-for="item in lookup.approvalModes" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </el-form-item>
                <el-form-item v-if="currentNode.approverType === 'USER'" label="指定审批人" required>
                  <el-select v-model="currentNode.approverUserId" class="full-width" filterable clearable>
                    <el-option
                      v-for="user in lookup.users"
                      :key="user.id"
                      :label="`${user.name} / ${user.deptName}（ID:${user.id}）`"
                      :value="user.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item v-if="currentNode.approverType === 'ROLE'" label="指定角色" required>
                  <el-select v-model="currentNode.approverRoleId" class="full-width" clearable>
                    <el-option v-for="role in lookup.roles" :key="role.id" :label="`${role.name}（ID:${role.id}）`" :value="role.id" />
                  </el-select>
                </el-form-item>
                <el-form-item v-if="currentNode.approverType === 'DEPT'" label="指定部门" required>
                  <el-tree-select
                    v-model="currentNode.approverDeptId"
                    :data="lookup.depts"
                    node-key="id"
                    clearable
                    check-strictly
                    default-expand-all
                    class="full-width"
                    :props="{ label: 'name', children: 'children', value: 'id' }"
                    placeholder="留空则优先取项目所属部门，其次发起人部门"
                  />
                </el-form-item>
                <el-form-item v-if="currentNode.approverType === 'DEPT_MANAGER'" label="审批规则">
                  <el-alert
                    title="系统将按发起人所属部门，自动匹配该部门负责人。"
                    type="info"
                    :closable="false"
                    show-icon
                  />
                </el-form-item>
                <el-form-item v-if="currentNode.approverType === 'MULTI_LEVEL_DEPT_MANAGER'" label="主管级数" required>
                  <el-input-number v-model="currentNode.approverLevel" :min="1" :max="10" class="full-width" />
                  <div class="field-tip">会从发起人所属部门开始，向上递归解析 {{ currentNode.approverLevel || 1 }} 级负责人。</div>
                </el-form-item>
                <el-form-item label="下一节点" required>
                  <el-select v-model="currentNode.nextNodeKey" class="full-width">
                    <el-option v-for="item in nodeTargetOptions(currentNode.nodeKey)" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </el-form-item>
                <el-form-item label="抄送人员">
                  <el-select
                    v-model="currentNode.ccUserIds"
                    class="full-width"
                    clearable
                    filterable
                    multiple
                    collapse-tags
                    collapse-tags-tooltip
                  >
                    <el-option
                      v-for="user in lookup.users"
                      :key="user.id"
                      :label="`${user.name} / ${user.deptName}（ID:${user.id}）`"
                      :value="user.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="抄送角色">
                  <el-select
                    v-model="currentNode.ccRoleIds"
                    class="full-width"
                    clearable
                    multiple
                    collapse-tags
                    collapse-tags-tooltip
                  >
                    <el-option v-for="role in lookup.roles" :key="role.id" :label="`${role.name}（ID:${role.id}）`" :value="role.id" />
                  </el-select>
                </el-form-item>
                <el-form-item label="抄送部门">
                  <el-tree-select
                    v-model="currentNode.ccDeptIds"
                    class="full-width"
                    :data="lookup.depts"
                    multiple
                    show-checkbox
                    node-key="id"
                    check-strictly
                    default-expand-all
                    clearable
                    :props="{ label: 'name', children: 'children', value: 'id' }"
                  />
                </el-form-item>
              </template>

              <template v-else>
                <div class="branch-section">
                  <div class="branch-head">
                    <strong>条件分支</strong>
                    <el-button link type="primary" @click="appendBranch">新增分支</el-button>
                  </div>

                  <div v-for="(branch, index) in currentNode.branches" :key="branch.branchKey" class="branch-card">
                    <div class="branch-actions">
                      <strong>分支 {{ index + 1 }}</strong>
                      <el-button link type="danger" @click="removeBranch(index)">删除</el-button>
                    </div>
                    <el-input v-model="branch.branchName" maxlength="100" placeholder="分支名称，例如 大于3天" />
                    <el-select v-model="branch.fieldKey" class="full-width" placeholder="请选择字段">
                      <el-option
                        v-for="field in conditionFieldOptions"
                        :key="field.fieldKey"
                        :label="`${field.label} / ${field.fieldKey}`"
                        :value="field.fieldKey"
                      />
                    </el-select>
                    <div class="branch-grid">
                      <el-select v-model="branch.operator" class="full-width">
                        <el-option
                          v-for="item in lookup.conditionOperators"
                          :key="item.value"
                          :label="item.label"
                          :value="item.value"
                        />
                      </el-select>
                      <el-input v-model="branch.compareValue" placeholder="请输入比较值" />
                    </div>
                    <el-select v-model="branch.nextNodeKey" class="full-width" placeholder="请选择命中后节点">
                      <el-option v-for="item in nodeTargetOptions(currentNode.nodeKey)" :key="item.value" :label="item.label" :value="item.value" />
                    </el-select>
                  </div>

                  <el-empty v-if="!currentNode.branches.length" description="至少配置一个条件分支" :image-size="64" />
                </div>

                <el-form-item label="默认流向" required>
                  <el-select v-model="currentNode.defaultNextNodeKey" class="full-width">
                    <el-option v-for="item in nodeTargetOptions(currentNode.nodeKey)" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </el-form-item>
              </template>

              <el-form-item label="备注说明">
                <el-input v-model="currentNode.remark" type="textarea" :rows="3" maxlength="255" show-word-limit />
              </el-form-item>
            </el-form>
          </section>
        </div>

        <el-card shadow="never" class="preview-card">
          <template #header>
            <div class="card-head">
              <div>
                <h3>流程图预览</h3>
                <p>展示设计中的开始、审批、条件、抄送和结束结构。</p>
              </div>
            </div>
          </template>

          <div class="timeline">
            <div v-for="(step, index) in editorPreview" :key="`${step.nodeKey}-${index}`" class="timeline-item">
              <div class="timeline-dot" :class="String(step.nodeType || '').toLowerCase()">{{ index + 1 }}</div>
              <div class="timeline-main">
                <div class="timeline-title">
                  <strong>{{ step.nodeName }}</strong>
                  <el-tag size="small" :type="step.nodeType === 'APPROVAL' ? 'warning' : step.nodeType === 'CONDITION' ? 'info' : 'success'">
                    {{ nodeTypeLabel(step.nodeType) }}
                  </el-tag>
                </div>
                <p>{{ step.summary }}</p>
                <div v-if="step.ccTargets?.length" class="timeline-extra">抄送：{{ step.ccTargets.join('、') }}</div>
              </div>
            </div>
          </div>
        </el-card>
      </div>
    </template>

    <el-dialog v-model="actionDialogVisible" :title="actionMode === 'approve' ? '审批通过' : '审批驳回'" width="520px">
      <el-input
        v-model="actionComment"
        type="textarea"
        :rows="4"
        :placeholder="actionMode === 'approve' ? '可选填写审批意见' : '请填写驳回原因'"
      />
      <template #footer>
        <el-button @click="actionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="actionLoading" @click="submitAction">确认</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="流程实例详情" size="860px">
      <div v-loading="loading.detail" class="detail-drawer">
        <template v-if="instanceDetail.detail">
          <section class="detail-section summary-panel">
            <div class="summary-item">
              <span>流程编号</span>
              <strong>{{ instanceDetail.detail.serialNo || '-' }}</strong>
            </div>
            <div class="summary-item">
              <span>流程标题</span>
              <strong>{{ instanceDetail.detail.title || '-' }}</strong>
            </div>
            <div class="summary-item">
              <span>当前状态</span>
              <strong>{{ instanceDetail.detail.status || '-' }}</strong>
            </div>
            <div class="summary-item">
              <span>当前节点</span>
              <strong>{{ instanceDetail.detail.currentNodeName || '-' }}</strong>
            </div>
          </section>

          <section class="detail-section">
            <div class="section-head">
              <h4>表单快照</h4>
              <p>展示发起当时复制下来的字段结构和数据。</p>
            </div>
            <DynamicFormRenderer
              :model-value="instanceFormData"
              :fields="instanceDetail.form?.fields || []"
              :mode="instanceDetail.form?.renderMode === 'TABLE' ? 'table' : 'form'"
              :layout="instanceDetail.form?.tableLayout || []"
              :users="lookup.users"
              :depts="lookup.depts"
              disabled
            />
          </section>

          <section class="detail-section">
            <div class="section-head">
              <h4>流程预览快照</h4>
              <p>这里展示实例实际命中的条件路线与节点路径。</p>
            </div>
            <div class="detail-preview-list">
              <article
                v-for="(step, index) in instanceDetail.detail.preview || []"
                :key="`${step.nodeKey}-${index}`"
                class="detail-preview-item"
              >
                <div class="detail-preview-index">{{ index + 1 }}</div>
                <div class="detail-preview-main">
                  <strong>{{ step.nodeName }}</strong>
                  <p>{{ step.summary || '-' }}</p>
                  <div v-if="step.ccTargets?.length" class="detail-preview-extra">抄送：{{ step.ccTargets.join('、') }}</div>
                </div>
              </article>
            </div>
          </section>

          <section class="detail-section">
            <div class="section-head">
              <h4>审批轨迹</h4>
              <p>按照节点执行顺序展示所有处理动作。</p>
            </div>
            <el-timeline>
              <el-timeline-item
                v-for="task in instanceDetail.tasks || []"
                :key="task.id"
                :timestamp="formatDateTime(task.handledTime || task.createTime)"
              >
                <div class="task-line">
                  <strong>{{ task.nodeName }}</strong>
                  <span>{{ task.assigneeUserName || task.assigneeRoleName || '-' }} · {{ task.status }}</span>
                  <p>{{ task.comment || '暂无审批意见' }}</p>
                </div>
              </el-timeline-item>
            </el-timeline>
          </section>

          <section class="detail-section">
            <div class="section-head">
              <h4>抄送记录</h4>
              <p>抄送节点到达时生成通知记录，不影响流程流转。</p>
            </div>
            <el-empty v-if="!(instanceDetail.ccRecords || []).length" description="暂无抄送记录" :image-size="72" />
            <el-table v-else :data="instanceDetail.ccRecords || []" border>
              <el-table-column prop="nodeName" label="所属节点" min-width="160" />
              <el-table-column prop="recipientUserName" label="接收人" min-width="120" />
              <el-table-column prop="sourceType" label="来源类型" width="100" />
              <el-table-column prop="sourceName" label="来源" min-width="140" />
              <el-table-column prop="status" label="状态" width="100" />
              <el-table-column prop="notifiedTime" label="通知时间" min-width="170">
                <template #default="{ row }">{{ formatDateTime(row.notifiedTime) }}</template>
              </el-table-column>
            </el-table>
          </section>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { hasPerm } from '@/utils/auth'
import DynamicFormRenderer from '@/components/workflow/DynamicFormRenderer.vue'

type ConditionBranch = {
  branchKey: string
  branchName: string
  fieldKey: string
  operator: string
  compareValue: string
  nextNodeKey: string
  sort: number
}

type ProcessNode = {
  nodeKey: string
  nodeName: string
  nodeType: 'APPROVAL' | 'CONDITION'
  approverType: string
  approverUserId?: number
  approverRoleId?: number
  approverDeptId?: number
  approverLevel?: number
  sort: number
  remark: string
  nextNodeKey: string
  approvalMode: string
  ccUserIds: number[]
  ccRoleIds: number[]
  ccDeptIds: number[]
  branches: ConditionBranch[]
  defaultNextNodeKey: string
}

const route = useRoute()
const router = useRouter()

const activeTab = ref('design')
const taskTab = ref('TODO')
const saving = ref(false)
const detailVisible = ref(false)
const actionDialogVisible = ref(false)
const actionLoading = ref(false)
const actionMode = ref<'approve' | 'reject'>('approve')
const actionComment = ref('')
const actionTaskId = ref<number | null>(null)
const currentNodeIndex = ref(0)

const loading = reactive({
  processes: false,
  tasks: false,
  instances: false,
  detail: false
})

const lookup = reactive({
  forms: [] as any[],
  users: [] as any[],
  roles: [] as any[],
  depts: [] as any[],
  bizTypes: [] as any[],
  approverTypes: [] as any[],
  approvalModes: [] as any[],
  conditionOperators: [] as any[]
})

const processes = ref<any[]>([])
const tasks = ref<any[]>([])
const instances = ref<any[]>([])
const instanceDetail = ref<any>({})

const editor = reactive({
  id: null as number | null,
  formId: undefined as number | undefined,
  name: '',
  code: '',
  bizType: 'GENERAL',
  enabled: true,
  description: '',
  nodes: [] as ProcessNode[]
})

const isEditorMode = computed(() => route.name === 'WorkflowCreate' || route.name === 'WorkflowEdit')
const editorTitle = computed(() => (editor.id ? '编辑流程' : '新建流程'))
const editorDesc = computed(() => '编辑或新增流程已调整为二级页面打开，便于专注处理节点编排、条件分支与抄送配置。')

const currentNode = computed(() => editor.nodes[currentNodeIndex.value] || null)
const instanceFormData = computed(() => instanceDetail.value?.detail?.data || instanceDetail.value?.record?.data || {})
const currentForm = computed(() => lookup.forms.find(item => item.id === editor.formId) || null)
const conditionFieldOptions = computed(() =>
  (currentForm.value?.fields || []).filter((field: any) => ['NUMBER', 'AMOUNT', 'SELECT', 'RADIO'].includes(field.controlType))
)

const summaryCards = computed(() => [
  { label: '流程定义', value: processes.value.length, tip: '当前租户可维护流程' },
  { label: '启用流程', value: processes.value.filter(item => item.enabled).length, tip: '可直接发起审批' },
  { label: '待办任务', value: tasks.value.filter(item => item.status === 'PENDING').length, tip: '当前用户待处理' },
  { label: '流程实例', value: instances.value.length, tip: '可见的历史实例' }
])

const editorPreview = computed(() => {
  const list = [{ nodeKey: 'START', nodeName: '发起人', nodeType: 'START', summary: '提交审批', ccTargets: [] as string[] }]
  editor.nodes.forEach(node => {
    list.push({
      nodeKey: node.nodeKey,
      nodeName: node.nodeName,
      nodeType: node.nodeType,
      summary: nodeSummary(node),
      ccTargets: ccTargetLabels(node)
    })
  })
  list.push({ nodeKey: 'END', nodeName: '结束', nodeType: 'END', summary: '流程结束', ccTargets: [] as string[] })
  return list
})

const resetEditor = () => {
  editor.id = null
  editor.formId = lookup.forms[0]?.id
  editor.name = ''
  editor.code = ''
  editor.bizType = 'GENERAL'
  editor.enabled = true
  editor.description = ''
  editor.nodes = [createApprovalNode('ROLE')]
  currentNodeIndex.value = 0
}

const createApprovalNode = (approverType: string): ProcessNode => ({
  nodeKey: `node_${Date.now()}_${editor.nodes.length + 1}`,
  nodeName: approverType === 'ROLE'
    ? '角色审批'
    : approverType === 'USER'
      ? '指定审批'
      : approverType === 'DEPT'
        ? '部门审批'
        : approverType === 'DEPT_MANAGER'
          ? '部门主管审批'
          : approverType === 'MULTI_LEVEL_DEPT_MANAGER'
            ? '连续多级主管'
            : '发起人确认',
  nodeType: 'APPROVAL',
  approverType,
  approverUserId: approverType === 'USER' ? lookup.users[0]?.id : undefined,
  approverRoleId: approverType === 'ROLE' ? lookup.roles[0]?.id : undefined,
  approverDeptId: undefined,
  approverLevel: approverType === 'MULTI_LEVEL_DEPT_MANAGER' ? 2 : 1,
  sort: editor.nodes.length + 1,
  remark: '',
  nextNodeKey: 'END',
  approvalMode: 'ANY_ONE',
  ccUserIds: [],
  ccRoleIds: [],
  ccDeptIds: [],
  branches: [],
  defaultNextNodeKey: 'END'
})

const createConditionNode = (): ProcessNode => ({
  nodeKey: `node_${Date.now()}_${editor.nodes.length + 1}`,
  nodeName: '条件分支',
  nodeType: 'CONDITION',
  approverType: 'INITIATOR',
  sort: editor.nodes.length + 1,
  remark: '',
  nextNodeKey: '',
  approvalMode: 'ANY_ONE',
  ccUserIds: [],
  ccRoleIds: [],
  ccDeptIds: [],
  branches: [createBranch()],
  defaultNextNodeKey: 'END'
})

const createBranch = (): ConditionBranch => ({
  branchKey: `branch_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`,
  branchName: `分支${(currentNode.value?.branches?.length || 0) + 1}`,
  fieldKey: conditionFieldOptions.value[0]?.fieldKey || '',
  operator: lookup.conditionOperators[0]?.value || '>',
  compareValue: '',
  nextNodeKey: 'END',
  sort: (currentNode.value?.branches?.length || 0) + 1
})

const normalizeNodeTargets = () => {
  const nextKeys = editor.nodes.map(node => node.nodeKey)
  editor.nodes.forEach((node, index) => {
    node.sort = index + 1
    if (node.nodeType === 'APPROVAL') {
      if (!node.nextNodeKey || (!nextKeys.includes(node.nextNodeKey) && node.nextNodeKey !== 'END')) {
        node.nextNodeKey = nextKeys[index + 1] || 'END'
      }
    } else {
      if (!node.defaultNextNodeKey || (!nextKeys.includes(node.defaultNextNodeKey) && node.defaultNextNodeKey !== 'END')) {
        node.defaultNextNodeKey = nextKeys[index + 1] || 'END'
      }
      node.branches.forEach((branch, branchIndex) => {
        branch.sort = branchIndex + 1
        if (!branch.nextNodeKey || (!nextKeys.includes(branch.nextNodeKey) && branch.nextNodeKey !== 'END')) {
          branch.nextNodeKey = nextKeys[index + 1] || 'END'
        }
      })
    }
  })
}

const normalizeDetail = (detail: any) => {
  editor.id = detail.id ?? null
  editor.formId = detail.formId || lookup.forms[0]?.id
  editor.name = detail.name || ''
  editor.code = detail.code || ''
  editor.bizType = detail.bizType || 'GENERAL'
  editor.enabled = detail.enabled !== false
  editor.description = detail.description || ''
  editor.nodes = (detail.nodes || []).map((node: any, index: number) => ({
    nodeKey: node.nodeKey || `node_${index + 1}`,
    nodeName: node.nodeName || `节点${index + 1}`,
    nodeType: node.nodeType || 'APPROVAL',
    approverType: node.approverType || 'ROLE',
    approverUserId: node.approverUserId || undefined,
    approverRoleId: node.approverRoleId || undefined,
    approverDeptId: node.approverDeptId || undefined,
    approverLevel: Number(node.approverLevel || 1),
    sort: Number(node.sort || index + 1),
    remark: node.remark || '',
    nextNodeKey: node.nextNodeKey || 'END',
    approvalMode: node.approvalMode || 'ANY_ONE',
    ccUserIds: node.ccUserIds || [],
    ccRoleIds: node.ccRoleIds || [],
    ccDeptIds: node.ccDeptIds || [],
    branches: (node.branches || []).map((branch: any, branchIndex: number) => ({
      branchKey: branch.branchKey || `branch_${index + 1}_${branchIndex + 1}`,
      branchName: branch.branchName || `分支${branchIndex + 1}`,
      fieldKey: branch.fieldKey || '',
      operator: branch.operator || '=',
      compareValue: branch.compareValue || '',
      nextNodeKey: branch.nextNodeKey || 'END',
      sort: Number(branch.sort || branchIndex + 1)
    })),
    defaultNextNodeKey: node.defaultNextNodeKey || 'END'
  }))
  normalizeNodeTargets()
  currentNodeIndex.value = 0
}

const loadLookup = async () => {
  const res = await request.get('/api/processes/lookup')
  const data = res?.data?.data || {}
  lookup.forms = data.forms || []
  lookup.users = data.users || []
  lookup.roles = data.roles || []
  lookup.depts = data.depts || []
  lookup.approverTypes = data.approverTypes || []
  lookup.approvalModes = data.approvalModes || []
  lookup.conditionOperators = data.conditionOperators || []
  lookup.bizTypes = [
    { value: 'GENERAL', label: '通用流程' },
    { value: 'LEAVE', label: '请假审批' },
    { value: 'OVERTIME', label: '加班审批' },
    { value: 'EXPENSE', label: '报销审批' },
    { value: 'SAFETY_CHECK', label: '安全检查' },
    { value: 'HAZARD_RECTIFY', label: '隐患整改' },
    { value: 'MATERIAL_REVIEW', label: '材料报审' }
  ]
}

const loadProcesses = async () => {
  loading.processes = true
  try {
    const res = await request.get('/api/processes')
    processes.value = res?.data?.data?.list || []
  } finally {
    loading.processes = false
  }
}

const loadTasks = async () => {
  loading.tasks = true
  try {
    const res = await request.get('/api/workflow/tasks', { params: { tab: taskTab.value } })
    tasks.value = res?.data?.data?.list || []
  } finally {
    loading.tasks = false
  }
}

const loadInstances = async () => {
  loading.instances = true
  try {
    const res = await request.get('/api/workflow/instances')
    instances.value = res?.data?.data?.list || []
  } finally {
    loading.instances = false
  }
}

const selectProcess = async (id: number) => {
  const res = await request.get(`/api/processes/${id}`)
  normalizeDetail(res?.data?.data?.detail || {})
}

const loadListPage = async () => {
  await Promise.all([loadProcesses(), loadTasks(), loadInstances()])
}

const loadEditorPage = async () => {
  await loadProcesses()
  const processId = Number(route.params.id || 0)
  if (processId) {
    await selectProcess(processId)
    return
  }
  resetEditor()
}

const refreshCurrent = async () => {
  await loadLookup()
  if (isEditorMode.value) {
    await loadEditorPage()
    return
  }
  await loadListPage()
}

const syncPageState = async () => {
  await refreshCurrent()
}

const openProcessEditor = (id: number) => {
  router.push(`/system/workflow/${id}/edit`)
}

const handleProcessRowClick = (row: any) => {
  if (!hasPerm('workflow:update')) {
    return
  }
  openProcessEditor(row.id)
}

const createNewProcess = () => {
  router.push('/system/workflow/new')
}

const goBack = () => {
  router.push('/system/workflow')
}

const appendApprovalNode = (approverType: string) => {
  editor.nodes.push(createApprovalNode(approverType))
  normalizeNodeTargets()
  currentNodeIndex.value = editor.nodes.length - 1
}

const appendConditionNode = () => {
  editor.nodes.push(createConditionNode())
  normalizeNodeTargets()
  currentNodeIndex.value = editor.nodes.length - 1
}

const appendBranch = () => {
  if (!currentNode.value || currentNode.value.nodeType !== 'CONDITION') {
    return
  }
  currentNode.value.branches.push(createBranch())
  normalizeNodeTargets()
}

const removeBranch = (index: number) => {
  if (!currentNode.value || currentNode.value.nodeType !== 'CONDITION') {
    return
  }
  currentNode.value.branches.splice(index, 1)
  normalizeNodeTargets()
}

const moveNode = (index: number, offset: number) => {
  const nextIndex = index + offset
  if (nextIndex < 0 || nextIndex >= editor.nodes.length) {
    return
  }
  const [node] = editor.nodes.splice(index, 1)
  editor.nodes.splice(nextIndex, 0, node)
  normalizeNodeTargets()
  currentNodeIndex.value = nextIndex
}

const removeNode = (index: number) => {
  editor.nodes.splice(index, 1)
  normalizeNodeTargets()
  currentNodeIndex.value = Math.max(0, Math.min(currentNodeIndex.value, editor.nodes.length - 1))
}

const nodeTargetOptions = (currentKey?: string) => {
  const options = editor.nodes
    .filter(node => node.nodeKey !== currentKey)
    .map(node => ({
      value: node.nodeKey,
      label: `${node.nodeName} / ${nodeTypeLabel(node.nodeType)}`
    }))
  options.push({ value: 'END', label: '结束' })
  return options
}

const validateEditor = () => {
  if (!editor.name.trim()) {
    return '请输入流程名称'
  }
  if (!editor.code.trim()) {
    return '请输入流程编码'
  }
  if (!editor.formId) {
    return '请选择关联表单'
  }
  if (!editor.nodes.length) {
    return '请至少配置一个流程节点'
  }
  for (const node of editor.nodes) {
    if (!node.nodeName.trim()) {
      return '节点名称不能为空'
    }
    if (node.nodeType === 'APPROVAL') {
      if (node.approverType === 'ROLE' && !node.approverRoleId) {
        return `节点“${node.nodeName}”未选择角色`
      }
      if (node.approverType === 'USER' && !node.approverUserId) {
        return `节点“${node.nodeName}”未选择审批人`
      }
      if (node.approverType === 'DEPT' && node.approverDeptId === 0) {
        return `节点“${node.nodeName}”部门配置无效`
      }
      if (node.approverType === 'MULTI_LEVEL_DEPT_MANAGER' && (!node.approverLevel || node.approverLevel < 1 || node.approverLevel > 10)) {
        return `节点“${node.nodeName}”主管级数无效`
      }
      if (!node.nextNodeKey) {
        return `节点“${node.nodeName}”未配置下一节点`
      }
    } else {
      if (!node.branches.length) {
        return `条件节点“${node.nodeName}”至少需要一个分支`
      }
      for (const branch of node.branches) {
        if (!branch.fieldKey) {
          return `条件节点“${node.nodeName}”存在未选择字段的分支`
        }
        if (!branch.nextNodeKey) {
          return `条件节点“${node.nodeName}”存在未配置流向的分支`
        }
      }
      if (!node.defaultNextNodeKey) {
        return `条件节点“${node.nodeName}”未配置默认流向`
      }
    }
  }
  return ''
}

const saveProcess = async () => {
  const message = validateEditor()
  if (message) {
    ElMessage.warning(message)
    return
  }

  const creating = !editor.id
  saving.value = true
  try {
    normalizeNodeTargets()
    const payload = {
      formId: editor.formId,
      name: editor.name.trim(),
      code: editor.code.trim(),
      bizType: editor.bizType,
      enabled: editor.enabled,
      description: editor.description?.trim() || undefined,
      nodes: editor.nodes.map((node, index) => ({
        nodeKey: node.nodeKey,
        nodeName: node.nodeName.trim(),
        nodeType: node.nodeType,
        approverType: node.nodeType === 'APPROVAL' ? node.approverType : undefined,
        approverUserId: node.nodeType === 'APPROVAL' && node.approverType === 'USER' ? node.approverUserId : undefined,
        approverRoleId: node.nodeType === 'APPROVAL' && node.approverType === 'ROLE' ? node.approverRoleId : undefined,
        approverDeptId: node.nodeType === 'APPROVAL' && node.approverType === 'DEPT' ? node.approverDeptId : undefined,
        approverLevel: node.nodeType === 'APPROVAL' && node.approverType === 'MULTI_LEVEL_DEPT_MANAGER' ? node.approverLevel : undefined,
        sort: index + 1,
        remark: node.remark?.trim() || undefined,
        nextNodeKey: node.nodeType === 'APPROVAL' ? node.nextNodeKey : undefined,
        approvalMode: node.nodeType === 'APPROVAL' ? node.approvalMode : undefined,
        ccUserIds: node.nodeType === 'APPROVAL' ? node.ccUserIds : [],
        ccRoleIds: node.nodeType === 'APPROVAL' ? node.ccRoleIds : [],
        ccDeptIds: node.nodeType === 'APPROVAL' ? node.ccDeptIds : [],
        branches: node.nodeType === 'CONDITION'
          ? node.branches.map((branch, branchIndex) => ({
              branchKey: branch.branchKey,
              branchName: branch.branchName?.trim() || `分支${branchIndex + 1}`,
              fieldKey: branch.fieldKey,
              operator: branch.operator,
              compareValue: branch.compareValue?.trim() || '',
              nextNodeKey: branch.nextNodeKey,
              sort: branchIndex + 1
            }))
          : [],
        defaultNextNodeKey: node.nodeType === 'CONDITION' ? node.defaultNextNodeKey : undefined
      }))
    }

    const res = editor.id
      ? await request.put(`/api/processes/${editor.id}`, payload)
      : await request.post('/api/processes', payload)

    if (res?.data?.code !== 200) {
      ElMessage.error(res?.data?.msg || '保存失败')
      return
    }

    const processId = res?.data?.data?.id || editor.id
    ElMessage.success(creating ? '流程已创建' : '流程已更新')
    await loadProcesses()
    if (processId) {
      if (creating) {
        await router.replace(`/system/workflow/${processId}/edit`)
      } else {
        await selectProcess(processId)
      }
    }
  } finally {
    saving.value = false
  }
}

const toggleStatus = async (row: any) => {
  const res = await request.put(`/api/processes/${row.id}/status`, { enabled: !row.enabled })
  if (res?.data?.code === 200) {
    ElMessage.success('状态已更新')
    await loadProcesses()
    return
  }
  ElMessage.error(res?.data?.msg || '更新失败')
}

const removeProcess = async (row: any) => {
  await ElMessageBox.confirm(`确认删除流程“${row.name}”吗？`, '删除流程', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  const res = await request.delete(`/api/processes/${row.id}`)
  if (res?.data?.code === 200) {
    ElMessage.success('流程已删除')
    await loadProcesses()
    return
  }
  ElMessage.error(res?.data?.msg || '删除失败')
}

const openInstance = async (id: number) => {
  detailVisible.value = true
  loading.detail = true
  try {
    const res = await request.get(`/api/workflow/instances/${id}`)
    instanceDetail.value = res?.data?.data || {}
  } finally {
    loading.detail = false
  }
}

const openActionDialog = (row: any, mode: 'approve' | 'reject') => {
  actionMode.value = mode
  actionTaskId.value = row.id
  actionComment.value = ''
  actionDialogVisible.value = true
}

const submitAction = async () => {
  if (!actionTaskId.value) {
    return
  }
  actionLoading.value = true
  try {
    const api = actionMode.value === 'approve' ? 'approve' : 'reject'
    const res = await request.put(`/api/workflow/tasks/${actionTaskId.value}/${api}`, {
      comment: actionComment.value.trim() || undefined
    })
    if (res?.data?.code === 200) {
      ElMessage.success(actionMode.value === 'approve' ? '审批已通过' : '审批已驳回')
      actionDialogVisible.value = false
      await Promise.all([loadTasks(), loadInstances()])
      return
    }
    ElMessage.error(res?.data?.msg || '操作失败')
  } finally {
    actionLoading.value = false
  }
}

const bizTypeLabel = (value: string) => lookup.bizTypes.find(item => item.value === value)?.label || value
const approverTypeLabel = (value: string) => lookup.approverTypes.find(item => item.value === value)?.label || value
const approvalModeLabel = (value: string) => lookup.approvalModes.find(item => item.value === value)?.label || value
const formatDateTime = (value?: string) => (value ? value.replace('T', ' ').slice(0, 16) : '-')

const nodeTypeLabel = (value: string) => {
  if (value === 'APPROVAL') {
    return '审批节点'
  }
  if (value === 'CONDITION') {
    return '条件节点'
  }
  if (value === 'START') {
    return '开始'
  }
  if (value === 'END') {
    return '结束'
  }
  return value
}

const approverTargetLabel = (node: ProcessNode) => {
  if (node.approverType === 'USER') {
    return lookup.users.find(item => item.id === node.approverUserId)?.name || '未设置用户'
  }
  if (node.approverType === 'ROLE') {
    return lookup.roles.find(item => item.id === node.approverRoleId)?.name || '未设置角色'
  }
  if (node.approverType === 'DEPT') {
    return node.approverDeptId ? findDeptName(lookup.depts, node.approverDeptId) || '未设置部门' : '项目/发起人所属部门'
  }
  if (node.approverType === 'DEPT_MANAGER') {
    return '发起人所属部门负责人'
  }
  if (node.approverType === 'MULTI_LEVEL_DEPT_MANAGER') {
    return `向上 ${node.approverLevel || 1} 级负责人`
  }
  return '发起人本人'
}

const ccTargetLabels = (node: ProcessNode) => {
  const labels: string[] = []
  node.ccUserIds.forEach(id => {
    const user = lookup.users.find(item => item.id === id)
    if (user) {
      labels.push(`人员：${user.name}`)
    }
  })
  node.ccRoleIds.forEach(id => {
    const role = lookup.roles.find(item => item.id === id)
    if (role) {
      labels.push(`角色：${role.name}`)
    }
  })
  node.ccDeptIds.forEach(id => {
    const dept = findDeptName(lookup.depts, id)
    if (dept) {
      labels.push(`部门：${dept}`)
    }
  })
  return labels
}

const nodeSummary = (node: ProcessNode) => {
  if (node.nodeType === 'CONDITION') {
    return `${node.branches.length} 个条件分支，默认流向 ${node.defaultNextNodeKey || 'END'}`
  }
  const ccText = ccTargetLabels(node).length ? `，抄送 ${ccTargetLabels(node).length} 项` : ''
  return `${approverTypeLabel(node.approverType)} · ${approverTargetLabel(node)} · ${approvalModeLabel(node.approvalMode)}${ccText}`
}

const nodeRouteLabel = (node: ProcessNode) => {
  if (node.nodeType === 'CONDITION') {
    return `默认流向：${node.defaultNextNodeKey || 'END'}`
  }
  return `下一节点：${node.nextNodeKey || 'END'}`
}

const findDeptName = (nodes: any[], id: number): string => {
  for (const node of nodes || []) {
    if (node.id === id) {
      return node.name
    }
    const child = findDeptName(node.children || [], id)
    if (child) {
      return child
    }
  }
  return ''
}

watch(
  () => [route.name, route.params.id],
  () => {
    syncPageState()
  },
  { immediate: true }
)
</script>

<style scoped>
.workflow-page {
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
    radial-gradient(circle at top left, rgba(255, 164, 84, 0.24), transparent 30%),
    linear-gradient(135deg, #fff9f3, #fff4e8 48%, #f7f9fc 100%);
  border: 1px solid #f1dcc4;
}

.hero-copy {
  max-width: 760px;
}

.hero-kicker {
  margin: 0 0 8px;
  font-size: 12px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
  color: #b36c1d;
}

.hero-copy h1 {
  margin: 0;
  font-size: 30px;
  color: #2d2a24;
}

.hero-copy p:last-child,
.panel-head span,
.node-head p,
.node-route,
.timeline-main p,
.timeline-extra,
.detail-preview-main p,
.detail-preview-extra {
  color: #5b6475;
}

.hero-actions,
.card-head,
.node-head,
.node-actions,
.timeline-title,
.branch-head,
.branch-actions,
.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.summary-card {
  padding: 18px 20px;
  border-radius: 20px;
  background: #fff;
  border: 1px solid #edf1f6;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.summary-card strong {
  font-size: 28px;
  color: #2d2a24;
}

.table-card,
.editor-card,
.preview-card {
  border-radius: 22px;
}

.workflow-tabs :deep(.el-tabs__content) {
  padding-top: 8px;
}

.editor-layout {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.base-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.wide {
  grid-column: 1 / -1;
}

.full-width {
  width: 100%;
}

.designer-grid {
  display: grid;
  grid-template-columns: 260px minmax(0, 1fr) 340px;
  gap: 16px;
}

.panel-card {
  border: 1px solid #edf1f6;
  border-radius: 18px;
  padding: 16px;
  background: linear-gradient(180deg, #ffffff, #fbfcff);
}

.panel-head {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: 14px;
}

.palette-grid {
  display: grid;
  gap: 12px;
}

.palette-item {
  border: 1px solid #e6edf7;
  border-radius: 16px;
  background: #fff;
  padding: 14px;
  text-align: left;
  cursor: pointer;
}

.palette-item.accent {
  border-color: #a8c6ff;
  background: linear-gradient(180deg, #f8fbff, #eef5ff);
}

.node-list,
.timeline,
.detail-preview-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.node-item,
.timeline-item,
.detail-preview-item {
  padding: 14px;
  border-radius: 16px;
  border: 1px solid #edf1f6;
  background: #fff;
}

.node-item.active {
  border-color: #e3b576;
}

.node-route {
  margin: 10px 0;
  font-size: 13px;
}

.branch-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.branch-card {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 14px;
  border-radius: 14px;
  background: #f8fbff;
  border: 1px solid #e1e9fb;
}

.branch-grid {
  display: grid;
  grid-template-columns: 150px minmax(0, 1fr);
  gap: 12px;
}

.timeline-item,
.detail-preview-item {
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr);
  gap: 14px;
}

.timeline-dot,
.detail-preview-index {
  width: 44px;
  height: 44px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 14px;
  background: #f2a74b;
  color: #fff;
  font-weight: 700;
}

.timeline-dot.start,
.timeline-dot.end {
  background: #2c6fd7;
}

.timeline-dot.condition {
  background: #6f9fe8;
}

.timeline-main,
.detail-preview-main {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.timeline-main p,
.detail-preview-main p,
.task-line p {
  margin: 0;
  line-height: 1.7;
}

.detail-drawer {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.detail-section {
  padding: 18px;
  border-radius: 20px;
  border: 1px solid #edf1f6;
  background: #fff;
}

.summary-panel {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.summary-item {
  padding: 14px;
  border-radius: 16px;
  background: linear-gradient(180deg, #fbfdff, #f7f9fc);
  border: 1px solid #edf1f6;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.task-line {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

@media (max-width: 1320px) {
  .summary-grid,
  .summary-panel,
  .designer-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 900px) {
  .page-hero {
    flex-direction: column;
  }

  .base-grid {
    grid-template-columns: 1fr;
  }
}
</style>
