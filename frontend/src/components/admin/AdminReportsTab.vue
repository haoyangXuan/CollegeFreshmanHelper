<template>
  <div class="space-y-4">
    <div class="grid gap-4 md:grid-cols-3">
      <div class="rounded-[24px] border border-slate-100 bg-slate-50/70 p-5">
        <div class="text-xs font-semibold uppercase tracking-[0.2em] text-slate-400">待处理压力</div>
        <div class="mt-3 text-3xl font-bold text-slate-900">{{ pendingTotal }}</div>
        <div class="mt-2 text-sm text-slate-500">举报池里的内容需要尽快闭环，避免违规内容长时间可见。</div>
      </div>
      <div class="rounded-[24px] border border-slate-100 bg-slate-50/70 p-5">
        <div class="text-xs font-semibold uppercase tracking-[0.2em] text-slate-400">处置动作</div>
        <div class="mt-3 text-lg font-bold text-brand">隐藏 / 删除</div>
        <div class="mt-2 text-sm text-slate-500">采纳举报后可直接联动内容治理，不必切换到帖子或评论页重复操作。</div>
      </div>
      <div class="rounded-[24px] border border-slate-100 bg-slate-50/70 p-5">
        <div class="text-xs font-semibold uppercase tracking-[0.2em] text-slate-400">同目标合并</div>
        <div class="mt-3 text-lg font-bold text-slate-900">一键关闭</div>
        <div class="mt-2 text-sm text-slate-500">同一帖子或评论的待处理举报会一起关闭，避免管理员重复劳动。</div>
      </div>
    </div>

    <div class="flex flex-wrap gap-3 rounded-[24px] border border-slate-100 bg-slate-50/70 p-4">
      <el-input v-model="filters.keyword" class="max-w-sm" clearable placeholder="搜索内容摘要 / 用户 / 备注" @keyup.enter="$emit('reload')" />
      <el-select v-model="filters.status" clearable placeholder="处理状态" class="!w-36">
        <el-option label="待处理" :value="0" />
        <el-option label="已处理" :value="1" />
        <el-option label="已驳回" :value="2" />
      </el-select>
      <el-select v-model="filters.targetType" clearable placeholder="举报目标" class="!w-36">
        <el-option label="帖子" :value="2" />
        <el-option label="评论" :value="3" />
      </el-select>
      <el-select v-model="filters.reasonType" clearable placeholder="举报原因" class="!w-40">
        <el-option label="色情低俗" :value="1" />
        <el-option label="人身攻击" :value="2" />
        <el-option label="广告引流" :value="3" />
        <el-option label="涉政违法" :value="4" />
        <el-option label="造谣诈骗" :value="5" />
        <el-option label="其他" :value="6" />
      </el-select>
      <el-button class="!border-brand/15 !text-brand" @click="$emit('reload')">筛选</el-button>
    </div>

    <div v-for="report in reports" :key="report.id" class="rounded-[24px] border border-slate-100 bg-slate-50/70 p-5">
      <div class="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
        <div class="min-w-0">
          <div class="flex flex-wrap items-center gap-2">
            <span class="rounded-full bg-slate-100 px-3 py-1 text-xs font-semibold text-slate-600">{{ targetTypeLabel(report.targetType) }}</span>
            <span class="rounded-full px-3 py-1 text-xs font-semibold" :class="report.status === 0 ? 'bg-amber-50 text-amber-700' : report.status === 1 ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-600'">
              {{ reportStatusLabel(report.status) }}
            </span>
            <span class="rounded-full bg-brand/8 px-3 py-1 text-xs font-semibold text-brand">{{ reportReasonLabel(report.reasonType) }}</span>
            <span v-if="report.targetDeleted === 1" class="rounded-full bg-rose-50 px-3 py-1 text-xs font-semibold text-rose-700">目标已删除</span>
            <span v-else-if="report.targetVisibility === 0" class="rounded-full bg-amber-50 px-3 py-1 text-xs font-semibold text-amber-700">目标已隐藏</span>
          </div>
          <div class="mt-3 text-lg font-bold text-slate-900">
            {{ report.targetTitleSnapshot || (report.targetType === 2 ? `帖子 #${report.targetId}` : `评论 #${report.targetId}`) }}
          </div>
          <div class="mt-2 flex flex-wrap gap-3 text-xs text-slate-400">
            <span>举报人 {{ report.reporterNickname || `用户#${report.reporterUserId}` }}</span>
            <span>作者 {{ report.targetUserNickname || `用户#${report.targetUserId}` }}</span>
            <span>{{ formatTime(report.createdAt) }}</span>
          </div>
          <div class="mt-3 text-sm leading-7 text-slate-600">{{ report.targetContentSnapshot || '暂无内容摘要。' }}</div>
          <div v-if="report.reasonDetail" class="mt-3 rounded-2xl bg-rose-50 px-4 py-3 text-sm leading-6 text-rose-700">
            举报补充：{{ report.reasonDetail }}
          </div>
          <div v-if="report.status !== 0 && report.handleRemark" class="mt-3 rounded-2xl bg-slate-100 px-4 py-3 text-sm leading-6 text-slate-600">
            处理结果：{{ reportHandleActionLabel(report.handleAction) }}；备注：{{ report.handleRemark }}
          </div>
        </div>

        <div class="flex flex-wrap gap-2">
          <el-button class="!border-brand/15 !text-brand" @click="$emit('view-post', report.targetPostId || report.targetId)">查看原帖</el-button>
          <template v-if="report.status === 0">
            <el-button
              v-if="report.targetDeleted !== 1 && report.targetVisibility !== 0"
              class="!border-amber-200 !text-amber-700"
              @click="$emit('hide-target', report)"
            >
              隐藏内容
            </el-button>
            <el-button
              v-if="report.targetDeleted !== 1"
              class="!border-rose-200 !text-rose-700"
              @click="$emit('delete-target', report)"
            >
              删除内容
            </el-button>
            <el-button class="!border-slate-200 !text-slate-600" @click="$emit('dismiss-report', report)">驳回举报</el-button>
          </template>
        </div>
      </div>
    </div>

    <div v-if="!reports.length" class="rounded-[24px] bg-slate-50 p-6 text-sm text-slate-500">暂无符合条件的举报单。</div>

    <div class="rounded-[24px] border border-slate-100 bg-white p-5 shadow-soft">
      <AdminPagination :total="total" :pagination="pagination" @change-page="$emit('change-page', $event)" @change-page-size="$emit('change-page-size', $event)" />
    </div>
  </div>
</template>

<script setup>
import AdminPagination from './AdminPagination.vue'

defineProps({
  total: { type: Number, default: 0 },
  pendingTotal: { type: Number, default: 0 },
  filters: { type: Object, required: true },
  reports: { type: Array, default: () => [] },
  pagination: { type: Object, required: true },
  formatTime: { type: Function, required: true },
  targetTypeLabel: { type: Function, required: true },
  reportStatusLabel: { type: Function, required: true },
  reportReasonLabel: { type: Function, required: true },
  reportHandleActionLabel: { type: Function, required: true }
})

defineEmits(['reload', 'change-page', 'change-page-size', 'view-post', 'hide-target', 'delete-target', 'dismiss-report'])
</script>
