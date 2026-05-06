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
            <el-option label="举报单" :value="5" />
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
        <AdminPagination :total="total" :pagination="pagination" @change-page="$emit('change-page', $event)" @change-page-size="$emit('change-page-size', $event)" />
      </div>
    </section>
  </div>
</template>

<script setup>
import AdminPagination from './AdminPagination.vue'

const props = defineProps({
  logFilters: { type: Object, required: true },
  adminLogs: { type: Array, default: () => [] },
  total: { type: Number, default: 0 },
  pagination: { type: Object, required: true },
  formatTime: { type: Function, required: true },
  targetTypeLabel: { type: Function, required: true }
})

defineEmits(['reload-logs', 'change-page', 'change-page-size'])
</script>
