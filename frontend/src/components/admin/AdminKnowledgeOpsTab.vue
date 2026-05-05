<template>
  <div class="space-y-6">
    <div class="rounded-[28px] border border-slate-100 bg-slate-50/70 p-5">
      <div class="flex flex-col gap-5 xl:flex-row xl:items-start xl:justify-between">
        <div>
          <div class="text-base font-semibold text-slate-900">知识库运营</div>
          <p class="mt-1 text-sm text-slate-500">支持手动录入知识、筛选已有条目并直接调整同步状态。</p>
        </div>
        <div class="rounded-full bg-white px-4 py-2 text-xs font-semibold text-slate-500">
          筛选结果总数 {{ total }}
        </div>
      </div>

      <div class="mt-5 space-y-6">
        <div class="rounded-[22px] bg-white p-4">
          <div class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <div class="text-sm font-semibold text-slate-900">手动添加知识库内容</div>
              <div class="mt-1 text-xs text-slate-400">适合补充固定规则、明确流程和人工确认后的标准知识。</div>
            </div>
          </div>
          <div class="mt-4 grid gap-4 xl:grid-cols-[minmax(0,1fr)_320px]">
            <el-input v-model="knowledgeForm.questionText" maxlength="1000" placeholder="问题" />
            <div class="grid gap-4 sm:grid-cols-2 xl:grid-cols-1">
              <el-input v-model="knowledgeForm.category" maxlength="64" placeholder="分类" />
              <el-input v-model="knowledgeForm.rewardPoints" placeholder="贡献积分（选填）" />
            </div>
            <div class="xl:col-span-2">
              <el-input v-model="knowledgeForm.answerText" type="textarea" :rows="5" placeholder="答案" />
            </div>
            <div class="xl:col-span-2">
              <el-button type="danger" class="!w-full !border-brand !bg-brand hover:!bg-brand-dark" @click="$emit('create-knowledge')">写入知识条目</el-button>
            </div>
          </div>
        </div>

        <div class="space-y-4 rounded-[22px] bg-white p-4">
          <div class="flex flex-col gap-2 sm:flex-row sm:items-center sm:justify-between">
            <div>
              <div class="text-sm font-semibold text-slate-900">筛选知识库条目</div>
              <div class="mt-1 text-xs text-slate-400">按问题、分类和状态快速定位已有知识条目。</div>
            </div>
            <div class="text-xs font-semibold text-slate-400">筛选结果总数 {{ total }}</div>
          </div>

          <div class="grid gap-3 lg:grid-cols-[minmax(0,1fr)_140px_180px_auto]">
            <el-input v-model="knowledgeFilters.keyword" clearable placeholder="搜索问题/答案" @keyup.enter="$emit('reload-knowledge')" />
            <el-select v-model="knowledgeFilters.status" clearable placeholder="状态" class="!w-full">
              <el-option label="待同步检索库" :value="1" />
              <el-option label="已启用" :value="2" />
              <el-option label="已下线" :value="4" />
            </el-select>
            <el-input v-model="knowledgeFilters.category" clearable placeholder="分类" @keyup.enter="$emit('reload-knowledge')" />
            <el-button class="!border-brand/15 !text-brand" @click="$emit('reload-knowledge')">筛选</el-button>
          </div>

          <div class="space-y-3">
            <div v-for="item in knowledgeList" :key="item.id" class="rounded-[20px] border border-slate-100 bg-slate-50/60 p-4">
              <div class="flex flex-col gap-3 lg:flex-row lg:items-start lg:justify-between">
                <div class="min-w-0 flex-1">
                  <div class="text-sm font-semibold text-slate-900">{{ item.questionText }}</div>
                  <div class="mt-2 text-sm leading-6 text-slate-600 line-clamp-3">{{ item.answerText }}</div>
                  <div class="mt-3 flex flex-wrap gap-3 text-xs text-slate-400">
                    <span>{{ item.category || '未分类' }}</span>
                    <span>{{ knowledgeStatusLabel(item.status) }}</span>
                    <span>{{ formatTime(item.createdAt) }}</span>
                  </div>
                </div>
                <div class="flex shrink-0 flex-wrap gap-2">
                  <el-button v-if="item.status !== 2" size="small" class="!border-brand/15 !text-brand" @click="$emit('change-knowledge-status', item, 2)">设为启用</el-button>
                  <el-button v-if="item.status !== 1" size="small" class="!border-brand/15 !text-brand" @click="$emit('change-knowledge-status', item, 1)">重新同步检索库</el-button>
                  <el-button v-if="item.status !== 4" size="small" class="!border-rose-200 !text-rose-600" @click="$emit('change-knowledge-status', item, 4)">下线</el-button>
                </div>
              </div>
            </div>
            <div v-if="!knowledgeList.length" class="rounded-[20px] border border-dashed border-slate-200 bg-slate-50/60 p-4 text-sm text-slate-500">暂无知识库条目。</div>
          </div>

          <div class="rounded-[20px] border border-slate-100 bg-slate-50/60 p-4">
            <div class="flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">
              <div class="text-sm text-slate-500">
                第 {{ pagination.pageNum }} 页，每页 {{ pagination.pageSize }} 条，共 {{ total }} 条
              </div>
              <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-end">
                <div class="flex items-center gap-2 text-sm text-slate-500">
                  <span>每页条数</span>
                  <el-select
                    :model-value="pagination.pageSize"
                    class="!w-28"
                    @change="$emit('change-page-size', $event)"
                  >
                    <el-option label="5 条" :value="5" />
                    <el-option label="10 条" :value="10" />
                    <el-option label="20 条" :value="20" />
                    <el-option label="50 条" :value="50" />
                  </el-select>
                </div>
                <div class="flex items-center gap-2">
                  <el-button
                    size="small"
                    class="!border-brand/15 !text-brand"
                    :disabled="pagination.pageNum <= 1"
                    @click="emit('change-page', pagination.pageNum - 1)"
                  >
                    上一页
                  </el-button>
                  <el-button
                    v-for="page in pageNumbers"
                    :key="page"
                    size="small"
                    :type="page === pagination.pageNum ? 'danger' : 'default'"
                    :plain="page === pagination.pageNum"
                    class="!min-w-10"
                    @click="emit('change-page', page)"
                  >
                    {{ page }}
                  </el-button>
                  <el-button
                    size="small"
                    class="!border-brand/15 !text-brand"
                    :disabled="pagination.pageNum >= totalPages"
                    @click="emit('change-page', pagination.pageNum + 1)"
                  >
                    下一页
                  </el-button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  knowledgeForm: { type: Object, required: true },
  knowledgeFilters: { type: Object, required: true },
  knowledgeList: { type: Array, default: () => [] },
  total: { type: Number, default: 0 },
  pagination: { type: Object, required: true },
  formatTime: { type: Function, required: true },
  knowledgeStatusLabel: { type: Function, required: true }
})

const emit = defineEmits(['create-knowledge', 'reload-knowledge', 'change-knowledge-status', 'change-page', 'change-page-size'])

const totalPages = computed(() => Math.max(1, Math.ceil((props.total || 0) / (props.pagination.pageSize || 10))))

const pageNumbers = computed(() => {
  const current = Number(props.pagination.pageNum || 1)
  const total = totalPages.value
  if (total <= 5) {
    return Array.from({ length: total }, (_, index) => index + 1)
  }
  let start = Math.max(1, current - 2)
  let end = Math.min(total, start + 4)
  start = Math.max(1, end - 4)
  return Array.from({ length: end - start + 1 }, (_, index) => start + index)
})
</script>
