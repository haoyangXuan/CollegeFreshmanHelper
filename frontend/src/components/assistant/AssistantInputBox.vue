<template>
  <div class="overflow-hidden rounded-[30px] border border-brand/10 bg-white shadow-soft">
    <div class="border-b border-brand/10 bg-[linear-gradient(180deg,#fffdf8_0%,#ffffff_100%)] px-6 py-5 sm:px-7">
      <div class="flex flex-col gap-3 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <div class="text-xs font-bold uppercase tracking-[0.32em] text-brand/80">Ask</div>
          <div class="mt-2 text-2xl font-bold tracking-tight text-slate-900 sm:text-[28px]">从一个具体问题开始</div>
          <p class="mt-2 max-w-2xl text-sm leading-7 text-slate-500">
            先写出你最想确认的一件事，回答会更聚焦，来源也更容易看懂。
          </p>
        </div>

        <div class="flex items-center gap-2 self-start rounded-full bg-emerald-50 px-3 py-1.5 text-xs font-semibold text-emerald-700">
          <span class="h-2 w-2 rounded-full bg-emerald-500"></span>
          可查看回答来源
        </div>
      </div>
    </div>

    <div class="px-6 py-6 sm:px-7">
      <div class="grid gap-2 sm:grid-cols-2 xl:grid-cols-4">
        <button
          v-for="example in examples"
          :key="example.question"
          type="button"
          class="group rounded-[20px] border border-slate-200 bg-slate-50 px-4 py-3 text-left transition hover:-translate-y-0.5 hover:border-brand/25 hover:bg-white"
          @click="$emit('fill-example', example.question)"
        >
          <div class="text-sm font-semibold text-slate-700 transition group-hover:text-brand">{{ example.label }}</div>
          <div class="mt-1 line-clamp-2 text-xs leading-6 text-slate-500">{{ example.question }}</div>
        </button>
      </div>

      <div class="mt-5 rounded-[26px] border border-slate-200 bg-[linear-gradient(180deg,#fcfcfd_0%,#f8fafc_100%)] p-3 shadow-[inset_0_1px_0_rgba(255,255,255,0.9)] sm:p-4">
        <div class="rounded-[20px] border border-white/80 bg-white/90 px-4 py-3 shadow-sm">
          <el-input
            v-model="form.question"
            type="textarea"
            :autosize="{ minRows: 4, maxRows: 8 }"
            resize="none"
            placeholder="例如：新生报到当天需要先去学院报到，还是先办理宿舍入住？"
            @keyup.ctrl.enter="$emit('submit')"
            @keyup.enter.exact.prevent="$emit('submit')"
          />
        </div>

        <div class="mt-3 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
          <div class="flex items-center gap-3 text-xs text-slate-400">
            <span>{{ questionLength }} 字</span>
            <span class="h-1 w-1 rounded-full bg-slate-300"></span>
            <span>{{ questionLength > 0 ? '问题越具体，回答越稳定' : '可以先点上面的示例问题' }}</span>
          </div>

          <div class="flex items-center gap-3">
            <el-button
              v-if="loading"
              plain
              class="!border-slate-300 !text-slate-600 hover:!border-slate-400 hover:!text-slate-800"
              @click="$emit('stop')"
            >
              停止生成
            </el-button>
            <el-button
              type="danger"
              class="!h-11 !rounded-[14px] !border-brand !bg-brand !px-6 !font-semibold hover:!bg-brand-dark"
              :loading="loading"
              @click="$emit('submit')"
            >
              {{ loading ? '正在回答...' : '提问' }}
            </el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  form: { type: Object, required: true },
  loading: { type: Boolean, default: false }
})

defineEmits(['submit', 'fill-example', 'stop'])

const questionLength = computed(() => String(props.form?.question || '').trim().length)

const examples = [
  { label: '军训准备', question: '军训强度很大吗？' },
  { label: '宿舍作息', question: '宿舍晚上几点断电？' },
  { label: '食堂就餐', question: '食堂饭卡怎么充值？' },
  { label: '学习安排', question: '大一刚开学需要买很多教材吗？' }
]
</script>
