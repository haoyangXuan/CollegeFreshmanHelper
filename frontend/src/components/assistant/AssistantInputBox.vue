<template>
  <div class="overflow-hidden rounded-[30px] border border-brand/10 bg-white shadow-soft">
    <div class="px-6 py-6 sm:px-7">
      <div class="flex flex-wrap gap-2">
        <button
          v-for="example in examples"
          :key="example.question"
          type="button"
          class="rounded-full border border-brand/10 bg-white px-3 py-1.5 text-xs font-semibold text-slate-500 transition hover:-translate-y-0.5 hover:border-brand/25 hover:text-brand"
          @click="$emit('fill-example', example.question)"
        >
          {{ example.label }}
        </button>
      </div>

      <div class="mt-4 rounded-[24px] border border-slate-200 bg-slate-50 p-3">
        <el-input
          v-model="form.question"
          type="textarea"
          :rows="5"
          resize="none"
          placeholder="例如：宿舍床铺尺寸是多少？需要准备多大的床单被套？"
          @keyup.ctrl.enter="$emit('submit')"
          @keyup.enter.exact.prevent="$emit('submit')"
        />
      </div>

      <div class="mt-4 flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
        <div class="text-xs text-slate-400">{{ questionLength }} 字</div>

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
            class="!border-brand !bg-brand !font-semibold hover:!bg-brand-dark"
            :loading="loading"
            @click="$emit('submit')"
          >
            {{ loading ? '正在回答...' : '提问' }}
          </el-button>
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
  { label: '军训准备', question: '军训鞋垫需要自己准备吗？' },
  { label: '宿舍作息', question: '宿舍晚上几点断电？' },
  { label: '食堂就餐', question: '食堂饭卡怎么充值？' },
  { label: '学习安排', question: '大一刚开学需要买很多教材吗？' }
]
</script>
