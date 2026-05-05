<template>
  <div class="space-y-6">
    <section class="rounded-[28px] border border-slate-100 bg-slate-50/70 p-5">
      <div class="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <div class="text-base font-semibold text-slate-900">操作日志</div>
          <p class="mt-1 text-sm text-slate-500">追踪后台治理、知识库状态变更和头衔发放动作。</p>
        </div>
        <div class="rounded-full bg-white px-4 py-2 text-xs font-semibold text-slate-500">
          共 {{ total }} 条
        </div>
      </div>

      <div class="mt-5 rounded-[22px] bg-white p-4">
        <div class="grid gap-3 lg:grid-cols-[140px_260px_auto]">
          <el-select v-model="logFilters.targetType" clearable placeholder="目标类型" class="!w-full">
            <el-option label="用户" :value="1" />
            <el-option label="帖子" :value="2" />
            <el-option label="评论" :value="3" />
            <el-option label="知识库" :value="4" />
            <el-option label="头衔" :value="6" />
          </el-select>
          <el-input v-model="logFilters.operationType" clearable placeholder="操作类型，如 DELETE_POST" @keyup.enter="$emit('reload-logs')" />
          <el-button class="!border-brand/15 !text-brand lg:justify-self-start" @click="$emit('reload-logs')">筛选</el-button>
        </div>
      </div>

      <div class="mt-4 grid gap-3 xl:grid-cols-2">
        <div v-for="log in adminLogs" :key="log.id" class="rounded-[20px] bg-white p-4">
          <div class="flex items-start justify-between gap-3">
            <div>
              <div class="text-sm font-semibold text-slate-900">{{ log.operationType }}</div>
              <div class="mt-1 text-xs text-slate-400">{{ log.adminNickname || `管理员#${log.adminUserId}` }} · {{ formatTime(log.createdAt) }}</div>
            </div>
            <span class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-500">
              {{ targetTypeLabel(log.targetType) }}
            </span>
          </div>
          <div class="mt-3 text-sm text-slate-600">目标 ID：{{ log.targetId }}</div>
          <div v-if="log.reason" class="mt-2 text-xs text-slate-400">备注：{{ log.reason }}</div>
        </div>
        <div v-if="!adminLogs.length" class="rounded-[20px] bg-white p-4 text-sm text-slate-500">暂无日志。</div>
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
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  logFilters: { type: Object, required: true },
  adminLogs: { type: Array, default: () => [] },
  total: { type: Number, default: 0 },
  pagination: { type: Object, required: true },
  formatTime: { type: Function, required: true },
  targetTypeLabel: { type: Function, required: true }
})

defineEmits(['reload-logs', 'change-page', 'change-page-size'])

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
