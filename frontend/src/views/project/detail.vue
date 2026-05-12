<template>
  <div class="project-detail-page">
    <div class="page-toolbar">
      <el-button text @click="goBack">返回项目列表</el-button>
      <div class="toolbar-actions">
        <el-button @click="loadAll">刷新</el-button>
        <el-button v-if="hasPerm('workflow:start')" @click="openQuickLaunch">一键发起安全单</el-button>
        <el-button v-if="hasPerm('form:manage')" @click="goHazardConfig">隐患排查配置</el-button>
        <el-button v-if="hasPerm('project:update')" type="primary" @click="openEditDialog">编辑项目</el-button>
        <el-button v-if="hasPerm('project:progress:update')" @click="openProgressDialog">更新进度</el-button>
        <el-button v-if="hasPerm('project:member:add') && hasPerm('project:member:view')" @click="openMemberDialog">新增成员</el-button>
        <el-button v-if="hasPerm('project:delete')" type="danger" plain @click="removeProject">删除项目</el-button>
      </div>
    </div>

    <el-skeleton v-if="loading && !detail" :rows="12" animated />

    <template v-else-if="detail">
      <section class="hero-card">
        <div class="hero-main">
          <div class="hero-title">
            <div>
              <p class="hero-kicker">Project Detail</p>
              <h1 v-if="canViewField('project', 'name')">{{ detail.name }}</h1>
              <p v-if="canViewField('project', 'overview')">{{ detail.overview || '当前项目暂无补充说明，可通过编辑项目补充背景、目标与实施要点。' }}</p>
            </div>
            <div class="hero-badges">
              <el-tag v-if="canViewField('project', 'status')" :type="statusTagType(detail.status)" effect="dark" round>{{ optionLabel(lookup.statuses, detail.status) }}</el-tag>
              <el-tag v-if="canViewField('project', 'stage')" effect="light" round>{{ optionLabel(lookup.stages, detail.stage) }}</el-tag>
              <el-tag v-if="canViewField('project', 'riskLevel')" :type="riskTagType(detail.riskLevel)" effect="light" round>{{ optionLabel(lookup.riskLevels, detail.riskLevel) }}</el-tag>
            </div>
          </div>

          <div class="hero-meta">
            <span v-if="canViewField('project', 'code')">项目编码：{{ detail.code }}</span>
            <span>租户：{{ detail.tenantName }}</span>
            <span v-if="canViewField('project', 'deptId')">部门：{{ detail.deptName }}</span>
            <span v-if="canViewField('project', 'managerId')">负责人：{{ detail.managerName || '-' }}</span>
          </div>

          <div v-if="canViewField('project', 'progressPercent')" class="hero-progress">
            <div class="hero-progress__label">
              <span>总体进度</span>
              <strong>{{ detail.progressPercent }}%</strong>
            </div>
            <el-progress :percentage="detail.progressPercent" :stroke-width="14" :color="progressColor(detail.progressPercent)" />
          </div>

          <div class="hero-facts">
            <article v-if="canViewField('project', 'projectType')">
              <span>项目类型</span>
              <strong>{{ optionLabel(lookup.projectTypes, detail.projectType) }}</strong>
            </article>
            <article v-if="canViewField('project', 'customerName')">
              <span>客户名称</span>
              <strong>{{ detail.customerName || '-' }}</strong>
            </article>
            <article v-if="canViewField('project', 'region')">
              <span>项目区域</span>
              <strong>{{ detail.region || '-' }}</strong>
            </article>
            <article v-if="canViewField('project', 'startDate') || canViewField('project', 'plannedEndDate')">
              <span>工期区间</span>
              <strong>{{ formatDate(detail.startDate) }} 至 {{ formatDate(detail.plannedEndDate) }}</strong>
            </article>
          </div>
        </div>
      </section>

      <div class="content-grid">
        <section class="content-main">
          <el-card shadow="never" class="tabs-card">
            <el-tabs v-model="activeTab">
              <el-tab-pane label="项目概况" name="overview">
                <div class="overview-grid">
                  <el-card shadow="never" class="inner-card">
                    <template #header>
                      <div class="inner-head">
                        <h3>基本信息</h3>
                      </div>
                    </template>
                    <dl class="info-grid">
                      <div v-if="canViewField('project', 'shortName')"><dt>项目简称</dt><dd>{{ detail.shortName || '-' }}</dd></div>
                      <div v-if="canViewField('project', 'location')"><dt>项目地址</dt><dd>{{ detail.location || '-' }}</dd></div>
                      <div v-if="canViewField('project', 'constructionUnit')"><dt>建设单位</dt><dd>{{ detail.constructionUnit || '-' }}</dd></div>
                      <div v-if="canViewField('project', 'supervisionUnit')"><dt>监理单位</dt><dd>{{ detail.supervisionUnit || '-' }}</dd></div>
                      <div v-if="canViewField('project', 'builderUnit')"><dt>施工单位</dt><dd>{{ detail.builderUnit || '-' }}</dd></div>
                      <div v-if="canViewField('project', 'contractAmount')"><dt>合同金额</dt><dd>{{ formatCurrency(detail.contractAmount) }}</dd></div>
                      <div v-if="canViewField('project', 'startDate')"><dt>开工日期</dt><dd>{{ formatDate(detail.startDate) }}</dd></div>
                      <div v-if="canViewField('project', 'plannedEndDate')"><dt>计划完工</dt><dd>{{ formatDate(detail.plannedEndDate) }}</dd></div>
                      <div v-if="canViewField('project', 'actualEndDate')"><dt>实际完工</dt><dd>{{ formatDate(detail.actualEndDate) }}</dd></div>
                      <div v-if="canViewField('project', 'safeDays')"><dt>安全天数</dt><dd>{{ detail.safeDays }} 天</dd></div>
                      <div v-if="canViewField('project', 'overview')" class="wide"><dt>项目说明</dt><dd>{{ detail.overview || '暂无说明' }}</dd></div>
                    </dl>
                  </el-card>

                  <el-card shadow="never" class="inner-card">
                    <template #header>
                      <div class="inner-head">
                        <h3>实施计划</h3>
                      </div>
                    </template>
                    <el-timeline class="plan-timeline">
                      <el-timeline-item
                        v-for="item in milestoneItems"
                        :key="item.label"
                        :timestamp="item.date"
                        :type="item.type"
                      >
                        <div class="timeline-panel">
                          <strong>{{ item.label }}</strong>
                          <p>{{ item.desc }}</p>
                        </div>
                      </el-timeline-item>
                    </el-timeline>
                  </el-card>
                </div>
              </el-tab-pane>

              <el-tab-pane label="进度记录" name="progress">
                <div class="tab-section">
                  <div class="section-head">
                    <div>
                      <h3>进度更新</h3>
                      <p>每次更新都会自动同步项目阶段与操作日志。</p>
                    </div>
                    <el-button v-if="hasPerm('project:progress:update')" type="primary" plain @click="openProgressDialog">新增进度</el-button>
                  </div>
                  <el-table :data="progressList" border stripe>
                    <el-table-column v-if="canViewField('project_progress', 'progressDate')" label="日期" min-width="120">
                      <template #default="{ row }">{{ formatDate(row.progressDate) }}</template>
                    </el-table-column>
                    <el-table-column v-if="canViewField('project_progress', 'stage')" label="阶段" min-width="140">
                      <template #default="{ row }">{{ optionLabel(lookup.stages, row.stage) }}</template>
                    </el-table-column>
                    <el-table-column v-if="canViewField('project_progress', 'progressPercent')" label="进度" min-width="120">
                      <template #default="{ row }">{{ row.progressPercent }}%</template>
                    </el-table-column>
                    <el-table-column v-if="canViewField('project_progress', 'riskLevel')" label="风险" min-width="120">
                      <template #default="{ row }">
                        <el-tag :type="riskTagType(row.riskLevel)" round>{{ optionLabel(lookup.riskLevels, row.riskLevel) }}</el-tag>
                      </template>
                    </el-table-column>
                    <el-table-column v-if="canViewField('project_progress', 'issueCount')" prop="issueCount" label="待办事项" min-width="110" />
                    <el-table-column v-if="canViewField('project_progress', 'summary')" prop="summary" label="更新说明" min-width="320" show-overflow-tooltip />
                    <el-table-column prop="createdByName" label="更新人" min-width="120" />
                  </el-table>
                </div>
              </el-tab-pane>

              <el-tab-pane v-if="hasPerm('project:member:view')" label="项目成员" name="members">
                <div class="tab-section">
                  <div class="section-head">
                    <div>
                      <h3>成员分工</h3>
                      <p>仅允许在当前租户和数据权限范围内维护成员。</p>
                    </div>
                    <el-button v-if="hasPerm('project:member:add')" type="primary" plain @click="openMemberDialog">新增成员</el-button>
                  </div>
                  <el-table :data="members" border stripe>
                    <el-table-column prop="realName" label="姓名" min-width="120" />
                    <el-table-column prop="username" label="账号" min-width="120" />
                    <el-table-column prop="deptName" label="所属部门" min-width="140" />
                    <el-table-column v-if="canViewField('project_member', 'memberRole')" prop="memberRole" label="项目角色" min-width="140" />
                    <el-table-column v-if="canViewField('project_member', 'dutyDesc')" prop="dutyDesc" label="职责说明" min-width="240" show-overflow-tooltip />
                    <el-table-column v-if="canViewField('project_member', 'mobile')" prop="mobile" label="手机号" min-width="140" />
                    <el-table-column v-if="canViewField('project_member', 'joinedOn')" label="加入时间" min-width="120">
                      <template #default="{ row }">{{ formatDate(row.joinedOn) }}</template>
                    </el-table-column>
                    <el-table-column v-if="hasPerm('project:member:remove')" label="操作" width="100" fixed="right">
                      <template #default="{ row }">
                        <el-button link type="danger" @click="removeMember(row)">移除</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>
              </el-tab-pane>

              <el-tab-pane label="实施计划" name="schedule">
                <div class="schedule-grid">
                  <article v-if="canViewField('project', 'stage')" class="schedule-card">
                    <span>当前阶段</span>
                    <strong>{{ optionLabel(lookup.stages, detail.stage) }}</strong>
                    <p>以最近一次进度更新为准，支持后端强校验。</p>
                  </article>
                  <article class="schedule-card">
                    <span>剩余工期</span>
                    <strong>{{ deadlineText }}</strong>
                    <p>根据计划完工日期自动计算。</p>
                  </article>
                  <article class="schedule-card">
                    <span>累计运行天数</span>
                    <strong>{{ stats.runningDays || 0 }} 天</strong>
                    <p>从开工日期至今。</p>
                  </article>
                </div>
                <el-card shadow="never" class="inner-card schedule-timeline-card">
                  <template #header>
                    <div class="inner-head">
                      <h3>关键节点</h3>
                    </div>
                  </template>
                  <el-timeline>
                    <el-timeline-item
                      v-for="item in milestoneItems"
                      :key="`${item.label}-${item.date}`"
                      :timestamp="item.date"
                      :type="item.type"
                    >
                      <div class="timeline-panel">
                        <strong>{{ item.label }}</strong>
                        <p>{{ item.desc }}</p>
                      </div>
                    </el-timeline-item>
                  </el-timeline>
                </el-card>
              </el-tab-pane>

              <el-tab-pane label="安全联动" name="safety">
                <div class="tab-section safety-section">
                  <div class="section-head">
                    <div>
                      <h3>安全模板联动</h3>
                      <p>可为当前项目绑定表单模板与流程模板，并从项目详情页直接带入项目上下文发起安全单据。</p>
                    </div>
                    <div class="section-actions">
                      <el-button v-if="hasPerm('project:update')" type="primary" plain @click="openEditDialog">配置模板</el-button>
                      <el-button v-if="hasPerm('workflow:start')" @click="openQuickLaunch">选择模板发起</el-button>
                    </div>
                  </div>

                  <div class="safety-grid">
                    <el-card shadow="never" class="inner-card">
                      <template #header>
                        <div class="inner-head">
                          <h3>关联表单模板</h3>
                        </div>
                      </template>
                      <el-empty v-if="!associatedForms.length" description="当前项目尚未关联表单模板" :image-size="72" />
                      <div v-else class="template-list">
                        <article v-for="item in associatedForms" :key="`form-${item.id}`" class="template-card">
                          <div>
                            <strong>{{ item.name }}</strong>
                            <p>{{ item.code }} · {{ bizTypeLabel(item.bizType) }}</p>
                          </div>
                          <div class="template-meta">
                            <el-tag size="small" :type="item.approvalEnabled ? 'warning' : 'success'">
                              {{ item.approvalEnabled ? '需审批' : '直接提交' }}
                            </el-tag>
                            <el-button v-if="hasPerm('workflow:start')" link type="primary" @click="openLaunchDrawer(item)">
                              发起
                            </el-button>
                          </div>
                        </article>
                      </div>
                    </el-card>

                    <el-card shadow="never" class="inner-card">
                      <template #header>
                        <div class="inner-head">
                          <h3>关联流程模板</h3>
                        </div>
                      </template>
                      <el-empty v-if="!associatedProcesses.length" description="当前项目尚未关联流程模板" :image-size="72" />
                      <div v-else class="template-list">
                        <article v-for="item in associatedProcesses" :key="`process-${item.id}`" class="template-card">
                          <div>
                            <strong>{{ item.name }}</strong>
                            <p>{{ item.code }} · {{ bizTypeLabel(item.bizType) }}</p>
                          </div>
                          <div class="template-meta">
                            <span>{{ item.formName || '-' }}</span>
                          </div>
                        </article>
                      </div>
                    </el-card>
                  </div>
                </div>
              </el-tab-pane>

              <el-tab-pane v-if="hasPerm('project:log:view')" label="操作动态" name="logs">
                <div class="tab-section">
                  <div class="section-head">
                    <div>
                      <h3>项目操作日志</h3>
                      <p>编辑项目、更新进度、维护成员都会自动记录日志。</p>
                    </div>
                    <el-button plain @click="loadLogs">刷新日志</el-button>
                  </div>
                  <el-timeline>
                    <el-timeline-item
                      v-for="item in logs"
                      :key="item.id"
                      :timestamp="formatDateTime(item.createTime)"
                      :type="timelineTypeByAction(item.actionType)"
                    >
                      <div class="log-panel">
                        <div class="log-panel__head">
                          <strong>{{ item.actionLabel }}</strong>
                          <span>{{ item.operatorName || '系统' }}</span>
                        </div>
                        <p>{{ item.content }}</p>
                      </div>
                    </el-timeline-item>
                  </el-timeline>
                </div>
              </el-tab-pane>
            </el-tabs>
          </el-card>
        </section>

        <aside class="content-side">
          <el-card shadow="never" class="side-card">
            <template #header>
              <div class="inner-head">
                <h3>项目统计</h3>
              </div>
            </template>
            <div class="stat-grid">
              <article class="stat-item">
                <span>成员人数</span>
                <strong>{{ stats.memberCount || 0 }}</strong>
              </article>
              <article class="stat-item">
                <span>进度记录</span>
                <strong>{{ stats.progressCount || 0 }}</strong>
              </article>
              <article class="stat-item">
                <span>日志条数</span>
                <strong>{{ stats.logCount || 0 }}</strong>
              </article>
              <article class="stat-item">
                <span>待办事项</span>
                <strong>{{ stats.issueCount || 0 }}</strong>
              </article>
              <article class="stat-item">
                <span>安全天数</span>
                <strong>{{ stats.safeDays || 0 }}</strong>
              </article>
              <article class="stat-item">
                <span>剩余工期</span>
                <strong>{{ deadlineText }}</strong>
              </article>
            </div>
          </el-card>

          <el-card shadow="never" class="side-card">
            <template #header>
              <div class="inner-head">
                <h3>项目动态</h3>
              </div>
            </template>
            <el-timeline v-if="recentLogs.length">
              <el-timeline-item
                v-for="item in recentLogs"
                :key="item.id"
                :timestamp="formatDateTime(item.createTime)"
                :type="timelineTypeByAction(item.actionType)"
              >
                <div class="side-log">
                  <strong>{{ item.actionLabel }}</strong>
                  <p>{{ item.content }}</p>
                </div>
              </el-timeline-item>
            </el-timeline>
            <el-empty v-else description="暂无动态" />
          </el-card>

          <el-card v-if="hasPerm('project:member:view')" shadow="never" class="side-card">
            <template #header>
              <div class="inner-head">
                <h3>核心成员</h3>
              </div>
            </template>
            <div class="member-list">
              <article v-for="item in members.slice(0, 6)" :key="item.id" class="member-brief">
                <strong>{{ item.realName }}</strong>
                <span>{{ item.memberRole }}</span>
                <small>{{ item.deptName }}</small>
              </article>
            </div>
          </el-card>
        </aside>
      </div>
    </template>

    <el-empty v-else description="未找到项目详情" />

    <el-dialog v-model="editDialogVisible" title="编辑项目" width="920px">
      <el-form ref="editFormRef" :model="editForm" :rules="editRules" label-width="96px" class="project-form">
        <div class="form-grid">
          <el-form-item v-if="canViewField('project', 'name')" label="项目名称" prop="name"><el-input v-model="editForm.name" :disabled="!canEditField('project', 'name')" maxlength="200" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'shortName')" label="项目简称"><el-input v-model="editForm.shortName" :disabled="!canEditField('project', 'shortName')" maxlength="100" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'code')" label="项目编码" prop="code"><el-input v-model="editForm.code" :disabled="!canEditField('project', 'code')" maxlength="64" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'deptId')" label="所属部门" prop="deptId">
            <el-tree-select
              v-model="editForm.deptId"
              :data="lookup.depts"
              node-key="id"
              check-strictly
              clearable
              default-expand-all
              :disabled="!canEditField('project', 'deptId')"
              :props="{ label: 'name', children: 'children', value: 'id' }"
            />
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'managerId')" label="项目负责人">
            <el-select v-model="editForm.managerId" clearable filterable :disabled="!canEditField('project', 'managerId')">
              <el-option
                v-for="user in lookup.users"
                :key="user.id"
                :label="`${user.displayName} / ${user.deptName}（ID:${user.id}）`"
                :value="user.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'customerName')" label="客户名称"><el-input v-model="editForm.customerName" :disabled="!canEditField('project', 'customerName')" maxlength="120" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'projectType')" label="项目类型" prop="projectType">
            <el-select v-model="editForm.projectType" :disabled="!canEditField('project', 'projectType')">
              <el-option v-for="item in lookup.projectTypes" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'region')" label="项目区域"><el-input v-model="editForm.region" :disabled="!canEditField('project', 'region')" maxlength="120" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'location')" label="项目地址"><el-input v-model="editForm.location" :disabled="!canEditField('project', 'location')" maxlength="255" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'status')" label="项目状态" prop="status">
            <el-select v-model="editForm.status" :disabled="!canEditField('project', 'status')">
              <el-option v-for="item in lookup.statuses" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'stage')" label="当前阶段" prop="stage">
            <el-select v-model="editForm.stage" :disabled="!canEditField('project', 'stage')">
              <el-option v-for="item in lookup.stages" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'progressPercent')" label="完成进度" prop="progressPercent"><el-input-number v-model="editForm.progressPercent" :disabled="!canEditField('project', 'progressPercent')" :min="0" :max="100" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'riskLevel')" label="风险等级" prop="riskLevel">
            <el-select v-model="editForm.riskLevel" :disabled="!canEditField('project', 'riskLevel')">
              <el-option v-for="item in lookup.riskLevels" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'contractAmount')" label="合同金额"><el-input-number v-model="editForm.contractAmount" :disabled="!canEditField('project', 'contractAmount')" :min="0" :step="10000" :precision="2" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'safeDays')" label="安全天数"><el-input-number v-model="editForm.safeDays" :disabled="!canEditField('project', 'safeDays')" :min="0" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'startDate')" label="开工日期"><el-date-picker v-model="editForm.startDate" :disabled="!canEditField('project', 'startDate')" type="date" value-format="YYYY-MM-DD" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'plannedEndDate')" label="计划完工"><el-date-picker v-model="editForm.plannedEndDate" :disabled="!canEditField('project', 'plannedEndDate')" type="date" value-format="YYYY-MM-DD" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'actualEndDate')" label="实际完工"><el-date-picker v-model="editForm.actualEndDate" :disabled="!canEditField('project', 'actualEndDate')" type="date" value-format="YYYY-MM-DD" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'constructionUnit')" label="建设单位"><el-input v-model="editForm.constructionUnit" :disabled="!canEditField('project', 'constructionUnit')" maxlength="200" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'supervisionUnit')" label="监理单位"><el-input v-model="editForm.supervisionUnit" :disabled="!canEditField('project', 'supervisionUnit')" maxlength="200" /></el-form-item>
          <el-form-item v-if="canViewField('project', 'builderUnit')" label="施工单位"><el-input v-model="editForm.builderUnit" :disabled="!canEditField('project', 'builderUnit')" maxlength="200" /></el-form-item>
          <el-form-item label="关联表单模板" class="wide">
            <el-select
              v-model="editForm.relatedFormIds"
              multiple
              clearable
              filterable
              collapse-tags
              collapse-tags-tooltip
            >
              <el-option
                v-for="item in lookup.formTemplates"
                :key="item.id"
                :label="`${item.name} / ${bizTypeLabel(item.bizType)}（ID:${item.id}）`"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="关联流程模板" class="wide">
            <el-select
              v-model="editForm.relatedProcessIds"
              multiple
              clearable
              filterable
              collapse-tags
              collapse-tags-tooltip
            >
              <el-option
                v-for="item in lookup.processTemplates"
                :key="item.id"
                :label="`${item.name} / ${item.formName || '-'}（ID:${item.id}）`"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item v-if="canViewField('project', 'overview')" label="项目说明" class="wide"><el-input v-model="editForm.overview" :disabled="!canEditField('project', 'overview')" type="textarea" :rows="4" maxlength="500" show-word-limit /></el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitEdit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="progressDialogVisible" title="更新进度" width="620px">
        <el-form ref="progressFormRef" :model="progressForm" :rules="progressRules" label-width="96px">
        <el-form-item v-if="canViewField('project_progress', 'progressDate')" label="更新日期" prop="progressDate">
          <el-date-picker v-model="progressForm.progressDate" :disabled="!canEditField('project_progress', 'progressDate')" type="date" value-format="YYYY-MM-DD" />
        </el-form-item>
        <el-form-item v-if="canViewField('project_progress', 'progressPercent')" label="完成进度" prop="progressPercent">
          <el-input-number v-model="progressForm.progressPercent" :disabled="!canEditField('project_progress', 'progressPercent')" :min="0" :max="100" />
        </el-form-item>
        <el-form-item v-if="canViewField('project_progress', 'stage')" label="当前阶段" prop="stage">
          <el-select v-model="progressForm.stage" :disabled="!canEditField('project_progress', 'stage')">
            <el-option v-for="item in lookup.stages" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="canViewField('project_progress', 'riskLevel')" label="风险等级" prop="riskLevel">
          <el-select v-model="progressForm.riskLevel" :disabled="!canEditField('project_progress', 'riskLevel')">
            <el-option v-for="item in lookup.riskLevels" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="canViewField('project_progress', 'issueCount')" label="待办事项">
          <el-input-number v-model="progressForm.issueCount" :disabled="!canEditField('project_progress', 'issueCount')" :min="0" />
        </el-form-item>
        <el-form-item v-if="canViewField('project_progress', 'summary')" label="进度说明" prop="summary">
          <el-input v-model="progressForm.summary" :disabled="!canEditField('project_progress', 'summary')" type="textarea" :rows="4" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="progressDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitProgress">提交</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="memberDialogVisible" title="新增成员" width="560px">
      <el-form ref="memberFormRef" :model="memberForm" :rules="memberRules" label-width="96px">
        <el-form-item v-if="canViewField('project_member', 'userId')" label="选择成员" prop="userId">
          <el-select v-model="memberForm.userId" filterable :disabled="!canEditField('project_member', 'userId')">
            <el-option
              v-for="user in lookup.users"
              :key="user.id"
              :label="`${user.displayName} / ${user.deptName}（ID:${user.id}）`"
              :value="user.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="canViewField('project_member', 'memberRole')" label="项目角色" prop="memberRole"><el-input v-model="memberForm.memberRole" :disabled="!canEditField('project_member', 'memberRole')" maxlength="64" /></el-form-item>
        <el-form-item v-if="canViewField('project_member', 'dutyDesc')" label="职责说明"><el-input v-model="memberForm.dutyDesc" :disabled="!canEditField('project_member', 'dutyDesc')" type="textarea" :rows="3" maxlength="255" show-word-limit /></el-form-item>
        <el-form-item v-if="canViewField('project_member', 'mobile')" label="联系电话"><el-input v-model="memberForm.mobile" :disabled="!canEditField('project_member', 'mobile')" /></el-form-item>
        <el-form-item v-if="canViewField('project_member', 'joinedOn')" label="加入日期"><el-date-picker v-model="memberForm.joinedOn" :disabled="!canEditField('project_member', 'joinedOn')" type="date" value-format="YYYY-MM-DD" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="memberDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitMember">保存</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="launchDrawerVisible" :title="launchFormDetail?.name ? `发起：${launchFormDetail.name}` : '发起安全单'" size="760px">
      <div v-if="launchFormDetail" class="drawer-body">
        <section class="launch-head">
          <div>
            <p>{{ bizTypeLabel(launchFormDetail.bizType) }}</p>
            <h3>{{ launchFormDetail.name }}</h3>
          </div>
          <el-radio-group
            v-if="launchFormDetail.renderMode === 'FORM_TABLE'"
            v-model="launchViewMode"
            size="small"
          >
            <el-radio-button value="form">表单</el-radio-button>
            <el-radio-button value="table">表格</el-radio-button>
          </el-radio-group>
        </section>
        <el-input v-model="launchTitle" placeholder="请输入标题，留空则默认表单名称" />
        <DynamicFormRenderer
          v-model="launchData"
          :fields="launchFormDetail.fields || []"
          :mode="launchViewMode"
          :layout="launchFormDetail.tableLayout || []"
          :users="lookup.users"
          :depts="lookup.depts"
        />
        <div class="drawer-actions">
          <el-button @click="launchDrawerVisible = false">取消</el-button>
          <el-button type="primary" :loading="launching" @click="submitLaunch">提交</el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { canEditField, canViewField, hasPerm } from '@/utils/auth'
import DynamicFormRenderer from '@/components/workflow/DynamicFormRenderer.vue'
import { ensureDynamicFormValid } from '@/utils/dynamicForm'
import { validateElForm } from '@/utils/form'

interface OptionItem {
  value: string
  label: string
}

interface LookupUser {
  id: number
  displayName: string
  deptName: string
}

interface ProjectDetail {
  id: number
  tenantName: string
  deptId: number
  deptName: string
  name: string
  shortName: string
  code: string
  location: string
  customerName: string
  projectType: string
  region: string
  constructionUnit: string
  supervisionUnit: string
  builderUnit: string
  managerId: number
  managerName: string
  status: string
  stage: string
  progressPercent: number
  riskLevel: string
  overview: string
  contractAmount: number
  startDate: string
  plannedEndDate: string
  actualEndDate: string
  safeDays: number
  relatedFormIds: number[]
  relatedProcessIds: number[]
  associatedForms: Array<any>
  associatedProcesses: Array<any>
  createTime: string
}

interface ProgressItem {
  id: number
  progressDate: string
  progressPercent: number
  stage: string
  summary: string
  riskLevel: string
  issueCount: number
  createdByName: string
  createTime: string
}

interface MemberItem {
  id: number
  userId: number
  realName: string
  username: string
  deptName: string
  memberRole: string
  dutyDesc: string
  mobile: string
  joinedOn: string
}

interface LogItem {
  id: number
  actionType: string
  actionLabel: string
  content: string
  operatorName: string
  createTime: string
}

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const activeTab = ref('overview')

const detail = ref<ProjectDetail | null>(null)
const progressList = ref<ProgressItem[]>([])
const members = ref<MemberItem[]>([])
const logs = ref<LogItem[]>([])
const recentLogs = ref<LogItem[]>([])
const launchDrawerVisible = ref(false)
const launching = ref(false)
const launchFormDetail = ref<any>(null)
const launchData = ref<Record<string, any>>({})
const launchTitle = ref('')
const launchViewMode = ref<'form' | 'table'>('form')

const stats = reactive({
  memberCount: 0,
  progressCount: 0,
  logCount: 0,
  issueCount: 0,
  runningDays: 0,
  safeDays: 0,
  daysToDeadline: 0
})

const lookup = reactive({
  depts: [] as any[],
  users: [] as LookupUser[],
  statuses: [] as OptionItem[],
  stages: [] as OptionItem[],
  riskLevels: [] as OptionItem[],
  projectTypes: [] as OptionItem[],
  formTemplates: [] as any[],
  processTemplates: [] as any[]
})

const editDialogVisible = ref(false)
const progressDialogVisible = ref(false)
const memberDialogVisible = ref(false)
const editFormRef = ref()
const progressFormRef = ref()
const memberFormRef = ref()

const editForm = reactive({
  deptId: undefined as number | undefined,
  managerId: undefined as number | undefined,
  name: '',
  shortName: '',
  code: '',
  location: '',
  customerName: '',
  projectType: 'GENERAL',
  region: '',
  status: 'PLAN',
  stage: 'PLAN',
  progressPercent: 0,
  riskLevel: 'LOW',
  overview: '',
  contractAmount: 0,
  constructionUnit: '',
  supervisionUnit: '',
  builderUnit: '',
  startDate: '',
  plannedEndDate: '',
  actualEndDate: '',
  safeDays: 0,
  relatedFormIds: [] as number[],
  relatedProcessIds: [] as number[]
})

const progressForm = reactive({
  progressDate: '',
  progressPercent: 0,
  stage: 'PLAN',
  riskLevel: 'LOW',
  issueCount: 0,
  summary: ''
})

const memberForm = reactive({
  userId: undefined as number | undefined,
  memberRole: '',
  dutyDesc: '',
  mobile: '',
  joinedOn: ''
})

const editRules = {
  name: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入项目编码', trigger: 'blur' }],
  deptId: [{ required: true, message: '请选择所属部门', trigger: 'change' }],
  projectType: [{ required: true, message: '请选择项目类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择项目状态', trigger: 'change' }],
  stage: [{ required: true, message: '请选择项目阶段', trigger: 'change' }],
  progressPercent: [{ required: true, message: '请输入项目进度', trigger: 'change' }],
  riskLevel: [{ required: true, message: '请选择风险等级', trigger: 'change' }]
}

const progressRules = {
  progressDate: [{ required: true, message: '请选择更新日期', trigger: 'change' }],
  progressPercent: [{ required: true, message: '请输入进度', trigger: 'change' }],
  stage: [{ required: true, message: '请选择阶段', trigger: 'change' }],
  riskLevel: [{ required: true, message: '请选择风险等级', trigger: 'change' }],
  summary: [{ required: true, message: '请输入进度说明', trigger: 'blur' }]
}

const memberRules = {
  userId: [{ required: true, message: '请选择成员', trigger: 'change' }],
  memberRole: [{ required: true, message: '请输入项目角色', trigger: 'blur' }]
}

const projectId = computed(() => Number(route.params.id))

const deadlineText = computed(() => {
  if (!detail.value?.plannedEndDate) {
    return '-'
  }
  const days = Number(stats.daysToDeadline || 0)
  if (days < 0) {
    return `已逾期 ${Math.abs(days)} 天`
  }
  return `${days} 天`
})

const associatedForms = computed(() => detail.value?.associatedForms || [])
const associatedProcesses = computed(() => detail.value?.associatedProcesses || [])
const launchableForms = computed(() => associatedForms.value.filter((item: any) => item && item.id))

const milestoneItems = computed(() => [
  {
    label: '项目启动',
    date: formatDate(detail.value?.startDate),
    desc: `项目正式进入实施，当前负责人为 ${detail.value?.managerName || '-'}。`,
    type: 'primary'
  },
  {
    label: '阶段推进',
    date: progressList.value[0] ? formatDate(progressList.value[0].progressDate) : '-',
    desc: progressList.value[0]?.summary || `当前阶段为 ${optionLabel(lookup.stages, detail.value?.stage || '')}。`,
    type: 'warning'
  },
  {
    label: '计划完工',
    date: formatDate(detail.value?.plannedEndDate),
    desc: `预计在 ${formatDate(detail.value?.plannedEndDate)} 前完成交付。`,
    type: 'success'
  }
])

const normalizeDeptTree = (nodes: any[]): any[] =>
  nodes.map(node => ({
    id: node.id,
    name: node.name,
    children: normalizeDeptTree(node.children || [])
  }))

const resetProgressForm = () => {
  progressForm.progressDate = new Date().toISOString().slice(0, 10)
  progressForm.progressPercent = detail.value?.progressPercent || 0
  progressForm.stage = detail.value?.stage || 'PLAN'
  progressForm.riskLevel = detail.value?.riskLevel || 'LOW'
  progressForm.issueCount = 0
  progressForm.summary = ''
}

const resetMemberForm = () => {
  memberForm.userId = undefined
  memberForm.memberRole = ''
  memberForm.dutyDesc = ''
  memberForm.mobile = ''
  memberForm.joinedOn = new Date().toISOString().slice(0, 10)
}

const populateEditForm = () => {
  if (!detail.value) {
    return
  }
  editForm.deptId = detail.value.deptId || undefined
  editForm.managerId = detail.value.managerId || undefined
  editForm.name = detail.value.name || ''
  editForm.shortName = detail.value.shortName || ''
  editForm.code = detail.value.code || ''
  editForm.location = detail.value.location || ''
  editForm.customerName = detail.value.customerName || ''
  editForm.projectType = detail.value.projectType || 'GENERAL'
  editForm.region = detail.value.region || ''
  editForm.status = detail.value.status || 'PLAN'
  editForm.stage = detail.value.stage || 'PLAN'
  editForm.progressPercent = Number(detail.value.progressPercent || 0)
  editForm.riskLevel = detail.value.riskLevel || 'LOW'
  editForm.overview = detail.value.overview || ''
  editForm.contractAmount = Number(detail.value.contractAmount || 0)
  editForm.constructionUnit = detail.value.constructionUnit || ''
  editForm.supervisionUnit = detail.value.supervisionUnit || ''
  editForm.builderUnit = detail.value.builderUnit || ''
  editForm.startDate = detail.value.startDate || ''
  editForm.plannedEndDate = detail.value.plannedEndDate || ''
  editForm.actualEndDate = detail.value.actualEndDate || ''
  editForm.safeDays = Number(detail.value.safeDays || 0)
  editForm.relatedFormIds = [...(detail.value.relatedFormIds || [])]
  editForm.relatedProcessIds = [...(detail.value.relatedProcessIds || [])]
}

const loadLookup = async () => {
  const res = await request.get('/api/projects/lookup')
  const data = res?.data?.data || {}
  lookup.depts = normalizeDeptTree(data.depts || [])
  lookup.users = data.users || []
  lookup.statuses = data.statuses || []
  lookup.stages = data.stages || []
  lookup.riskLevels = data.riskLevels || []
  lookup.projectTypes = data.projectTypes || []
  lookup.formTemplates = data.formTemplates || []
  lookup.processTemplates = data.processTemplates || []
}

const loadDetail = async () => {
  const res = await request.get(`/api/projects/${projectId.value}/detail`)
  const data = res?.data?.data || {}
  detail.value = data.detail || null
  progressList.value = data.progress || []
  recentLogs.value = data.recentLogs || []
  Object.assign(stats, data.stats || {})
}

const loadMembers = async () => {
  if (!hasPerm('project:member:view')) {
    members.value = []
    return
  }
  const res = await request.get(`/api/projects/${projectId.value}/members`)
  members.value = res?.data?.data?.list || []
}

const loadLogs = async () => {
  if (!hasPerm('project:log:view')) {
    logs.value = []
    return
  }
  const res = await request.get(`/api/projects/${projectId.value}/logs`)
  logs.value = res?.data?.data?.list || []
}

const loadAll = async () => {
  if (!projectId.value) {
    return
  }
  loading.value = true
  try {
    await Promise.all([
      loadLookup(),
      loadDetail(),
      loadMembers(),
      loadLogs()
    ])
  } finally {
    loading.value = false
  }
}

const goBack = () => {
  router.push('/system/projects')
}

const goHazardConfig = () => {
  router.push('/system/forms?scene=hazard')
}

const openEditDialog = () => {
  populateEditForm()
  editDialogVisible.value = true
}

const bizTypeLabel = (value?: string) => {
  const labels: Record<string, string> = {
    GENERAL: '通用流程',
    LEAVE: '请假审批',
    OVERTIME: '加班审批',
    EXPENSE: '报销审批',
    SAFETY_CHECK: '安全检查',
    HAZARD_RECTIFY: '隐患整改',
    MATERIAL_REVIEW: '材料报审',
    HAZARD_CUSTOM: '隐患排查配置'
  }
  return labels[value || ''] || value || '-'
}

const seedLaunchData = (formDetail: any) => {
  const project = detail.value
  const result: Record<string, any> = {}
  if (!project || !formDetail?.fields) {
    return result
  }
  for (const field of formDetail.fields) {
    const key = String(field.fieldKey || '')
    const sourceCode = String(field.dataSourceCode || '').toUpperCase()
    if (sourceCode === 'PROJECT' || key === 'projectId') {
      result[key] = project.id
    } else if (key === 'projectName') {
      result[key] = project.name
    } else if (key === 'projectCode') {
      result[key] = project.code
    } else if ((sourceCode === 'DEPT' || key === 'deptId' || key === 'projectDeptId') && project.deptId) {
      result[key] = project.deptId
    } else if ((field.controlType === 'USER' || key === 'managerId' || key === 'projectManagerId') && project.managerId) {
      result[key] = project.managerId
    } else if (key === 'safeDays') {
      result[key] = project.safeDays
    } else if (key === 'location' || key === 'projectLocation') {
      result[key] = project.location
    }
  }
  result.projectId = project.id
  return result
}

const openLaunchDrawer = async (form: any) => {
  if (!form?.id) {
    return
  }
  const res = await request.get(`/api/forms/${form.id}`)
  const formDetail = res?.data?.data?.detail
  if (!formDetail) {
    ElMessage.error('未获取到表单详情')
    return
  }
  launchFormDetail.value = formDetail
  launchData.value = seedLaunchData(formDetail)
  launchTitle.value = detail.value ? `${detail.value.name}-${formDetail.name}` : ''
  launchViewMode.value = formDetail.renderMode === 'TABLE' ? 'table' : 'form'
  launchDrawerVisible.value = true
}

const openQuickLaunch = async () => {
  if (!launchableForms.value.length) {
    ElMessage.warning('当前项目尚未关联可发起的表单模板')
    return
  }
  await openLaunchDrawer(launchableForms.value[0])
}

const submitLaunch = async () => {
  if (!launchFormDetail.value?.id || !detail.value) {
    return
  }
  const valid = ensureDynamicFormValid(
    launchFormDetail.value.fields || [],
    launchData.value,
    launchViewMode.value
  )
  if (!valid) {
    return
  }
  launching.value = true
  try {
    const res = await request.post(`/api/forms/${launchFormDetail.value.id}/records`, {
      title: launchTitle.value.trim() || undefined,
      projectId: detail.value.id,
      data: JSON.parse(JSON.stringify(launchData.value))
    })
    if (res?.data?.code === 200) {
      ElMessage.success(res?.data?.data?.requiresApproval ? '安全审批已发起' : '安全表单已提交')
      launchDrawerVisible.value = false
      await loadAll()
      return
    }
    ElMessage.error(res?.data?.msg || '提交失败')
  } finally {
    launching.value = false
  }
}

const openProgressDialog = () => {
  resetProgressForm()
  progressDialogVisible.value = true
}

const openMemberDialog = () => {
  resetMemberForm()
  memberDialogVisible.value = true
}

const ensureSuccess = (res: any, fallbackMessage: string) => {
  if (res?.data?.code === 200) {
    return true
  }
  ElMessage.error(res?.data?.msg || fallbackMessage)
  return false
}

const submitEdit = async () => {
  const valid = await validateElForm(editFormRef.value, '请完善项目信息后再保存')
  if (!valid) {
    return
  }
  saving.value = true
  try {
    const res = await request.put(`/api/projects/${projectId.value}`, {
      deptId: editForm.deptId,
      managerId: editForm.managerId,
      name: editForm.name,
      shortName: editForm.shortName || undefined,
      code: editForm.code,
      location: editForm.location || undefined,
      customerName: editForm.customerName || undefined,
      projectType: editForm.projectType,
      region: editForm.region || undefined,
      status: editForm.status,
      stage: editForm.stage,
      progressPercent: Number(editForm.progressPercent || 0),
      riskLevel: editForm.riskLevel,
      overview: editForm.overview || undefined,
      contractAmount: Number(editForm.contractAmount || 0),
      constructionUnit: editForm.constructionUnit || undefined,
      supervisionUnit: editForm.supervisionUnit || undefined,
      builderUnit: editForm.builderUnit || undefined,
      startDate: editForm.startDate || undefined,
      plannedEndDate: editForm.plannedEndDate || undefined,
      actualEndDate: editForm.actualEndDate || undefined,
      safeDays: Number(editForm.safeDays || 0),
      relatedFormIds: editForm.relatedFormIds,
      relatedProcessIds: editForm.relatedProcessIds
    })
    if (!ensureSuccess(res, '项目更新失败')) {
      return
    }
    editDialogVisible.value = false
    ElMessage.success('项目已更新')
    await loadAll()
  } finally {
    saving.value = false
  }
}

const submitProgress = async () => {
  const valid = await validateElForm(progressFormRef.value, '请完善进度信息后再提交')
  if (!valid) {
    return
  }
  saving.value = true
  try {
    const res = await request.post(`/api/projects/${projectId.value}/progress`, {
      progressDate: progressForm.progressDate,
      progressPercent: Number(progressForm.progressPercent || 0),
      stage: progressForm.stage,
      riskLevel: progressForm.riskLevel,
      issueCount: Number(progressForm.issueCount || 0),
      summary: progressForm.summary
    })
    if (!ensureSuccess(res, '进度更新失败')) {
      return
    }
    progressDialogVisible.value = false
    ElMessage.success('进度已更新')
    await loadAll()
  } finally {
    saving.value = false
  }
}

const submitMember = async () => {
  const valid = await validateElForm(memberFormRef.value, '请完善成员信息后再保存')
  if (!valid) {
    return
  }
  saving.value = true
  try {
    const res = await request.post(`/api/projects/${projectId.value}/members`, {
      userId: memberForm.userId,
      memberRole: memberForm.memberRole,
      dutyDesc: memberForm.dutyDesc || undefined,
      mobile: memberForm.mobile || undefined,
      joinedOn: memberForm.joinedOn || undefined
    })
    if (!ensureSuccess(res, '成员添加失败')) {
      return
    }
    memberDialogVisible.value = false
    ElMessage.success('成员已添加')
    await loadAll()
  } finally {
    saving.value = false
  }
}

const removeMember = async (row: MemberItem) => {
  await ElMessageBox.confirm(`确认移除成员“${row.realName}”吗？`, '移除成员', {
    type: 'warning',
    confirmButtonText: '移除',
    cancelButtonText: '取消'
  })
  const res = await request.delete(`/api/projects/${projectId.value}/members/${row.id}`)
  if (!ensureSuccess(res, '成员移除失败')) {
    return
  }
  ElMessage.success('成员已移除')
  await loadAll()
}

const removeProject = async () => {
  if (!detail.value) {
    return
  }
  await ElMessageBox.confirm(`确认删除项目“${detail.value.name}”吗？`, '删除项目', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  })
  const res = await request.delete(`/api/projects/${projectId.value}`)
  if (!ensureSuccess(res, '项目删除失败')) {
    return
  }
  ElMessage.success('项目已删除')
  goBack()
}

const optionLabel = (options: OptionItem[], value: string) =>
  options.find(item => item.value === value)?.label || value || '-'

const formatDate = (value?: string) => {
  if (!value) {
    return '-'
  }
  return value.slice(0, 10)
}

const formatDateTime = (value?: string) => {
  if (!value) {
    return '-'
  }
  return value.replace('T', ' ').slice(0, 16)
}

const formatCurrency = (value?: number) => {
  const amount = Number(value || 0)
  return `¥ ${amount.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
}

const statusTagType = (status: string) => {
  if (status === 'COMPLETED') {
    return 'success'
  }
  if (status === 'PAUSED') {
    return 'warning'
  }
  if (status === 'PLAN') {
    return 'info'
  }
  return 'primary'
}

const riskTagType = (risk: string) => {
  if (risk === 'HIGH') {
    return 'danger'
  }
  if (risk === 'MEDIUM') {
    return 'warning'
  }
  return 'success'
}

const progressColor = (value: number) => {
  if (value >= 90) {
    return '#1f8f55'
  }
  if (value >= 60) {
    return '#d1891b'
  }
  return '#2f6bff'
}

const timelineTypeByAction = (actionType: string) => {
  if (actionType.includes('PROGRESS')) {
    return 'primary'
  }
  if (actionType.includes('MEMBER')) {
    return 'success'
  }
  return 'warning'
}

watch(
  () => route.params.id,
  async () => {
    await loadAll()
  }
)

onMounted(async () => {
  await loadAll()
})
</script>

<style scoped>
.project-detail-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.page-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.toolbar-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.section-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.hero-card {
  padding: 30px;
  border-radius: 24px;
  background:
    radial-gradient(circle at top right, rgba(13, 148, 136, 0.18), transparent 28%),
    linear-gradient(135deg, #f8fafc, #f2f7ff 45%, #eef6f2 100%);
  border: 1px solid #dde8f0;
}

.hero-kicker {
  margin: 0 0 8px;
  color: #6883a4;
  letter-spacing: 0.16em;
  font-size: 12px;
  text-transform: uppercase;
}

.hero-title {
  display: flex;
  justify-content: space-between;
  gap: 24px;
}

.hero-title h1 {
  margin: 0;
  font-size: 32px;
  color: #182848;
}

.hero-title p:last-child {
  margin: 10px 0 0;
  color: #576273;
  line-height: 1.75;
}

.hero-badges {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  flex-wrap: wrap;
}

.hero-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 20px;
  margin-top: 20px;
  color: #5b6475;
}

.hero-progress {
  margin-top: 24px;
}

.hero-progress__label {
  display: flex;
  justify-content: space-between;
  margin-bottom: 10px;
}

.hero-progress__label strong {
  font-size: 26px;
  color: #183059;
}

.hero-facts {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-top: 24px;
}

.hero-facts article,
.schedule-card {
  padding: 16px 18px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.85);
  border: 1px solid rgba(221, 232, 240, 0.9);
}

.hero-facts span,
.schedule-card span {
  display: block;
  color: #7b8496;
}

.hero-facts strong,
.schedule-card strong {
  display: block;
  margin-top: 10px;
  color: #152033;
}

.content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 18px;
}

.tabs-card,
.side-card,
.inner-card {
  border-radius: 22px;
  border: 1px solid #e7edf6;
}

.overview-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(320px, 0.9fr);
  gap: 16px;
}

.safety-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.inner-head h3,
.section-head h3 {
  margin: 0;
  font-size: 18px;
  color: #182848;
}

.section-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.section-head p {
  margin: 6px 0 0;
  color: #7b8496;
}

.template-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.template-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 16px;
  background: #f8fafc;
  border: 1px solid #edf2f7;
}

.template-card p {
  margin: 8px 0 0;
  color: #6b7280;
}

.template-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px 18px;
  margin: 0;
}

.info-grid div,
.stat-item {
  padding: 14px 16px;
  border-radius: 16px;
  background: #f8fafc;
  border: 1px solid #edf2f7;
}

.info-grid dt {
  color: #7b8496;
  margin-bottom: 8px;
}

.info-grid dd {
  margin: 0;
  color: #182848;
  line-height: 1.7;
}

.wide {
  grid-column: 1 / -1;
}

.timeline-panel,
.log-panel,
.side-log {
  padding: 14px 16px;
  border-radius: 16px;
  background: #f8fafc;
  border: 1px solid #edf2f7;
}

.timeline-panel p,
.log-panel p,
.side-log p,
.schedule-card p {
  margin: 8px 0 0;
  color: #6b7280;
  line-height: 1.7;
}

.log-panel__head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.stat-item span,
.member-brief span,
.member-brief small {
  display: block;
  color: #7b8496;
}

.stat-item strong {
  display: block;
  margin-top: 8px;
  font-size: 22px;
  color: #152033;
}

.member-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.member-brief {
  padding: 14px 16px;
  border-radius: 16px;
  background: #f8fafc;
  border: 1px solid #edf2f7;
}

.member-brief strong {
  color: #152033;
}

.schedule-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.schedule-timeline-card {
  margin-top: 12px;
}

.project-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 0 16px;
}

.drawer-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.launch-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.launch-head p {
  margin: 0 0 6px;
  color: #7b8496;
}

.launch-head h3 {
  margin: 0;
  color: #182848;
}

.drawer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

@media (max-width: 1280px) {
  .content-grid,
  .overview-grid,
  .safety-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .hero-facts,
  .schedule-grid,
  .form-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .page-toolbar,
  .hero-title {
    flex-direction: column;
    align-items: flex-start;
  }

  .hero-facts,
  .schedule-grid,
  .form-grid,
  .info-grid,
  .stat-grid,
  .safety-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
