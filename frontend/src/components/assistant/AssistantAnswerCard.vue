<template>
  <div class="overflow-hidden rounded-[30px] border border-brand/10 bg-white shadow-soft">
    <div class="border-b border-slate-100 px-6 py-5 sm:px-7">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <div class="text-xs font-bold uppercase tracking-[0.35em] text-brand">Answer</div>
        <span
          class="rounded-full px-3 py-1.5 text-xs font-semibold"
          :class="loading ? 'bg-sky-50 text-sky-700' : (result?.fallback ? 'bg-amber-50 text-amber-700' : 'bg-emerald-50 text-emerald-700')"
        >
          {{ loading ? '正在生成中' : (result?.fallback ? '知识不足' : `命中 ${result?.matchedCount || 0} 条知识`) }}
        </span>
      </div>
    </div>

    <div class="px-6 py-6 sm:px-7">
      <div v-if="question" class="rounded-[22px] border border-slate-100 bg-slate-50/80 px-4 py-4">
        <div class="text-sm leading-7 text-slate-600">{{ question }}</div>
      </div>

      <div class="mt-5 rounded-[24px] border border-slate-100 bg-[linear-gradient(180deg,#ffffff_0%,#fcfcfc_100%)] px-5 py-5 shadow-[0_18px_40px_-30px_rgba(15,23,42,0.4)] sm:px-6">
        <div
          class="prose prose-slate min-h-[160px] max-w-none text-[15px] leading-8 prose-p:my-3 prose-ul:my-3 prose-ol:my-3 prose-li:my-1 prose-strong:text-slate-900 prose-headings:text-slate-900"
          v-html="renderedAnswer"
        ></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import DOMPurify from 'dompurify'
import { marked } from 'marked'

marked.setOptions({
  breaks: true
})

const props = defineProps({
  question: { type: String, default: '' },
  result: { type: Object, default: null },
  loading: { type: Boolean, default: false }
})

const displayAnswer = computed(() => {
  if (props.result?.answer) {
    return props.result.answer
  }
  if (props.loading) {
    return '正在为你整理答案，请稍候...'
  }
  if (props.result?.status === 'error') {
    return props.result?.errorMessage || '回答生成失败，请稍后重试。'
  }
  if (props.result?.status === 'aborted') {
    return props.result?.answer || '本次生成已停止。'
  }
  return '暂时还没有回答内容。'
})

const renderedAnswer = computed(() => {
  const raw = displayAnswer.value || ''
  const html = marked.parse(raw)
  return DOMPurify.sanitize(html)
})
</script>
