import { computed, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  approveAdminPost,
  approveAdminReply,
  banUser,
  createAdminUser,
  createKnowledge,
  deleteAdminPost,
  deleteAdminReply,
  dismissAdminReport,
  approveKnowledgeCandidate,
  fetchAdminLogs,
  fetchKnowledgeCandidates,
  fetchAdminPosts,
  fetchAdminReports,
  fetchAdminReplies,
  fetchAdminUsers,
  fetchGrantedTitles,
  fetchKnowledgeList,
  fetchTitles,
  generateKnowledgeCandidateDraft,
  grantTitle,
  rejectKnowledgeCandidate,
  rejectAdminPost,
  rejectAdminReply,
  resolveAdminReport,
  revokeTitle,
  saveKnowledgeCandidateDraft,
  scanKnowledgeCandidates,
  unbanUser,
  updateAdminPostVisibility,
  updateAdminReplyVisibility,
  updateAdminUserStatus,
  updateKnowledgeStatus
} from '../api/admin'

const LIST_FETCH_SIZE = 100

export function useAdminConsole(appShell) {
  const router = useRouter()
  const { currentUser } = appShell

  const activeTab = ref('posts')
  const loading = reactive({
    any: false,
    createAdmin: false,
    generateKnowledgeDraft: false
  })

  const adminAccounts = ref([])
  const adminPosts = ref([])
  const adminReplies = ref([])
  const contentReports = ref([])
  const siteUsers = ref([])
  const titleOptions = ref([])
  const grantedTitles = ref([])
  const knowledgeList = ref([])
  const knowledgeCandidates = ref([])
  const adminLogs = ref([])
  const postTotal = ref(0)
  const replyTotal = ref(0)
  const reportTotal = ref(0)
  const pendingReportTotal = ref(0)
  const userTotal = ref(0)
  const knowledgeCandidateTotal = ref(0)
  const knowledgeTotal = ref(0)
  const titleGrantTotal = ref(0)
  const adminLogTotal = ref(0)

  const adminFilters = reactive({ keyword: '', status: null })
  const postFilters = reactive({ keyword: '', status: null, visibility: null })
  const replyFilters = reactive({ keyword: '', postId: '', status: null, visibility: null })
  const reportFilters = reactive({ keyword: '', status: 0, targetType: null, reasonType: null })
  const userFilters = reactive({ keyword: '', role: null, status: null })
  const knowledgeFilters = reactive({ keyword: '', status: null, category: '' })
  const knowledgeCandidateFilters = reactive({ keyword: '', status: null, sourceType: 2 })
  const logFilters = reactive({ targetType: null, operationType: '' })

  const adminCreateForm = reactive({ email: '', password: '', nickname: '' })
  const grantTitleForm = reactive({ email: '', titleId: null, wearing: true, remark: '' })
  const knowledgeForm = reactive({ questionText: '', answerText: '', category: '', rewardPoints: '' })
  const postPagination = reactive({ pageNum: 1, pageSize: 10 })
  const replyPagination = reactive({ pageNum: 1, pageSize: 10 })
  const reportPagination = reactive({ pageNum: 1, pageSize: 10 })
  const userPagination = reactive({ pageNum: 1, pageSize: 10 })
  const titlePagination = reactive({ pageNum: 1, pageSize: 10 })
  const logPagination = reactive({ pageNum: 1, pageSize: 10 })
  const knowledgePagination = reactive({ pageNum: 1, pageSize: 10 })
  const knowledgeCandidatePagination = reactive({ pageNum: 1, pageSize: 10 })

  const isAdmin = computed(() => [8, 9].includes(currentUser.value?.role))
  const isSuperAdmin = computed(() => currentUser.value?.role === 9)
  const adminRoleLabel = computed(() => (isSuperAdmin.value ? '超级管理员权限' : '管理员权限'))

  function roleLabel(role) {
    if (role === 9) return '超级管理员'
    if (role === 8) return '管理员'
    if (role === 2) return '老生'
    if (role === 1) return '新生'
    return '用户'
  }

  function postStatusLabel(status) {
    if (status === 0) return '审核中'
    if (status === 1) return '已发布'
    if (status === 2) return '已驳回'
    if (status === 3) return '已隐藏'
    return '未知状态'
  }

  function knowledgeStatusLabel(status) {
    if (status === 1) return '待同步检索库'
    if (status === 2) return '已启用'
    if (status === 4) return '已下线'
    return '其他状态'
  }

  function reportStatusLabel(status) {
    if (status === 0) return '待处理'
    if (status === 1) return '已处理'
    if (status === 2) return '已驳回'
    return '未知状态'
  }

  function reportReasonLabel(reasonType) {
    if (reasonType === 1) return '色情低俗'
    if (reasonType === 2) return '人身攻击'
    if (reasonType === 3) return '广告引流'
    if (reasonType === 4) return '涉政违法'
    if (reasonType === 5) return '造谣诈骗'
    if (reasonType === 6) return '其他'
    return '未知原因'
  }

  function reportHandleActionLabel(action) {
    if (action === 1) return '隐藏内容'
    if (action === 2) return '删除内容'
    if (action === 3) return '驳回举报'
    return '待处理'
  }

  function knowledgeCandidateStatusLabel(status) {
    if (status === 0) return '待审核'
    if (status === 1) return '草稿待确认'
    if (status === 2) return '已驳回'
    if (status === 3) return '已入库'
    return '未知状态'
  }

  function knowledgeCandidateSourceLabel(sourceType) {
    if (sourceType === 1) return '论坛帖子'
    if (sourceType === 2) return '论坛回复'
    return '未知来源'
  }

  function formatTime(value) {
    if (!value) return '刚刚'
    return new Date(value).toLocaleString('zh-CN', {
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      minute: '2-digit'
    })
  }

  function targetTypeLabel(targetType) {
    if (targetType === 1) return '用户'
    if (targetType === 2) return '帖子'
    if (targetType === 3) return '评论'
    if (targetType === 4) return '知识库'
    if (targetType === 5) return '举报单'
    if (targetType === 6) return '头衔'
    if (targetType === 7) return '系统开关'
    return '其他'
  }

  function canBanUser(user) {
    if (!user) return false
    if (user.role === 9) return false
    if (isSuperAdmin.value) return true
    return isAdmin.value && user.role < 8
  }

  function goToPost(postId) {
    router.push(`/forum/${postId}`)
  }

  async function loadAdminAccounts() {
    if (!isSuperAdmin.value) return
    const adminPage = await fetchAdminUsers({
      pageNum: 1,
      pageSize: LIST_FETCH_SIZE,
      role: 8,
      status: adminFilters.status,
      keyword: adminFilters.keyword || undefined
    })
    const superAdminPage = await fetchAdminUsers({
      pageNum: 1,
      pageSize: LIST_FETCH_SIZE,
      role: 9,
      status: adminFilters.status,
      keyword: adminFilters.keyword || undefined
    })
    adminAccounts.value = [...(superAdminPage.records || []), ...(adminPage.records || [])]
  }

  async function loadAdminPosts() {
    const page = await fetchAdminPosts({
      pageNum: postPagination.pageNum,
      pageSize: postPagination.pageSize,
      keyword: postFilters.keyword || undefined,
      status: postFilters.status,
      visibility: postFilters.visibility
    })
    adminPosts.value = page.records || []
    postTotal.value = page.total ?? adminPosts.value.length
    postPagination.pageNum = Number(page.pageNum || postPagination.pageNum)
    postPagination.pageSize = Number(page.pageSize || postPagination.pageSize)
  }

  async function loadAdminReplies() {
    const page = await fetchAdminReplies({
      pageNum: replyPagination.pageNum,
      pageSize: replyPagination.pageSize,
      keyword: replyFilters.keyword || undefined,
      postId: replyFilters.postId ? Number(replyFilters.postId) : undefined,
      status: replyFilters.status,
      visibility: replyFilters.visibility
    })
    adminReplies.value = page.records || []
    replyTotal.value = page.total ?? adminReplies.value.length
    replyPagination.pageNum = Number(page.pageNum || replyPagination.pageNum)
    replyPagination.pageSize = Number(page.pageSize || replyPagination.pageSize)
  }

  async function loadAdminReports() {
    const [page, pendingPage] = await Promise.all([
      fetchAdminReports({
        pageNum: reportPagination.pageNum,
        pageSize: reportPagination.pageSize,
        keyword: reportFilters.keyword || undefined,
        status: reportFilters.status,
        targetType: reportFilters.targetType,
        reasonType: reportFilters.reasonType
      }),
      fetchAdminReports({
        pageNum: 1,
        pageSize: 1,
        status: 0
      })
    ])
    contentReports.value = page.records || []
    reportTotal.value = page.total ?? contentReports.value.length
    pendingReportTotal.value = pendingPage.total ?? 0
    reportPagination.pageNum = Number(page.pageNum || reportPagination.pageNum)
    reportPagination.pageSize = Number(page.pageSize || reportPagination.pageSize)
  }

  async function loadUserList() {
    const page = await fetchAdminUsers({
      pageNum: userPagination.pageNum,
      pageSize: userPagination.pageSize,
      keyword: userFilters.keyword || undefined,
      role: userFilters.role,
      status: userFilters.status
    })
    siteUsers.value = page.records || []
    userTotal.value = page.total ?? siteUsers.value.length
    userPagination.pageNum = Number(page.pageNum || userPagination.pageNum)
    userPagination.pageSize = Number(page.pageSize || userPagination.pageSize)
  }

  async function loadTitleOptions() {
    titleOptions.value = await fetchTitles()
  }

  async function loadGrantedTitles() {
    const page = await fetchGrantedTitles({
      pageNum: titlePagination.pageNum,
      pageSize: titlePagination.pageSize
    })
    grantedTitles.value = page.records || []
    titleGrantTotal.value = page.total ?? grantedTitles.value.length
    titlePagination.pageNum = Number(page.pageNum || titlePagination.pageNum)
    titlePagination.pageSize = Number(page.pageSize || titlePagination.pageSize)
  }

  async function loadKnowledgeList() {
    const page = await fetchKnowledgeList({
      pageNum: knowledgePagination.pageNum,
      pageSize: knowledgePagination.pageSize,
      keyword: knowledgeFilters.keyword || undefined,
      status: knowledgeFilters.status,
      category: knowledgeFilters.category || undefined
    })
    knowledgeList.value = page.records || []
    knowledgeTotal.value = page.total ?? knowledgeList.value.length
    knowledgePagination.pageNum = Number(page.pageNum || knowledgePagination.pageNum)
    knowledgePagination.pageSize = Number(page.pageSize || knowledgePagination.pageSize)
  }

  async function loadKnowledgeCandidates() {
    const page = await fetchKnowledgeCandidates({
      pageNum: knowledgeCandidatePagination.pageNum,
      pageSize: knowledgeCandidatePagination.pageSize,
      keyword: knowledgeCandidateFilters.keyword || undefined,
      status: knowledgeCandidateFilters.status,
      sourceType: knowledgeCandidateFilters.sourceType
    })
    knowledgeCandidates.value = page.records || []
    knowledgeCandidateTotal.value = page.total ?? knowledgeCandidates.value.length
    knowledgeCandidatePagination.pageNum = Number(page.pageNum || knowledgeCandidatePagination.pageNum)
    knowledgeCandidatePagination.pageSize = Number(page.pageSize || knowledgeCandidatePagination.pageSize)
  }

  async function loadAdminLogs() {
    const page = await fetchAdminLogs({
      pageNum: logPagination.pageNum,
      pageSize: logPagination.pageSize,
      targetType: logFilters.targetType,
      operationType: logFilters.operationType || undefined
    })
    adminLogs.value = page.records || []
    adminLogTotal.value = page.total ?? adminLogs.value.length
    logPagination.pageNum = Number(page.pageNum || logPagination.pageNum)
    logPagination.pageSize = Number(page.pageSize || logPagination.pageSize)
  }

  async function reloadCurrentTab() {
    if (!isAdmin.value) return
    loading.any = true
    try {
      if (activeTab.value === 'admins' && isSuperAdmin.value) {
        await loadAdminAccounts()
      } else if (activeTab.value === 'posts') {
        await loadAdminPosts()
      } else if (activeTab.value === 'replies') {
        await loadAdminReplies()
      } else if (activeTab.value === 'reports') {
        await loadAdminReports()
      } else if (activeTab.value === 'users') {
        await loadUserList()
      } else if (activeTab.value === 'knowledge-review') {
        await loadKnowledgeCandidates()
      } else if (activeTab.value === 'titles') {
        await Promise.all([loadTitleOptions(), loadGrantedTitles()])
      } else if (activeTab.value === 'knowledge-ops') {
        await loadKnowledgeList()
      } else if (activeTab.value === 'logs') {
        await loadAdminLogs()
      }
    } catch (error) {
      ElMessage.error(error.message)
    } finally {
      loading.any = false
    }
  }

  async function submitCreateAdmin() {
    if (!adminCreateForm.email.trim() || !adminCreateForm.password.trim() || !adminCreateForm.nickname.trim()) {
      ElMessage.warning('请完整填写管理员邮箱信息')
      return
    }
    loading.createAdmin = true
    try {
      await createAdminUser({
        email: adminCreateForm.email.trim(),
        password: adminCreateForm.password.trim(),
        nickname: adminCreateForm.nickname.trim()
      })
      adminCreateForm.email = ''
      adminCreateForm.password = ''
      adminCreateForm.nickname = ''
      ElMessage.success('管理员已创建')
      await loadAdminAccounts()
    } catch (error) {
      ElMessage.error(error.message)
    } finally {
      loading.createAdmin = false
    }
  }

  async function toggleAdminStatus(user) {
    try {
      await updateAdminUserStatus(user.id, user.status === 1 ? 0 : 1)
      ElMessage.success(user.status === 1 ? '管理员已禁用' : '管理员已启用')
      await loadAdminAccounts()
    } catch (error) {
      ElMessage.error(error.message)
    }
  }

  async function togglePostVisibility(post) {
    try {
      const { value } = await ElMessageBox.prompt(
        post.visibility === 1 ? `确认隐藏帖子《${post.title}》？` : `确认恢复帖子《${post.title}》为可见？`,
        post.visibility === 1 ? '隐藏帖子' : '恢复帖子',
        {
          confirmButtonText: '确认',
          cancelButtonText: '取消',
          inputPlaceholder: '操作原因（可选）'
        }
      )
      await updateAdminPostVisibility(post.id, {
        visible: post.visibility !== 1,
        reason: value || (post.visibility === 1 ? '后台隐藏帖子' : '后台恢复帖子')
      })
      ElMessage.success(post.visibility === 1 ? '帖子已隐藏' : '帖子已恢复可见')
      await loadAdminPosts()
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message || '操作失败')
    }
  }

  async function confirmDeletePost(post) {
    try {
      const { value } = await ElMessageBox.prompt(`确认删除帖子《${post.title}》？可填写删除原因。`, '删除帖子', {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        inputPlaceholder: '删除原因（可选）'
      })
      await deleteAdminPost(post.id, { reason: value || '后台手动删除帖子' })
      adminPosts.value = adminPosts.value.filter((item) => item.id !== post.id)
      postTotal.value = Math.max(0, Number(postTotal.value || 0) - 1)
      if (!adminPosts.value.length && postPagination.pageNum > 1) {
        postPagination.pageNum -= 1
      }
      ElMessage.success('帖子已删除')
      await loadAdminPosts()
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message || '删除失败')
    }
  }

  async function approvePost(post) {
    try {
      await approveAdminPost(post.id)
      ElMessage.success('帖子已审核通过')
      await loadAdminPosts()
    } catch (error) {
      ElMessage.error(error.message || '审核通过失败')
    }
  }

  async function rejectPost(post) {
    try {
      const { value } = await ElMessageBox.prompt(`确认驳回帖子《${post.title}》？请填写驳回原因。`, '驳回帖子', {
        confirmButtonText: '确认驳回',
        cancelButtonText: '取消',
        inputPlaceholder: '驳回原因',
        inputValidator: (inputValue) => {
          if (!inputValue || !inputValue.trim()) {
            return '请填写驳回原因'
          }
          return true
        }
      })
      await rejectAdminPost(post.id, { reason: value.trim() })
      ElMessage.success('帖子已驳回')
      await loadAdminPosts()
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message || '驳回失败')
    }
  }

  async function toggleReplyVisibility(reply) {
    try {
      const { value } = await ElMessageBox.prompt(
        reply.visibility === 1 ? '确认隐藏该评论？' : '确认恢复该评论为可见？',
        reply.visibility === 1 ? '隐藏评论' : '恢复评论',
        {
          confirmButtonText: '确认',
          cancelButtonText: '取消',
          inputPlaceholder: '操作原因（可选）'
        }
      )
      await updateAdminReplyVisibility(reply.id, {
        visible: reply.visibility !== 1,
        reason: value || (reply.visibility === 1 ? '后台隐藏评论' : '后台恢复评论')
      })
      ElMessage.success(reply.visibility === 1 ? '评论已隐藏' : '评论已恢复可见')
      await loadAdminReplies()
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message || '操作失败')
    }
  }

  async function confirmDeleteReply(reply) {
    try {
      const { value } = await ElMessageBox.prompt('确认删除该评论？可填写删除原因。', '删除评论', {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        inputPlaceholder: '删除原因（可选）'
      })
      await deleteAdminReply(reply.id, { reason: value || '后台手动删除评论' })
      ElMessage.success('评论已删除')
      await loadAdminReplies()
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message || '删除失败')
    }
  }

  async function handleHideReportTarget(report) {
    try {
      const { value } = await ElMessageBox.prompt(
        `确认采纳该举报并隐藏${targetTypeLabel(report.targetType)}？`,
        '处理举报',
        {
          confirmButtonText: '确认隐藏',
          cancelButtonText: '取消',
          inputPlaceholder: '处理备注'
        }
      )
      const remark = String(value || '').trim() || '举报属实，已隐藏内容'
      await resolveAdminReport(report.id, { action: 1, remark })
      ElMessage.success('举报已处理，内容已隐藏')
      await Promise.all([loadAdminReports(), loadAdminLogs()])
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message || '处理失败')
    }
  }

  async function handleDeleteReportTarget(report) {
    try {
      const { value } = await ElMessageBox.prompt(
        `确认采纳该举报并删除${targetTypeLabel(report.targetType)}？`,
        '处理举报',
        {
          confirmButtonText: '确认删除',
          cancelButtonText: '取消',
          inputPlaceholder: '处理备注'
        }
      )
      const remark = String(value || '').trim() || '举报属实，已删除内容'
      await resolveAdminReport(report.id, { action: 2, remark })
      ElMessage.success('举报已处理，内容已删除')
      await Promise.all([loadAdminReports(), loadAdminLogs()])
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message || '处理失败')
    }
  }

  async function handleDismissReport(report) {
    try {
      const { value } = await ElMessageBox.prompt('请填写驳回举报的原因', '驳回举报', {
        confirmButtonText: '确认驳回',
        cancelButtonText: '取消',
        inputPlaceholder: '驳回原因',
        inputValidator: (inputValue) => {
          if (!inputValue || !inputValue.trim()) {
            return '请填写驳回原因'
          }
          return true
        }
      })
      await dismissAdminReport(report.id, { remark: value.trim() })
      ElMessage.success('举报已驳回')
      await Promise.all([loadAdminReports(), loadAdminLogs()])
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message || '处理失败')
    }
  }

  async function approveReply(reply) {
    try {
      await approveAdminReply(reply.id)
      ElMessage.success('评论已审核通过')
      await loadAdminReplies()
    } catch (error) {
      ElMessage.error(error.message || '审核通过失败')
    }
  }

  async function rejectReply(reply) {
    try {
      const { value } = await ElMessageBox.prompt('确认驳回该评论？请填写驳回原因。', '驳回评论', {
        confirmButtonText: '确认驳回',
        cancelButtonText: '取消',
        inputPlaceholder: '驳回原因',
        inputValidator: (inputValue) => {
          if (!inputValue || !inputValue.trim()) {
            return '请填写驳回原因'
          }
          return true
        }
      })
      await rejectAdminReply(reply.id, { reason: value.trim() })
      ElMessage.success('评论已驳回')
      await loadAdminReplies()
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message || '驳回失败')
    }
  }

  async function openBanPrompt(user) {
    try {
      const { value } = await ElMessageBox.prompt(`请输入封禁用户 ${user.nickname} 的原因`, '封禁用户', {
        confirmButtonText: '确认封禁',
        cancelButtonText: '取消',
        inputPlaceholder: '封禁原因'
      })
      await banUser(user.id, { reason: value || '后台手动封禁', banExpireAt: null })
      ElMessage.success('用户已封禁')
      await loadUserList()
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message || '封禁失败')
    }
  }

  async function handleUnbanUser(user) {
    try {
      await unbanUser(user.id)
      ElMessage.success('用户已解封')
      await loadUserList()
    } catch (error) {
      ElMessage.error(error.message)
    }
  }

  async function submitGrantTitle() {
    const email = String(grantTitleForm.email || '').trim()
    if (!email || !grantTitleForm.titleId) {
      ElMessage.warning('请填写邮箱并选择头衔')
      return
    }
    try {
      await grantTitle({
        email,
        titleId: grantTitleForm.titleId,
        wearing: grantTitleForm.wearing,
        remark: grantTitleForm.remark
      })
      ElMessage.success('头衔已授予')
      grantTitleForm.email = ''
      grantTitleForm.titleId = null
      grantTitleForm.wearing = true
      grantTitleForm.remark = ''
      titlePagination.pageNum = 1
      await Promise.all([loadGrantedTitles(), loadAdminLogs()])
    } catch (error) {
      ElMessage.error(error.message)
    }
  }

  async function revokeGrantedTitle(grant) {
    try {
      const { value } = await ElMessageBox.prompt(`确认撤销 ${grant.userNickname} 的头衔「${grant.titleName}」？`, '撤销头衔', {
        confirmButtonText: '确认撤销',
        cancelButtonText: '取消',
        inputPlaceholder: '撤销原因（可选）'
      })
      await revokeTitle(grant.id, { reason: value || '后台撤销头衔' })
      ElMessage.success('头衔已撤销')
      titlePagination.pageNum = 1
      await Promise.all([loadGrantedTitles(), loadAdminLogs()])
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message)
    }
  }

  async function submitKnowledge() {
    if (!knowledgeForm.questionText.trim() || !knowledgeForm.answerText.trim()) {
      ElMessage.warning('请填写知识库问题和答案')
      return
    }
    try {
      await createKnowledge({
        questionText: knowledgeForm.questionText.trim(),
        answerText: knowledgeForm.answerText.trim(),
        category: knowledgeForm.category.trim() || null,
        rewardPoints: knowledgeForm.rewardPoints ? Number(knowledgeForm.rewardPoints) : 0
      })
      ElMessage.success('知识库条目已创建')
      knowledgeForm.questionText = ''
      knowledgeForm.answerText = ''
      knowledgeForm.category = ''
      knowledgeForm.rewardPoints = ''
      knowledgePagination.pageNum = 1
      await Promise.all([loadKnowledgeList(), loadAdminLogs()])
    } catch (error) {
      ElMessage.error(error.message)
    }
  }

  async function changeKnowledgeStatus(item, status) {
    try {
      const { value } = await ElMessageBox.prompt(
        `确认将知识条目改为「${knowledgeStatusLabel(status)}」？`,
        '更新知识条目状态',
        {
          confirmButtonText: '确认',
          cancelButtonText: '取消',
          inputPlaceholder: '变更原因（可选）'
        }
      )
      await updateKnowledgeStatus(item.id, {
        status,
        reason: value || `后台更新为${knowledgeStatusLabel(status)}`
      })
      ElMessage.success('知识条目状态已更新')
      await Promise.all([loadKnowledgeList(), loadAdminLogs()])
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message)
    }
  }

  async function handleKnowledgePageChange(pageNum) {
    knowledgePagination.pageNum = pageNum
    await loadKnowledgeList()
  }

  async function handleKnowledgePageSizeChange(pageSize) {
    knowledgePagination.pageSize = pageSize
    knowledgePagination.pageNum = 1
    await loadKnowledgeList()
  }

  async function reloadKnowledgeFirstPage() {
    knowledgePagination.pageNum = 1
    await loadKnowledgeList()
  }

  async function handlePostPageChange(pageNum) {
    postPagination.pageNum = pageNum
    await loadAdminPosts()
  }

  async function handlePostPageSizeChange(pageSize) {
    postPagination.pageSize = pageSize
    postPagination.pageNum = 1
    await loadAdminPosts()
  }

  async function reloadAdminPostsFirstPage() {
    postPagination.pageNum = 1
    await loadAdminPosts()
  }

  async function handleReplyPageChange(pageNum) {
    replyPagination.pageNum = pageNum
    await loadAdminReplies()
  }

  async function handleReplyPageSizeChange(pageSize) {
    replyPagination.pageSize = pageSize
    replyPagination.pageNum = 1
    await loadAdminReplies()
  }

  async function reloadAdminRepliesFirstPage() {
    replyPagination.pageNum = 1
    await loadAdminReplies()
  }

  async function handleReportPageChange(pageNum) {
    reportPagination.pageNum = pageNum
    await loadAdminReports()
  }

  async function handleReportPageSizeChange(pageSize) {
    reportPagination.pageSize = pageSize
    reportPagination.pageNum = 1
    await loadAdminReports()
  }

  async function reloadAdminReportsFirstPage() {
    reportPagination.pageNum = 1
    await loadAdminReports()
  }

  async function handleUserPageChange(pageNum) {
    userPagination.pageNum = pageNum
    await loadUserList()
  }

  async function handleUserPageSizeChange(pageSize) {
    userPagination.pageSize = pageSize
    userPagination.pageNum = 1
    await loadUserList()
  }

  async function reloadUserListFirstPage() {
    userPagination.pageNum = 1
    await loadUserList()
  }

  async function handleTitlePageChange(pageNum) {
    titlePagination.pageNum = pageNum
    await loadGrantedTitles()
  }

  async function handleTitlePageSizeChange(pageSize) {
    titlePagination.pageSize = pageSize
    titlePagination.pageNum = 1
    await loadGrantedTitles()
  }

  async function reloadGrantedTitlesFirstPage() {
    titlePagination.pageNum = 1
    await loadGrantedTitles()
  }

  async function handleLogPageChange(pageNum) {
    logPagination.pageNum = pageNum
    await loadAdminLogs()
  }

  async function handleLogPageSizeChange(pageSize) {
    logPagination.pageSize = pageSize
    logPagination.pageNum = 1
    await loadAdminLogs()
  }

  async function reloadAdminLogsFirstPage() {
    logPagination.pageNum = 1
    await loadAdminLogs()
  }

  async function handleKnowledgeCandidatePageChange(pageNum) {
    knowledgeCandidatePagination.pageNum = pageNum
    await loadKnowledgeCandidates()
  }

  async function handleKnowledgeCandidatePageSizeChange(pageSize) {
    knowledgeCandidatePagination.pageSize = pageSize
    knowledgeCandidatePagination.pageNum = 1
    await loadKnowledgeCandidates()
  }

  async function reloadKnowledgeCandidateFirstPage() {
    knowledgeCandidatePagination.pageNum = 1
    await loadKnowledgeCandidates()
  }

  async function handleScanKnowledgeCandidates() {
    try {
      const result = await scanKnowledgeCandidates()
      ElMessage.success(`扫描完成，新增 ${result.createdCount || 0} 条，跳过 ${result.skippedCount || 0} 条`)
      knowledgeCandidatePagination.pageNum = 1
      await Promise.all([loadKnowledgeCandidates(), loadAdminLogs()])
    } catch (error) {
      ElMessage.error(error.message)
    }
  }

  async function handleGenerateKnowledgeDraft(candidate) {
    try {
      loading.generateKnowledgeDraft = true
      const result = await generateKnowledgeCandidateDraft(candidate.id)
      candidate.applyDraft?.(result)
      ElMessage.success('知识草稿已生成')
      await loadKnowledgeCandidates()
    } catch (error) {
      ElMessage.error(error.message)
    } finally {
      loading.generateKnowledgeDraft = false
    }
  }

  async function handleSaveKnowledgeDraft(payload) {
    try {
      await saveKnowledgeCandidateDraft(payload.id, {
        questionText: payload.questionText,
        answerText: payload.answerText,
        category: payload.category,
        contextText: payload.contextText
      })
      ElMessage.success('草稿已保存')
      await loadKnowledgeCandidates()
    } catch (error) {
      ElMessage.error(error.message)
      throw error
    }
  }

  async function handleApproveKnowledgeCandidate(candidate) {
    try {
      if (candidate.questionText && candidate.answerText) {
        await saveKnowledgeCandidateDraft(candidate.id, {
          questionText: candidate.questionText,
          answerText: candidate.answerText,
          category: candidate.category,
          contextText: candidate.contextText
        })
      }
      await approveKnowledgeCandidate(candidate.id)
      ElMessage.success('候选问题已成功入库')
      await Promise.all([loadKnowledgeCandidates(), loadKnowledgeList(), loadAdminLogs()])
    } catch (error) {
      ElMessage.error(error.message)
    }
  }

  async function handleRejectKnowledgeCandidate(candidate) {
    try {
      const { value } = await ElMessageBox.prompt('请输入驳回原因', '驳回候选问题', {
        confirmButtonText: '确认驳回',
        cancelButtonText: '取消',
        inputPlaceholder: '驳回原因'
      })
      await rejectKnowledgeCandidate(candidate.id, { reason: value || '后台驳回候选问题' })
      ElMessage.success('候选问题已驳回')
      await Promise.all([loadKnowledgeCandidates(), loadAdminLogs()])
    } catch (error) {
      if (error === 'cancel' || error === 'close') return
      ElMessage.error(error.message)
    }
  }

  watch(
    () => activeTab.value,
    async () => {
      if (isAdmin.value) {
        await reloadCurrentTab()
      }
    }
  )

  watch(
    () => currentUser.value?.id,
    async (nextId) => {
      if (nextId && isAdmin.value) {
        await reloadCurrentTab()
        return
      }
      adminAccounts.value = []
      adminPosts.value = []
      adminReplies.value = []
      contentReports.value = []
      siteUsers.value = []
      titleOptions.value = []
      grantedTitles.value = []
      knowledgeList.value = []
      knowledgeCandidates.value = []
      adminLogs.value = []
      postTotal.value = 0
      replyTotal.value = 0
      reportTotal.value = 0
      pendingReportTotal.value = 0
      userTotal.value = 0
      knowledgeCandidateTotal.value = 0
      knowledgeTotal.value = 0
      titleGrantTotal.value = 0
      adminLogTotal.value = 0
      postPagination.pageNum = 1
      postPagination.pageSize = 10
      replyPagination.pageNum = 1
      replyPagination.pageSize = 10
      reportPagination.pageNum = 1
      reportPagination.pageSize = 10
      userPagination.pageNum = 1
      userPagination.pageSize = 10
      titlePagination.pageNum = 1
      titlePagination.pageSize = 10
      logPagination.pageNum = 1
      logPagination.pageSize = 10
      knowledgePagination.pageNum = 1
      knowledgePagination.pageSize = 10
      knowledgeCandidatePagination.pageNum = 1
      knowledgeCandidatePagination.pageSize = 10
    }
  )

  return {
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
  }
}
