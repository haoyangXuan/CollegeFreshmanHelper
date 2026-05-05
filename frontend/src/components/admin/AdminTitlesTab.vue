<template>
  <div class="space-y-6">
    <div class="rounded-[28px] border border-slate-100 bg-slate-50/70 p-5">
      <div class="flex items-center justify-between">
        <div>
          <div class="text-base font-semibold text-slate-900">人工授予头衔</div>
          <p class="mt-1 text-sm text-slate-500">按账号查找目标用户，支持立即佩戴与备注留痕。</p>
        </div>
        <div class="rounded-full bg-white px-3 py-1 text-xs font-semibold text-slate-500">
          共 {{ total }} 条
        </div>
      </div>

      <div class="mt-5 space-y-4 rounded-[22px] bg-white p-4">
        <el-input v-model="grantTitleForm.username" placeholder="目标账号" />
        <el-select v-model="grantTitleForm.titleId" placeholder="选择头衔" class="!w-full">
          <el-option v-for="title in titleOptions" :key="title.id" :label="title.titleName" :value="title.id" />
        </el-select>
        <div class="rounded-[16px] bg-slate-50 px-4 py-3">
          <el-switch v-model="grantTitleForm.wearing" active-text="立即佩戴" />
        </div>
        <el-input v-model="grantTitleForm.remark" maxlength="255" placeholder="发放备注（可选）" />
        <el-button type="danger" class="!w-full !border-brand !bg-brand hover:!bg-brand-dark" @click="$emit('grant-title')">授予头衔</el-button>
      </div>
    </div>

    <div class="rounded-[28px] border border-slate-100 bg-slate-50/70 p-5">
      <div class="mb-3 flex items-center justify-between">
        <div class="text-sm font-semibold text-slate-900">已授予头衔记录</div>
        <div class="flex items-center gap-2">
          <div class="text-xs text-slate-400">按时间倒序展示</div>
          <el-button size="small" class="!border-brand/15 !text-brand" @click="$emit('reload')">刷新</el-button>
        </div>
      </div>
      <div class="space-y-3">
        <div v-for="grant in grantedTitles" :key="grant.id" class="rounded-[18px] bg-white p-4">
          <div class="flex items-start justify-between gap-3">
            <div>
              <div class="text-sm font-semibold text-slate-900">{{ grant.userNickname || `用户#${grant.userId}` }}</div>
              <div class="mt-1 text-xs text-slate-400">{{ formatTime(grant.grantedAt) }}</div>
            </div>
            <span class="rounded-full bg-brand/8 px-3 py-1 text-xs font-semibold text-brand">{{ grant.titleName }}</span>
          </div>
          <div class="mt-2 text-xs text-slate-500">{{ grant.isWearing === 1 ? '当前佩戴' : '未佩戴' }}</div>
          <div v-if="grant.grantRemark" class="mt-2 text-sm text-slate-600">{{ grant.grantRemark }}</div>
          <div class="mt-3 flex gap-2">
            <el-button size="small" class="!border-rose-200 !text-rose-600" @click="$emit('revoke-title', grant)">撤销头衔</el-button>
          </div>
        </div>
        <div v-if="!grantedTitles.length" class="rounded-[18px] bg-white p-4 text-sm text-slate-500">暂无头衔发放记录。</div>
      </div>

      <div class="mt-4 rounded-[20px] bg-white p-4">
        <div class="flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">
          <div class="text-sm text-slate-500">
            第 {{ pagination.pageNum }} 页，每页 {{ pagination.pageSize }} 条，共 {{ total }} 条
          </div>
          <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-end">
            <div class="flex items-center gap-2 text-sm text-slate-500">
              <span>每页条数</span>
              <el-select :model-value="pagination.pageSize" class="!w-28" @change="$emit('change-page-size', $event)">
                <el-option label="5 条" :value="5" />
                <el-option label="10 条" :value="10" />
                <el-option label="20 条" :value="20" />
                <el-option label="50 条" :value="50" />
              </el-select>
            </div>
            <div class="flex items-center gap-2">
              <el-button size="small" class="!border-brand/15 !text-brand" :disabled="pagination.pageNum <= 1" @click="$emit('change-page', pagination.pageNum - 1)">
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
              <el-button size="small" class="!border-brand/15 !text-brand" :disabled="pagination.pageNum >= totalPages" @click="$emit('change-page', pagination.pageNum + 1)">
                下一页
              </el-button>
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
  grantTitleForm: { type: Object, required: true },
  titleOptions: { type: Array, default: () => [] },
  grantedTitles: { type: Array, default: () => [] },
  total: { type: Number, default: 0 },
  pagination: { type: Object, required: true },
  formatTime: { type: Function, required: true }
})

defineEmits(['grant-title', 'reload', 'change-page', 'change-page-size', 'revoke-title'])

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
