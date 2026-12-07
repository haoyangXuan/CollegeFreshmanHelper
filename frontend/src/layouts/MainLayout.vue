<template>
  <div class="min-h-screen bg-[radial-gradient(circle_at_top,#fff_0%,#f8fafc_52%,#f1f5f9_100%)] text-slate-700">
    <header class="sticky top-0 z-30 border-b border-brand/10 bg-white/92 backdrop-blur-xl">
      <div class="mx-auto flex w-full max-w-7xl items-center justify-between gap-3 px-4 py-3 sm:gap-6 sm:px-6 lg:px-8">
        <RouterLink to="/" class="flex min-w-0 items-center gap-3">
          <div class="flex h-11 w-11 items-center justify-center overflow-hidden rounded-full border border-brand/15 bg-[linear-gradient(135deg,#fff_0%,#f7eae8_100%)] shadow-soft sm:h-14 sm:w-14">
            <img :src="schoolBadgeUrl" alt="河北工程大学校徽" class="h-full w-full object-cover" />
          </div>
          <div class="min-w-0">
            <div class="truncate text-lg font-bold tracking-tight text-brand sm:text-2xl">河北工程大学</div>
            <div class="truncate text-xs tracking-wide text-slate-500 sm:text-sm">（个人学习使用，非官方）</div>
          </div>
        </RouterLink>

        <nav class="hidden items-center gap-1 rounded-2xl bg-slate-100/75 p-1.5 lg:flex">
          <template v-for="item in visibleNavItems" :key="item.label">
            <a
              v-if="item.href"
              :href="item.href"
              target="_blank"
              rel="noopener noreferrer"
              class="rounded-xl px-4 py-2 text-sm font-semibold text-slate-600 transition hover:bg-white hover:text-brand"
            >
              {{ item.label }}
            </a>
            <RouterLink
              v-else
              :to="item.to"
              class="rounded-xl px-4 py-2 text-sm font-semibold text-slate-600 transition hover:bg-white hover:text-brand"
              :class="{ 'bg-white text-brand shadow-sm': isNavActive(item.to) }"
            >
              {{ item.label }}
            </RouterLink>
          </template>
        </nav>

        <div class="flex items-center gap-2 sm:gap-3">
          <span
            class="hidden rounded-full px-3 py-1 text-xs font-semibold sm:inline-flex"
            :class="healthStatus === 'UP' ? 'bg-emerald-50 text-emerald-700' : 'bg-amber-50 text-amber-700'"
          >
            {{ healthStatus === 'UP' ? '服务正常' : '检测中' }}
          </span>
          <button
            type="button"
            class="inline-flex h-10 w-10 items-center justify-center rounded-2xl border border-brand/15 text-brand transition hover:bg-brand/5 lg:hidden"
            @click="mobileNavVisible = true"
          >
            <svg viewBox="0 0 24 24" class="h-5 w-5" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round">
              <path d="M4 7h16" />
              <path d="M4 12h16" />
              <path d="M4 17h16" />
            </svg>
          </button>
          <button
            v-if="!currentUser"
            type="button"
            class="rounded-2xl border border-brand/20 px-3 py-2 text-sm font-semibold text-brand transition hover:bg-brand hover:text-white sm:px-4"
            @click="openAuth('login')"
          >
            <span class="hidden sm:inline">登录 / 注册</span>
            <span class="sm:hidden">登录</span>
          </button>
          <div v-else class="flex items-center gap-3">
            <span class="hidden text-sm text-slate-500 md:inline">你好，{{ currentUser.nickname }}</span>
            <button
              type="button"
              class="rounded-2xl border border-brand/20 px-3 py-2 text-sm font-semibold text-brand transition hover:bg-brand hover:text-white sm:px-4"
              @click="handleLogout"
            >
              退出
            </button>
          </div>
        </div>
      </div>
    </header>

    <main>
      <slot />
    </main>

    <el-drawer
      v-model="mobileNavVisible"
      direction="rtl"
      :size="drawerSize"
      :with-header="false"
    >
      <div class="flex h-full flex-col bg-white">
        <div class="flex items-start justify-between gap-4 border-b border-slate-100 pb-5">
          <div>
            <div class="text-xs font-bold uppercase tracking-[0.32em] text-brand">Navigation</div>
            <div class="mt-3 text-2xl font-bold text-slate-900">快捷入口</div>
            <div class="mt-2 text-sm leading-6 text-slate-500">手机端可在这里快速切换页面与登录状态。</div>
          </div>
          <button
            type="button"
            class="inline-flex h-10 w-10 items-center justify-center rounded-2xl border border-slate-200 text-slate-500 transition hover:border-brand/20 hover:text-brand"
            @click="mobileNavVisible = false"
          >
            <svg viewBox="0 0 24 24" class="h-5 w-5" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round">
              <path d="M6 6l12 12" />
              <path d="M18 6L6 18" />
            </svg>
          </button>
        </div>

        <div class="mt-5 flex-1 space-y-2 overflow-y-auto">
          <template v-for="item in visibleNavItems" :key="item.label">
            <a
              v-if="item.href"
              :href="item.href"
              target="_blank"
              rel="noopener noreferrer"
              class="flex items-center justify-between rounded-2xl px-4 py-4 text-base font-semibold text-slate-700 transition hover:bg-brand/5 hover:text-brand"
              @click="mobileNavVisible = false"
            >
              <span>{{ item.label }}</span>
              <span class="text-slate-300">↗</span>
            </a>
            <RouterLink
              v-else
              :to="item.to"
              class="flex items-center justify-between rounded-2xl px-4 py-4 text-base font-semibold text-slate-700 transition hover:bg-brand/5 hover:text-brand"
              :class="{ 'bg-brand/8 text-brand': isNavActive(item.to) }"
              @click="mobileNavVisible = false"
            >
              <span>{{ item.label }}</span>
              <span class="text-slate-300">›</span>
            </RouterLink>
          </template>
        </div>

        <div class="mt-6 border-t border-slate-100 pt-5">
          <div v-if="currentUser" class="space-y-3">
            <div class="rounded-[22px] bg-slate-50 px-4 py-4">
              <div class="text-sm text-slate-500">当前登录</div>
              <div class="mt-1 text-lg font-semibold text-slate-900">{{ currentUser.nickname }}</div>
            </div>
            <button
              type="button"
              class="w-full rounded-2xl border border-brand/20 px-4 py-3 text-sm font-semibold text-brand transition hover:bg-brand hover:text-white"
              @click="handleMobileLogout"
            >
              退出登录
            </button>
          </div>
          <button
            v-else
            type="button"
            class="w-full rounded-2xl bg-brand px-4 py-3 text-sm font-semibold text-white transition hover:bg-brand-dark"
            @click="openMobileAuth"
          >
            登录 / 注册
          </button>
        </div>
      </div>
    </el-drawer>

    <el-dialog
      v-model="authDialogVisible"
      :width="dialogWidth"
      :fullscreen="isMobile"
      :title="authMode === 'login' ? '登录系统' : '注册账号'"
      :class="isMobile ? 'mobile-auth-dialog' : ''"
      destroy-on-close
    >
      <div class="mb-5 inline-flex w-full rounded-xl bg-brand/5 p-1 sm:w-auto">
        <button
          type="button"
          class="flex-1 rounded-lg px-4 py-2 text-sm font-semibold transition sm:flex-none"
          :class="authMode === 'login' ? 'bg-white text-brand shadow-sm' : 'text-slate-500'"
          @click="switchAuthMode('login')"
        >
          登录
        </button>
        <button
          type="button"
          class="flex-1 rounded-lg px-4 py-2 text-sm font-semibold transition sm:flex-none"
          :class="authMode === 'register' ? 'bg-white text-brand shadow-sm' : 'text-slate-500'"
          @click="switchAuthMode('register')"
        >
          注册
        </button>
      </div>

      <el-form
        v-if="authMode === 'login'"
        ref="loginFormRef"
        :model="loginForm"
        :rules="loginRules"
        label-position="top"
        status-icon
      >
        <el-form-item label="邮箱" prop="email" :error="loginFieldErrors.email">
          <el-input
            v-model="loginForm.email"
            maxlength="128"
            placeholder="请输入邮箱"
            @input="clearFieldError(loginFieldErrors, 'email')"
          />
        </el-form-item>
        <el-form-item label="密码" prop="password" :error="loginFieldErrors.password">
          <el-input
            v-model="loginForm.password"
            type="password"
            show-password
            maxlength="32"
            placeholder="请输入密码"
            @input="clearFieldError(loginFieldErrors, 'password')"
          />
        </el-form-item>
        <p class="mb-4 text-xs leading-6 text-slate-400">请输入注册邮箱和密码。</p>
        <el-button
          type="danger"
          class="!h-11 !w-full !border-brand !bg-brand !font-semibold hover:!bg-brand-dark"
          :loading="loginSubmitting"
          @click="handleLoginSubmit"
        >
          立即登录
        </el-button>
      </el-form>

      <el-form
        v-else
        ref="registerFormRef"
        :model="registerForm"
        :rules="registerRules"
        label-position="top"
        status-icon
      >
        <el-form-item label="邮箱" prop="email" :error="registerFieldErrors.email">
          <el-input
            v-model="registerForm.email"
            maxlength="128"
            placeholder="请输入常用邮箱"
            @input="clearFieldError(registerFieldErrors, 'email')"
          />
        </el-form-item>
        <el-form-item label="邮箱验证码" prop="emailCode" :error="registerFieldErrors.emailCode">
          <div class="flex w-full gap-3">
            <el-input
              v-model="registerForm.emailCode"
              maxlength="6"
              placeholder="请输入6位验证码"
              @input="clearFieldError(registerFieldErrors, 'emailCode')"
            />
            <el-button
              class="!border-brand/15 !text-brand"
              :loading="sendRegisterCodeSubmitting"
              :disabled="sendRegisterCodeSubmitting || registerCodeCountdown > 0"
              @click="handleSendRegisterCode"
            >
              {{ registerCodeCountdown > 0 ? `${registerCodeCountdown}s 后重试` : '发送验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="密码" prop="password" :error="registerFieldErrors.password">
          <el-input
            v-model="registerForm.password"
            type="password"
            show-password
            maxlength="32"
            placeholder="请输入密码"
            @input="clearFieldError(registerFieldErrors, 'password')"
          />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword" :error="registerFieldErrors.confirmPassword">
          <el-input
            v-model="registerForm.confirmPassword"
            type="password"
            show-password
            maxlength="32"
            placeholder="请再次输入密码"
            @input="clearFieldError(registerFieldErrors, 'confirmPassword')"
          />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname" :error="registerFieldErrors.nickname">
          <el-input
            v-model="registerForm.nickname"
            maxlength="32"
            placeholder="请输入昵称"
            @input="clearFieldError(registerFieldErrors, 'nickname')"
          />
        </el-form-item>
        <el-form-item label="身份" prop="role" :error="registerFieldErrors.role">
          <el-radio-group v-model="registerForm.role" @change="clearFieldError(registerFieldErrors, 'role')">
            <el-radio :label="1">我是新生</el-radio>
            <el-radio :label="2">我是老生</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="入学年份（可选）" prop="admissionYear" :error="registerFieldErrors.admissionYear">
          <el-input-number
            v-model="registerForm.admissionYear"
            :min="2000"
            :max="2100"
            class="!w-full"
            @change="clearFieldError(registerFieldErrors, 'admissionYear')"
          />
        </el-form-item>
        <div class="mb-4 rounded-2xl bg-slate-50 px-4 py-3 text-xs leading-6 text-slate-500">
          邮箱需真实可用，用于接收验证码<br />
          密码至少 8 位<br />
          昵称最多 32 位<br />
          身份必须选择
        </div>
        <el-button
          type="danger"
          class="!h-11 !w-full !border-brand !bg-brand !font-semibold hover:!bg-brand-dark"
          :loading="registerSubmitting"
          @click="handleRegisterSubmit"
        >
          注册
        </el-button>
      </el-form>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAppShell } from '../stores/appShell'

const route = useRoute()
const schoolBadgeUrl = '/pictures/xiaohui.png'
const navItems = [
  { to: '/', label: '首页' },
  { to: '/assistant', label: '智能问答' },
  { to: '/forum', label: '论坛交流' },
  { href: 'https://www.720yun.com/t/2avktm1qs2m?scene_id=75861491', label: '全景校园' },
  { to: '/guide', label: '入学指南' },
  { to: '/me', label: '我的' },
  { to: '/admin', label: '后台管理', adminOnly: true }
]

const {
  currentUser,
  healthStatus,
  authDialogVisible,
  authMode,
  loginSubmitting,
  registerSubmitting,
  sendRegisterCodeSubmitting,
  loginForm,
  registerForm,
  ensureShellReady,
  openAuth,
  submitLogin: submitLoginRequest,
  submitRegister: submitRegisterRequest,
  requestRegisterCode,
  handleLogout
} = useAppShell()

const loginFormRef = ref(null)
const registerFormRef = ref(null)
const mobileNavVisible = ref(false)
const viewportWidth = ref(typeof window !== 'undefined' ? window.innerWidth : 1280)
const loginFieldErrors = reactive({
  email: '',
  password: ''
})
const registerFieldErrors = reactive({
  email: '',
  emailCode: '',
  password: '',
  confirmPassword: '',
  nickname: '',
  role: '',
  admissionYear: ''
})

const loginRules = {
  email: [{ validator: validateEmail, trigger: ['blur', 'change'] }],
  password: [{ validator: validateLoginPassword, trigger: ['blur', 'change'] }]
}

const registerRules = {
  email: [{ validator: validateEmail, trigger: ['blur', 'change'] }],
  emailCode: [{ validator: validateEmailCode, trigger: ['blur', 'change'] }],
  password: [{ validator: validateRegisterPassword, trigger: ['blur', 'change'] }],
  confirmPassword: [{ validator: validateConfirmPassword, trigger: ['blur', 'change'] }],
  nickname: [{ validator: validateNickname, trigger: ['blur', 'change'] }],
  role: [{ validator: validateRole, trigger: ['blur', 'change'] }],
  admissionYear: [{ validator: validateAdmissionYear, trigger: ['blur', 'change'] }]
}

const registerCodeCountdown = ref(0)
let registerCodeTimer = null

const visibleNavItems = computed(() =>
  navItems.filter((item) => !item.adminOnly || [8, 9].includes(currentUser.value?.role))
)
const isMobile = computed(() => viewportWidth.value < 640)
const dialogWidth = computed(() => (isMobile.value ? '100%' : '460px'))
const drawerSize = computed(() => (viewportWidth.value < 420 ? '92%' : '360px'))

onMounted(async () => {
  window.addEventListener('resize', syncViewportWidth)
  await ensureShellReady()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', syncViewportWidth)
  stopRegisterCodeTimer()
})

watch(
  () => authDialogVisible.value,
  async (visible) => {
    if (visible) {
      mobileNavVisible.value = false
    }
    if (!visible) {
      resetFieldErrors(loginFieldErrors)
      resetFieldErrors(registerFieldErrors)
      return
    }
    await nextTick()
    loginFormRef.value?.clearValidate()
    registerFormRef.value?.clearValidate()
  }
)

watch(
  () => authMode.value,
  async () => {
    resetFieldErrors(loginFieldErrors)
    resetFieldErrors(registerFieldErrors)
    await nextTick()
    loginFormRef.value?.clearValidate()
    registerFormRef.value?.clearValidate()
  }
)

watch(
  () => route.path,
  () => {
    mobileNavVisible.value = false
  }
)

function isNavActive(targetPath) {
  if (targetPath === '/forum') {
    return route.path === '/forum' || route.path.startsWith('/forum/')
  }
  return route.path === targetPath
}

function syncViewportWidth() {
  viewportWidth.value = window.innerWidth
}

function switchAuthMode(mode) {
  authMode.value = mode
}

function openMobileAuth() {
  mobileNavVisible.value = false
  openAuth('login')
}

function handleMobileLogout() {
  mobileNavVisible.value = false
  handleLogout()
}

function resetFieldErrors(target) {
  Object.keys(target).forEach((key) => {
    target[key] = ''
  })
}

function clearFieldError(target, field) {
  target[field] = ''
}

function validateEmail(_rule, value, callback) {
  if (!value) {
    callback(new Error('请输入邮箱'))
    return
  }
  const normalized = String(value).trim()
  const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailPattern.test(normalized)) {
    callback(new Error('邮箱格式不正确'))
    return
  }
  callback()
}

function validateEmailCode(_rule, value, callback) {
  if (!value) {
    callback(new Error('请输入邮箱验证码'))
    return
  }
  if (!/^\d{6}$/.test(String(value).trim())) {
    callback(new Error('邮箱验证码需为6位'))
    return
  }
  callback()
}

function validateLoginPassword(_rule, value, callback) {
  if (!value) {
    callback(new Error('请输入密码'))
    return
  }
  if (value.length < 8 || value.length > 32) {
    callback(new Error('密码长度需为 8 到 32 位'))
    return
  }
  callback()
}

function validateRegisterPassword(_rule, value, callback) {
  if (!value) {
    callback(new Error('请输入密码'))
    return
  }
  if (value.length < 8 || value.length > 32) {
    callback(new Error('密码长度需为 8 到 32 位'))
    return
  }
  callback()
}

function validateConfirmPassword(_rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入密码'))
    return
  }
  if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
    return
  }
  callback()
}

function validateNickname(_rule, value, callback) {
  if (!value || !value.trim()) {
    callback(new Error('请输入昵称'))
    return
  }
  if (value.trim().length > 32) {
    callback(new Error('昵称最多 32 位'))
    return
  }
  callback()
}

function validateRole(_rule, value, callback) {
  if (![1, 2].includes(value)) {
    callback(new Error('请选择身份'))
    return
  }
  callback()
}

function validateAdmissionYear(_rule, value, callback) {
  if (value === null || value === undefined || value === '') {
    callback()
    return
  }
  if (!Number.isInteger(value) || value < 2000 || value > 2100) {
    callback(new Error('入学年份需在 2000 到 2100 之间'))
    return
  }
  callback()
}

function normalizeFieldMessage(message, field) {
  return message.startsWith(`${field} `) ? message.slice(field.length + 1) : message
}

function applyLoginFieldError(message) {
  if (message.startsWith('email ')) {
    loginFieldErrors.email = normalizeFieldMessage(message, 'email')
    return true
  }
  if (message.startsWith('username ')) {
    loginFieldErrors.email = normalizeFieldMessage(message, 'username')
      .replace('请输入账号', '请输入邮箱')
      .replace('账号', '邮箱')
    return true
  }
  if (message.startsWith('password ')) {
    loginFieldErrors.password = normalizeFieldMessage(message, 'password')
    return true
  }
  if (message.includes('邮箱或密码错误') || message.includes('账号或密码错误') || message.includes('用户名或密码错误')) {
    loginFieldErrors.password = '邮箱或密码错误'
    return true
  }
  if (message.includes('邮箱')) {
    loginFieldErrors.email = message
    return true
  }
  if (message.includes('密码')) {
    loginFieldErrors.password = message
    return true
  }
  return false
}

function applyRegisterFieldError(message) {
  if (message.startsWith('email ')) {
    registerFieldErrors.email = normalizeFieldMessage(message, 'email')
    return true
  }
  if (message.startsWith('emailCode ')) {
    registerFieldErrors.emailCode = normalizeFieldMessage(message, 'emailCode')
    return true
  }
  if (message.startsWith('password ')) {
    registerFieldErrors.password = normalizeFieldMessage(message, 'password')
    return true
  }
  if (message.startsWith('nickname ')) {
    registerFieldErrors.nickname = normalizeFieldMessage(message, 'nickname')
    return true
  }
  if (message.startsWith('role ')) {
    registerFieldErrors.role = normalizeFieldMessage(message, 'role')
    return true
  }
  if (message.startsWith('admissionYear ')) {
    registerFieldErrors.admissionYear = normalizeFieldMessage(message, 'admissionYear')
    return true
  }
  if (message.includes('两次输入的密码不一致')) {
    registerFieldErrors.confirmPassword = message
    return true
  }
  if (message.includes('邮箱')) {
    registerFieldErrors.email = message
    return true
  }
  if (message.includes('验证码')) {
    registerFieldErrors.emailCode = message
    return true
  }
  if (message.includes('密码')) {
    registerFieldErrors.password = message
    return true
  }
  if (message.includes('昵称')) {
    registerFieldErrors.nickname = message
    return true
  }
  if (message.includes('身份') || message.includes('角色')) {
    registerFieldErrors.role = message
    return true
  }
  if (message.includes('入学年份')) {
    registerFieldErrors.admissionYear = message
    return true
  }
  return false
}

function startRegisterCodeCountdown(seconds = 60) {
  stopRegisterCodeTimer()
  registerCodeCountdown.value = seconds
  registerCodeTimer = window.setInterval(() => {
    if (registerCodeCountdown.value <= 1) {
      stopRegisterCodeTimer()
      return
    }
    registerCodeCountdown.value -= 1
  }, 1000)
}

function stopRegisterCodeTimer() {
  if (registerCodeTimer) {
    window.clearInterval(registerCodeTimer)
    registerCodeTimer = null
  }
  registerCodeCountdown.value = 0
}

async function handleSendRegisterCode() {
  clearFieldError(registerFieldErrors, 'email')
  const valid = await registerFormRef.value.validateField('email').then(() => true).catch(() => false)
  if (!valid) return
  try {
    await requestRegisterCode({ email: registerForm.email.trim() })
    startRegisterCodeCountdown(60)
  } catch (error) {
    if (!applyRegisterFieldError(error.message)) {
      ElMessage.error(error.message)
    }
  }
}

async function handleLoginSubmit() {
  resetFieldErrors(loginFieldErrors)
  const isValid = await loginFormRef.value.validate().then(() => true).catch(() => false)
  if (!isValid) return
  try {
    await submitLoginRequest({
      email: loginForm.email.trim(),
      password: loginForm.password
    })
  } catch (error) {
    if (!applyLoginFieldError(error.message)) {
      ElMessage.error(error.message)
    }
  }
}

async function handleRegisterSubmit() {
  resetFieldErrors(registerFieldErrors)
  const isValid = await registerFormRef.value.validate().then(() => true).catch(() => false)
  if (!isValid) return
  try {
    await submitRegisterRequest({
      email: registerForm.email.trim(),
      emailCode: registerForm.emailCode.trim(),
      password: registerForm.password,
      nickname: registerForm.nickname.trim(),
      role: registerForm.role,
      admissionYear: registerForm.admissionYear
    })
  } catch (error) {
    if (!applyRegisterFieldError(error.message)) {
      ElMessage.error(error.message)
    }
  }
}
</script>

<style scoped>
:deep(.mobile-auth-dialog .el-dialog) {
  margin: 0;
  border-radius: 0;
}

:deep(.mobile-auth-dialog .el-dialog__body) {
  padding: 18px 16px 22px;
}
</style>
