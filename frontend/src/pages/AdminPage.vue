<template>
  <MainLayout>
    <section class="mx-auto w-full max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div v-if="!currentUser" class="rounded-[32px] border border-brand/10 bg-white p-10 text-center shadow-soft">
        <div class="text-xs font-bold uppercase tracking-[0.35em] text-brand">Admin Console</div>
        <h1 class="mt-4 text-4xl font-bold text-slate-900">后台管理</h1>
        <p class="mx-auto mt-4 max-w-2xl text-sm leading-7 text-slate-500">登录管理员邮箱后，可进入后台进行用户治理、内容治理与运营操作。</p>
        <el-button type="danger" class="!mt-8 !border-brand !bg-brand hover:!bg-brand-dark" @click="openAuth('login')">登录管理员邮箱</el-button>
      </div>

      <div v-else-if="!isAdmin" class="rounded-[32px] border border-brand/10 bg-white p-10 text-center shadow-soft">
        <div class="text-xs font-bold uppercase tracking-[0.35em] text-brand">Admin Console</div>
        <h1 class="mt-4 text-4xl font-bold text-slate-900">后台管理</h1>
        <p class="mx-auto mt-4 max-w-2xl text-sm leading-7 text-slate-500">当前邮箱不是管理员，无法访问后台管理能力。</p>
      </div>

      <div v-else class="space-y-6">
        <div class="rounded-[32px] border border-brand/10 bg-white p-8 shadow-soft">
          <div class="flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between">
            <div>
              <div class="text-xs font-bold uppercase tracking-[0.35em] text-brand">Admin Console</div>
              <h1 class="mt-4 text-4xl font-bold text-slate-900">后台管理</h1>
              <p class="mt-3 max-w-3xl text-sm leading-7 text-slate-500">
                统一处理管理员、帖子与评论治理、用户封禁、头衔发放、知识库录入与日志追踪。
              </p>
            </div>
            <div class="flex flex-wrap gap-3">
              <span class="rounded-full bg-brand/8 px-4 py-2 text-xs font-semibold text-brand">{{ adminRoleLabel }}</span>
              <el-button class="!border-brand/15 !text-brand" :loading="loading.any" @click="reloadCurrentTab">刷新当前页</el-button>
            </div>
          </div>
        </div>

        <div class="rounded-[32px] border border-slate-100 bg-white p-5 shadow-soft">
          <el-tabs v-model="activeTab" class="admin-tabs">
            <el-tab-pane v-if="isSuperAdmin" label="管理员" name="admins">
              <AdminAccountsTab
                :form="adminCreateForm"
                :filters="adminFilters"
                :loading-create-admin="loading.createAdmin"
                :accounts="adminAccounts"
                :role-label="roleLabel"
                :format-time="formatTime"
                @create-admin="submitCreateAdmin"
                @reload="loadAdminAccounts"
                @toggle-status="toggleAdminStatus"
              />
            </el-tab-pane>

            <el-tab-pane v-if="isSuperAdmin" label="系统开关" name="feature-switches">
              <AdminFeatureSwitchTab
                :items="featureSwitchItems"
                :loading="featureSwitchLoading"
                :saving-key="featureSwitchSavingKey"
                @reload="loadFeatureSwitches"
                @save="saveFeatureSwitch"
              />
            </el-tab-pane>

            <el-tab-pane label="帖子管理" name="posts">
              <AdminPostsTab
                :total="postTotal"
                :filters="postFilters"
                :posts="adminPosts"
                :pagination="postPagination"
                :format-time="formatTime"
                :post-status-label="postStatusLabel"
                @reload="reloadAdminPostsFirstPage"
                @change-page="handlePostPageChange"
                @change-page-size="handlePostPageSizeChange"
                @view-post="goToPost"
                @approve-post="approvePost"
                @reject-post="rejectPost"
                @toggle-visibility="togglePostVisibility"
                @delete-post="confirmDeletePost"
              />
            </el-tab-pane>

            <el-tab-pane label="评论管理" name="replies">
              <AdminRepliesTab
                :total="replyTotal"
                :filters="replyFilters"
                :replies="adminReplies"
                :pagination="replyPagination"
                :format-time="formatTime"
                :post-status-label="postStatusLabel"
                @reload="reloadAdminRepliesFirstPage"
                @change-page="handleReplyPageChange"
                @change-page-size="handleReplyPageSizeChange"
                @view-post="goToPost"
                @approve-reply="approveReply"
                @reject-reply="rejectReply"
                @toggle-visibility="toggleReplyVisibility"
                @delete-reply="confirmDeleteReply"
              />
            </el-tab-pane>

            <el-tab-pane label="举报处理" name="reports">
              <AdminReportsTab
                :total="reportTotal"
                :pending-total="pendingReportTotal"
                :filters="reportFilters"
                :reports="contentReports"
                :pagination="reportPagination"
                :format-time="formatTime"
                :target-type-label="targetTypeLabel"
                :report-status-label="reportStatusLabel"
                :report-reason-label="reportReasonLabel"
                :report-handle-action-label="reportHandleActionLabel"
                @reload="reloadAdminReportsFirstPage"
                @change-page="handleReportPageChange"
                @change-page-size="handleReportPageSizeChange"
                @view-post="goToPost"
                @hide-target="handleHideReportTarget"
                @delete-target="handleDeleteReportTarget"
                @dismiss-report="handleDismissReport"
              />
            </el-tab-pane>

            <el-tab-pane label="用户治理" name="users">
              <AdminUsersTab
                :total="userTotal"
                :filters="userFilters"
                :users="siteUsers"
                :pagination="userPagination"
                :role-label="roleLabel"
                :can-ban-user="canBanUser"
                @reload="reloadUserListFirstPage"
                @change-page="handleUserPageChange"
                @change-page-size="handleUserPageSizeChange"
                @ban-user="openBanPrompt"
                @unban-user="handleUnbanUser"
              />
            </el-tab-pane>

            <el-tab-pane label="知识库审核" name="knowledge-review">
              <AdminKnowledgeReviewTab
                :total="knowledgeCandidateTotal"
                :filters="knowledgeCandidateFilters"
                :candidates="knowledgeCandidates"
                :pagination="knowledgeCandidatePagination"
                :loading-generate-draft="loading.generateKnowledgeDraft"
                :format-time="formatTime"
                :status-label="knowledgeCandidateStatusLabel"
                :source-label="knowledgeCandidateSourceLabel"
                @reload="reloadKnowledgeCandidateFirstPage"
                @change-page="handleKnowledgeCandidatePageChange"
                @change-page-size="handleKnowledgeCandidatePageSizeChange"
                @scan-candidates="handleScanKnowledgeCandidates"
                @generate-draft="handleGenerateKnowledgeDraft"
                @save-draft="handleSaveKnowledgeDraft"
                @approve-candidate="handleApproveKnowledgeCandidate"
                @reject-candidate="handleRejectKnowledgeCandidate"
              />
            </el-tab-pane>

            <el-tab-pane label="头衔发放" name="titles">
              <AdminTitlesTab
                :grant-title-form="grantTitleForm"
                :title-options="titleOptions"
                :granted-titles="grantedTitles"
                :total="titleGrantTotal"
                :pagination="titlePagination"
                :format-time="formatTime"
                @grant-title="submitGrantTitle"
                @reload="reloadGrantedTitlesFirstPage"
                @change-page="handleTitlePageChange"
                @change-page-size="handleTitlePageSizeChange"
                @revoke-title="revokeGrantedTitle"
              />
            </el-tab-pane>

            <el-tab-pane label="知识库运营" name="knowledge-ops">
              <AdminKnowledgeOpsTab
                :knowledge-form="knowledgeForm"
                :knowledge-filters="knowledgeFilters"
                :knowledge-list="knowledgeList"
                :total="knowledgeTotal"
                :pagination="knowledgePagination"
                :format-time="formatTime"
                :knowledge-status-label="knowledgeStatusLabel"
                @create-knowledge="submitKnowledge"
                @reload-knowledge="reloadKnowledgeFirstPage"
                @change-knowledge-status="changeKnowledgeStatus"
                @change-page="handleKnowledgePageChange"
                @change-page-size="handleKnowledgePageSizeChange"
              />
            </el-tab-pane>

            <el-tab-pane label="操作日志" name="logs">
              <AdminLogsTab
                :log-filters="logFilters"
                :admin-logs="adminLogs"
                :total="adminLogTotal"
                :pagination="logPagination"
                :format-time="formatTime"
                :target-type-label="targetTypeLabel"
                @reload-logs="reloadAdminLogsFirstPage"
                @change-page="handleLogPageChange"
                @change-page-size="handleLogPageSizeChange"
              />
            </el-tab-pane>
          </el-tabs>
        </div>
      </div>
    </section>
  </MainLayout>
</template>

<script setup>
import { onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import AdminAccountsTab from '../components/admin/AdminAccountsTab.vue'
import AdminFeatureSwitchTab from '../components/admin/AdminFeatureSwitchTab.vue'
import AdminKnowledgeOpsTab from '../components/admin/AdminKnowledgeOpsTab.vue'
import AdminKnowledgeReviewTab from '../components/admin/AdminKnowledgeReviewTab.vue'
import AdminLogsTab from '../components/admin/AdminLogsTab.vue'
import AdminPostsTab from '../components/admin/AdminPostsTab.vue'
import AdminReportsTab from '../components/admin/AdminReportsTab.vue'
import AdminRepliesTab from '../components/admin/AdminRepliesTab.vue'
import AdminTitlesTab from '../components/admin/AdminTitlesTab.vue'
import AdminUsersTab from '../components/admin/AdminUsersTab.vue'
import { fetchAdminFeatureSwitches, updateAdminFeatureSwitch } from '../api/admin'
import { useAdminConsole } from '../composables/useAdminConsole'
import MainLayout from '../layouts/MainLayout.vue'
import { useAppShell } from '../stores/appShell'

const { currentUser, ensureShellReady, openAuth, refreshFeatureSwitches } = useAppShell()
const featureSwitchItems = ref([])
const featureSwitchLoading = ref(false)
const featureSwitchSavingKey = ref('')
const {
  activeTab,
  loading,
  adminAccounts,
  adminPosts,
  adminReplies,
  contentReports,
  siteUsers,
  titleOptions,
  grantedTitles,
  knowledgeList,
  knowledgeCandidates,
  adminLogs,
  postTotal,
  replyTotal,
  reportTotal,
  pendingReportTotal,
  userTotal,
  knowledgeCandidateTotal,
  knowledgeTotal,
  titleGrantTotal,
  adminLogTotal,
  adminFilters,
  postFilters,
  replyFilters,
  reportFilters,
  userFilters,
  knowledgeFilters,
  knowledgeCandidateFilters,
  logFilters,
  adminCreateForm,
  grantTitleForm,
  knowledgeForm,
  postPagination,
  replyPagination,
  reportPagination,
  userPagination,
  titlePagination,
  logPagination,
  knowledgePagination,
  knowledgeCandidatePagination,
  isAdmin,
  isSuperAdmin,
  adminRoleLabel,
  roleLabel,
  postStatusLabel,
  reportStatusLabel,
  reportReasonLabel,
  reportHandleActionLabel,
  knowledgeStatusLabel,
  knowledgeCandidateStatusLabel,
  knowledgeCandidateSourceLabel,
  formatTime,
  targetTypeLabel,
  canBanUser,
  goToPost,
  loadAdminAccounts,
  loadAdminPosts,
  loadAdminReplies,
  loadAdminReports,
  loadUserList,
  loadKnowledgeList,
  loadKnowledgeCandidates,
  loadAdminLogs,
  reloadCurrentTab,
  submitCreateAdmin,
  toggleAdminStatus,
  togglePostVisibility,
  confirmDeletePost,
  approvePost,
  rejectPost,
  toggleReplyVisibility,
  confirmDeleteReply,
  approveReply,
  rejectReply,
  handleHideReportTarget,
  handleDeleteReportTarget,
  handleDismissReport,
  openBanPrompt,
  handleUnbanUser,
  submitGrantTitle,
  revokeGrantedTitle,
  submitKnowledge,
  changeKnowledgeStatus,
  handlePostPageChange,
  handlePostPageSizeChange,
  reloadAdminPostsFirstPage,
  handleReplyPageChange,
  handleReplyPageSizeChange,
  reloadAdminRepliesFirstPage,
  handleReportPageChange,
  handleReportPageSizeChange,
  reloadAdminReportsFirstPage,
  handleUserPageChange,
  handleUserPageSizeChange,
  reloadUserListFirstPage,
  handleTitlePageChange,
  handleTitlePageSizeChange,
  reloadGrantedTitlesFirstPage,
  handleLogPageChange,
  handleLogPageSizeChange,
  reloadAdminLogsFirstPage,
  handleKnowledgePageChange,
  handleKnowledgePageSizeChange,
  reloadKnowledgeFirstPage,
  handleKnowledgeCandidatePageChange,
  handleKnowledgeCandidatePageSizeChange,
  reloadKnowledgeCandidateFirstPage,
  handleScanKnowledgeCandidates,
  handleGenerateKnowledgeDraft,
  handleSaveKnowledgeDraft,
  handleApproveKnowledgeCandidate,
  handleRejectKnowledgeCandidate
} = useAdminConsole({ currentUser })

async function loadFeatureSwitches() {
  if (!isSuperAdmin.value) return
  featureSwitchLoading.value = true
  try {
    featureSwitchItems.value = await fetchAdminFeatureSwitches()
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    featureSwitchLoading.value = false
  }
}

async function saveFeatureSwitch(payload) {
  featureSwitchSavingKey.value = payload.featureKey
  try {
    await updateAdminFeatureSwitch(payload.featureKey, {
      enabled: payload.enabled,
      closeMessage: payload.closeMessage
    })
    ElMessage.success('系统开关已更新')
    await Promise.all([loadFeatureSwitches(), refreshFeatureSwitches()])
  } catch (error) {
    ElMessage.error(error.message)
  } finally {
    featureSwitchSavingKey.value = ''
  }
}

onMounted(async () => {
  await ensureShellReady()
  if (isAdmin.value) {
    if (isSuperAdmin.value) {
      await loadFeatureSwitches()
    }
    await reloadCurrentTab()
  }
})

watch(
  () => activeTab.value,
  async (tab) => {
    if (tab === 'feature-switches' && isSuperAdmin.value && !featureSwitchItems.value.length) {
      await loadFeatureSwitches()
    }
  }
)
</script>

<style scoped>
:deep(.admin-tabs .el-tabs__item.is-active) {
  color: #8b261e;
}

:deep(.admin-tabs .el-tabs__active-bar) {
  background-color: #8b261e;
}
</style>
