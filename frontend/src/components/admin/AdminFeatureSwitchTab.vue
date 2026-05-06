<template>
  <div class="space-y-4">
    <div class="rounded-[24px] border border-slate-100 bg-slate-50/70 p-5">
      <div class="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <div class="text-base font-semibold text-slate-900">系统功能开关</div>
          <p class="mt-1 text-sm text-slate-500">仅超级管理员可一键关闭论坛交流或智能问答，关闭后前端入口和后端接口都会统一拦截。</p>
        </div>
        <el-button class="!border-brand/15 !text-brand" :loading="loading" @click="$emit('reload')">刷新</el-button>
      </div>
    </div>

    <div
      v-for="item in items"
      :key="item.featureKey"
      class="rounded-[24px] border border-slate-100 bg-white p-5 shadow-soft"
    >
      <div class="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
        <div class="min-w-0 flex-1">
          <div class="flex flex-wrap items-center gap-3">
            <div class="text-lg font-semibold text-slate-900">{{ featureLabel(item.featureKey) }}</div>
            <span
              class="rounded-full px-3 py-1 text-xs font-semibold"
              :class="item.enabled ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'"
            >
              {{ item.enabled ? '已开启' : '已关闭' }}
            </span>
          </div>
          <div class="mt-3 text-sm leading-7 text-slate-500">
            {{ item.enabled ? enabledDescription(item.featureKey) : (item.closeMessage || defaultMessage(item.featureKey)) }}
          </div>
          <el-input
            v-if="drafts[item.featureKey]"
            v-model="drafts[item.featureKey].closeMessage"
            class="mt-4"
            maxlength="255"
            placeholder="功能关闭后的前端提示语"
          />
        </div>

        <div class="flex shrink-0 items-center gap-3">
          <el-switch
            v-if="drafts[item.featureKey]"
            v-model="drafts[item.featureKey].enabled"
            inline-prompt
            active-text="开"
            inactive-text="关"
          />
          <el-button
            type="danger"
            class="!border-brand !bg-brand hover:!bg-brand-dark"
            :loading="savingKey === item.featureKey"
            @click="submit(item.featureKey)"
          >
            保存
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, watch } from 'vue'

const props = defineProps({
  items: { type: Array, default: () => [] },
  loading: { type: Boolean, default: false },
  savingKey: { type: String, default: '' }
})

const emit = defineEmits(['reload', 'save'])

const drafts = reactive({})

watch(
  () => props.items,
  (items) => {
    for (const item of items || []) {
      drafts[item.featureKey] = {
        enabled: Boolean(item.enabled),
        closeMessage: item.closeMessage || defaultMessage(item.featureKey)
      }
    }
  },
  { immediate: true, deep: true }
)

function featureLabel(featureKey) {
  if (featureKey === 'forum') return '论坛交流'
  if (featureKey === 'assistant') return '智能问答'
  return featureKey
}

function enabledDescription(featureKey) {
  if (featureKey === 'forum') return '论坛列表、帖子详情、回复、点赞、图片上传等入口都正常开放。'
  if (featureKey === 'assistant') return '问答输入、流式回答和来源展示都正常开放。'
  return '功能当前开放。'
}

function defaultMessage(featureKey) {
  if (featureKey === 'forum') return '论坛交流当前已关闭，请稍后再试'
  if (featureKey === 'assistant') return '智能问答当前已关闭，请稍后再试'
  return '功能当前已关闭'
}

function submit(featureKey) {
  if (!drafts[featureKey]) return
  emit('save', {
    featureKey,
    enabled: drafts[featureKey].enabled,
    closeMessage: drafts[featureKey].closeMessage
  })
}
</script>
