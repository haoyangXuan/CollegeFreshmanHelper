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
        <AdminPagination :total="total" :pagination="pagination" @change-page="$emit('change-page', $event)" @change-page-size="$emit('change-page-size', $event)" />
      </div>
    </div>
  </div>
</template>

<script setup>
import AdminPagination from './AdminPagination.vue'

const props = defineProps({
  grantTitleForm: { type: Object, required: true },
  titleOptions: { type: Array, default: () => [] },
  grantedTitles: { type: Array, default: () => [] },
  total: { type: Number, default: 0 },
  pagination: { type: Object, required: true },
  formatTime: { type: Function, required: true }
})

defineEmits(['grant-title', 'reload', 'change-page', 'change-page-size', 'revoke-title'])
</script>
