import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchCurrentUser, login, logout, register, sendRegisterCode } from '../api/auth'
import { fetchPublicFeatureSwitches } from '../api/system'

const currentUser = ref(null)
const healthStatus = ref('CHECKING')
const authDialogVisible = ref(false)
const authMode = ref('login')
const initialized = ref(false)
const featureSwitches = ref({
  forumEnabled: true,
  forumCloseMessage: '论坛交流当前已关闭，请稍后再试',
  assistantEnabled: true,
  assistantCloseMessage: '智能问答当前已关闭，请稍后再试'
})
const loginSubmitting = ref(false)
const registerSubmitting = ref(false)
const sendRegisterCodeSubmitting = ref(false)

const loginForm = reactive({
  email: '',
  password: ''
})

const registerForm = reactive({
  email: '',
  emailCode: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  role: null,
  admissionYear: null
})

const currentUserRoleLabel = computed(() => {
  const role = currentUser.value?.role
  if (role === 9) return '超级管理员'
  if (role === 8) return '管理员'
  if (role === 2) return '老生'
  if (role === 1) return '新生'
  return '游客'
})

async function loadHealth() {
  try {
    const response = await fetch('/actuator/health')
    const data = await response.json()
    healthStatus.value = data.status || 'UNKNOWN'
  } catch (_error) {
    healthStatus.value = 'DOWN'
  }
}

async function loadCurrentUser() {
  const token = localStorage.getItem('cfh_token')
  if (!token) {
    currentUser.value = null
    return
  }
  try {
    currentUser.value = await fetchCurrentUser()
  } catch (_error) {
    localStorage.removeItem('cfh_token')
    currentUser.value = null
  }
}

function applyFeatureSwitches(list) {
  const next = {
    forumEnabled: true,
    forumCloseMessage: '论坛交流当前已关闭，请稍后再试',
    assistantEnabled: true,
    assistantCloseMessage: '智能问答当前已关闭，请稍后再试'
  }
  for (const item of list || []) {
    if (item.featureKey === 'forum') {
      next.forumEnabled = Boolean(item.enabled)
      next.forumCloseMessage = item.closeMessage || next.forumCloseMessage
    }
    if (item.featureKey === 'assistant') {
      next.assistantEnabled = Boolean(item.enabled)
      next.assistantCloseMessage = item.closeMessage || next.assistantCloseMessage
    }
  }
  featureSwitches.value = next
}

async function loadFeatureSwitches() {
  try {
    applyFeatureSwitches(await fetchPublicFeatureSwitches())
  } catch (_error) {
  }
}

async function refreshCurrentUser() {
  await loadCurrentUser()
}

async function refreshFeatureSwitches() {
  await loadFeatureSwitches()
}

async function ensureShellReady() {
  if (initialized.value) {
    return
  }
  await Promise.all([loadHealth(), loadCurrentUser(), loadFeatureSwitches()])
  initialized.value = true
}

function openAuth(mode = 'login') {
  authMode.value = mode
  authDialogVisible.value = true
}

async function submitLogin(payload) {
  loginSubmitting.value = true
  try {
    const result = await login(payload)
    const tokenValue = result.tokenPrefix ? `${result.tokenPrefix} ${result.tokenValue}` : result.tokenValue
    localStorage.setItem('cfh_token', tokenValue)
    currentUser.value = result.user
    authDialogVisible.value = false
    loginForm.password = ''
    loginForm.email = ''
    ElMessage.success(`登录成功，欢迎你 ${result.user.nickname}`)
    return result
  } finally {
    loginSubmitting.value = false
  }
}

async function submitRegister(payload) {
  registerSubmitting.value = true
  try {
    const user = await register(payload)
    ElMessage.success(`注册成功：${user.nickname}，请重新输入密码登录`)
    loginForm.email = user.email || registerForm.email
    loginForm.password = ''
    registerForm.email = ''
    registerForm.emailCode = ''
    registerForm.password = ''
    registerForm.confirmPassword = ''
    registerForm.nickname = ''
    registerForm.role = null
    registerForm.admissionYear = null
    authMode.value = 'login'
    return user
  } finally {
    registerSubmitting.value = false
  }
}

async function requestRegisterCode(payload) {
  sendRegisterCodeSubmitting.value = true
  try {
    await sendRegisterCode(payload)
    ElMessage.success('验证码已发送，请检查邮箱')
  } finally {
    sendRegisterCodeSubmitting.value = false
  }
}

async function handleLogout() {
  try {
    await logout()
  } catch (_error) {
  } finally {
    localStorage.removeItem('cfh_token')
    currentUser.value = null
    ElMessage.success('已退出登录')
  }
}

export function useAppShell() {
  return {
    currentUser,
    healthStatus,
    authDialogVisible,
    authMode,
    loginSubmitting,
    registerSubmitting,
    sendRegisterCodeSubmitting,
    loginForm,
    registerForm,
    currentUserRoleLabel,
    featureSwitches,
    ensureShellReady,
    openAuth,
    submitLogin,
    submitRegister,
    requestRegisterCode,
    handleLogout,
    refreshCurrentUser,
    refreshFeatureSwitches
  }
}
