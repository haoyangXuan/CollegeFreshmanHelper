<template>
  <div class="space-y-6">
    <div class="rounded-[24px] bg-slate-50 p-5">
      <div class="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <div class="text-base font-semibold text-slate-900">问题审核</div>
          <p class="mt-1 text-sm text-slate-500">把论坛里的高价值帖子与回复提炼成知识草稿，人工确认后再正式入库。</p>
        </div>
        <div class="flex flex-wrap gap-3">
          <el-button class="!border-brand/15 !text-brand" @click="$emit('reload')">刷新</el-button>
          <el-button type="danger" class="!border-brand !bg-brand hover:!bg-brand-dark" @click="$emit('scan-candidates')">
            扫描论坛候选
          </el-button>
        </div>
      </div>

      <div class="mt-5 grid gap-3 lg:grid-cols-[minmax(0,1fr)_160px_160px_auto]">
        <el-input
          v-model="filters.keyword"
          clearable
          placeholder="搜索标题、正文、草稿问题"
          @keyup.enter="$emit('reload')"
        />
        <el-select v-model="filters.status" clearable placeholder="审核状态">
          <el-option label="待审核" :value="0" />
          <el-option label="草稿待确认" :value="1" />
          <el-option label="已驳回" :value="2" />
          <el-option label="已入库" :value="3" />
        </el-select>
        <el-select v-model="filters.sourceType" clearable placeholder="来源类型">
          <el-option label="论坛帖子" :value="1" />
          <el-option label="论坛回复" :value="2" />
        </el-select>
        <el-button class="!border-brand/15 !text-brand" @click="$emit('reload')">筛选</el-button>
      </div>

      <div class="mt-5 rounded-[20px] bg-white px-5 py-4">
        <div class="text-sm text-slate-500">筛选结果总数</div>
        <div class="mt-2 text-3xl font-bold text-slate-900">{{ total }}</div>
      </div>
    </div>

    <div class="space-y-4">
      <div
        v-for="item in candidates"
        :key="item.id"
        class="rounded-[24px] border border-slate-100 bg-white p-5 shadow-soft"
      >
        <div class="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
          <div class="min-w-0 flex-1">
            <div class="flex flex-wrap items-center gap-2 text-xs font-semibold">
              <span class="rounded-full bg-slate-100 px-3 py-1 text-slate-600">{{ sourceLabel(item.sourceType) }}</span>
              <span class="rounded-full bg-brand/8 px-3 py-1 text-brand">{{ statusLabel(item.status) }}</span>
              <span v-if="item.importedKnowledgeId" class="rounded-full bg-emerald-50 px-3 py-1 text-emerald-600">
                已入库 #{{ item.importedKnowledgeId }}
              </span>
            </div>
            <div class="mt-3 text-lg font-semibold text-slate-900">{{ item.draftQuestion || item.titleSnapshot || '未命名候选问题' }}</div>
            <div class="mt-2 text-sm leading-7 text-slate-600">{{ preview(item.contentSnapshot) }}</div>
            <div v-if="item.draftAnswer" class="mt-2 text-sm leading-7 text-brand/80">
              草稿答案：{{ preview(item.draftAnswer) }}
            </div>
            <div class="mt-4 flex flex-wrap gap-4 text-xs text-slate-500">
              <span>贡献用户：{{ item.contributorNickname || `#${item.contributorUserId || '-'}` }}</span>
              <span>点赞：{{ item.likeCountSnapshot || 0 }}</span>
              <span>回复：{{ item.replyCountSnapshot || 0 }}</span>
              <span>更新时间：{{ formatTime(item.updatedAt) }}</span>
            </div>
            <div v-if="item.reviewRemark" class="mt-3 text-xs text-amber-700">备注：{{ item.reviewRemark }}</div>
          </div>

          <div class="flex shrink-0 flex-wrap gap-2 lg:justify-end">
            <el-button class="!border-brand/15 !text-brand" @click="openEditor(item)">
              {{ item.status === 3 ? '查看详情' : '开始审核' }}
            </el-button>
            <el-button
              v-if="item.status !== 3"
              type="danger"
              plain
              @click="$emit('reject-candidate', item)"
            >
              驳回
            </el-button>
          </div>
        </div>
      </div>

      <div v-if="!candidates.length" class="rounded-[24px] bg-white p-6 text-sm text-slate-500 shadow-soft">
        当前没有候选问题，先点击“扫描论坛候选”。
      </div>
    </div>

    <div class="rounded-[24px] border border-slate-100 bg-white p-5 shadow-soft">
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
              @click="$emit('change-page', pagination.pageNum - 1)"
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
              @click="$emit('change-page', page)"
            >
              {{ page }}
            </el-button>
            <el-button
              size="small"
              class="!border-brand/15 !text-brand"
              :disabled="pagination.pageNum >= totalPages"
              @click="$emit('change-page', pagination.pageNum + 1)"
            >
              下一页
            </el-button>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="editorVisible" width="840px" title="审核知识草稿" destroy-on-close>
      <div v-if="editorForm" class="space-y-4">
        <div class="rounded-[18px] bg-brand/5 px-4 py-3 text-sm text-slate-600">
          <div class="flex flex-wrap items-center gap-2">
            <span class="rounded-full bg-white px-3 py-1 font-semibold text-brand">1. 原始内容</span>
            <span class="rounded-full bg-white px-3 py-1 font-semibold text-brand">2. AI整理草稿</span>
            <span class="rounded-full bg-white px-3 py-1 font-semibold text-brand">3. 编辑确认</span>
            <span class="rounded-full bg-white px-3 py-1 font-semibold text-brand">4. 通过入库</span>
          </div>
          <div class="mt-2">
            当前状态：
            <span class="font-semibold text-slate-900">{{ statusLabel(editorForm.status) }}</span>
          </div>
        </div>
        <div class="rounded-[18px] bg-slate-50 p-4 text-sm text-slate-600">
          <div class="font-semibold text-slate-900">{{ editorForm.titleSnapshot || '原始内容' }}</div>
          <div class="mt-2 leading-7">{{ editorForm.contentSnapshot }}</div>
        </div>
        <div class="flex justify-end">
          <el-button
            v-if="editorForm.status !== 3"
            class="!border-brand/15 !text-brand"
            :loading="loadingGenerateDraft"
            :disabled="loadingGenerateDraft"
            @click="handleGenerateDraft"
          >
            AI整理为知识草稿
          </el-button>
        </div>
        <div v-if="loadingGenerateDraft" class="rounded-[16px] bg-amber-50 px-4 py-3 text-sm text-amber-700">
          AI 正在整理知识草稿，请稍候。整理完成后会自动回填问题、分类和补充说明。
        </div>
        <el-input v-model="editorForm.questionText" maxlength="1000" placeholder="问题" />
        <el-input v-model="editorForm.answerText" type="textarea" :rows="6" placeholder="答案" />
        <el-input v-model="editorForm.category" maxlength="64" placeholder="分类（可选）" />
        <el-input v-model="editorForm.contextText" type="textarea" :rows="5" placeholder="补充说明（可选）" />
      </div>

      <template #footer>
        <div class="flex justify-end gap-3">
          <el-button @click="editorVisible = false">取消</el-button>
          <el-button v-if="editorForm?.status !== 3" class="!border-brand/15 !text-brand" @click="handleSave">保存草稿</el-button>
          <el-button
            v-if="editorForm?.status !== 3"
            type="success"
            plain
            :disabled="!editorForm?.questionText?.trim() || !editorForm?.answerText?.trim()"
            @click="handleApprove"
          >
            保存并通过
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'

const props = defineProps({
  total: { type: Number, default: 0 },
  filters: { type: Object, required: true },
  candidates: { type: Array, default: () => [] },
  pagination: { type: Object, required: true },
  loadingGenerateDraft: { type: Boolean, default: false },
  formatTime: { type: Function, required: true },
  statusLabel: { type: Function, required: true },
  sourceLabel: { type: Function, required: true }
})

const emit = defineEmits([
  'reload',
  'change-page',
  'change-page-size',
  'scan-candidates',
  'generate-draft',
  'save-draft',
  'approve-candidate',
  'reject-candidate'
])

const editorVisible = ref(false)
const editorForm = ref(null)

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

function preview(content) {
  const value = String(content || '').trim()
  if (!value) return '暂无正文'
  return value.length > 180 ? `${value.slice(0, 180)}...` : value
}

function openEditor(item) {
  const fallbackQuestion = item.draftQuestion || item.titleSnapshot || ''
  const fallbackAnswer = item.draftAnswer || item.contentSnapshot || ''
  const fallbackContext = item.draftContext || ''
  editorForm.value = reactive({
    id: item.id,
    status: item.status,
    titleSnapshot: item.titleSnapshot,
    contentSnapshot: item.contentSnapshot,
    questionText: fallbackQuestion,
    answerText: fallbackAnswer,
    category: item.draftCategory || '',
    contextText: fallbackContext
  })
  editorVisible.value = true
}

function handleSave() {
  emit('save-draft', {
    id: editorForm.value.id,
    questionText: editorForm.value.questionText,
    answerText: editorForm.value.answerText,
    category: editorForm.value.category,
    contextText: editorForm.value.contextText
  })
}

function handleGenerateDraft() {
  emit('generate-draft', {
    id: editorForm.value.id,
    applyDraft(result) {
      editorForm.value.questionText = result.draftQuestion || editorForm.value.questionText
      editorForm.value.category = result.draftCategory || ''
      editorForm.value.contextText = result.draftContext || ''
      editorForm.value.status = typeof result.status === 'number' ? result.status : editorForm.value.status
    }
  })
}

function handleApprove() {
  emit('approve-candidate', {
    id: editorForm.value.id,
    questionText: editorForm.value.questionText,
    answerText: editorForm.value.answerText,
    category: editorForm.value.category,
    contextText: editorForm.value.contextText
  })
  editorVisible.value = false
}
</script>
