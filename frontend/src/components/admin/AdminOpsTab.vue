<template>
  <div class="space-y-6">
    <div class="rounded-[28px] border border-brand/10 bg-gradient-to-br from-slate-50 via-white to-brand/5 p-6">
      <div class="flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <div class="text-xs font-bold uppercase tracking-[0.3em] text-brand">Operations Hub</div>
          <div class="mt-3 text-2xl font-bold text-slate-900">运营台</div>
          <p class="mt-2 max-w-3xl text-sm leading-7 text-slate-500">
            集中处理头衔发放、知识录入和操作追踪，运营动作尽量在同一个工作台内完成。
          </p>
        </div>
        <div class="grid gap-3 sm:grid-cols-3">
          <div class="rounded-[20px] bg-white/90 px-5 py-4 shadow-sm">
            <div class="text-xs font-semibold uppercase tracking-[0.2em] text-slate-400">头衔发放</div>
            <div class="mt-2 text-3xl font-bold text-slate-900">{{ grantedTitles.length }}</div>
          </div>
          <div class="rounded-[20px] bg-white/90 px-5 py-4 shadow-sm">
            <div class="text-xs font-semibold uppercase tracking-[0.2em] text-slate-400">知识条目</div>
            <div class="mt-2 text-3xl font-bold text-slate-900">{{ knowledgeList.length }}</div>
          </div>
          <div class="rounded-[20px] bg-white/90 px-5 py-4 shadow-sm">
            <div class="text-xs font-semibold uppercase tracking-[0.2em] text-slate-400">近期日志</div>
            <div class="mt-2 text-3xl font-bold text-slate-900">{{ adminLogs.length }}</div>
          </div>
        </div>
      </div>
    </div>

    <div class="grid gap-6 2xl:grid-cols-[380px_minmax(0,1fr)]">
      <section class="rounded-[28px] border border-slate-100 bg-slate-50/70 p-5">
        <div class="flex items-center justify-between">
          <div>
            <div class="text-base font-semibold text-slate-900">人工授予头衔</div>
            <p class="mt-1 text-sm text-slate-500">按账号查找目标用户，支持立即佩戴与备注留痕。</p>
          </div>
          <div class="rounded-full bg-white px-3 py-1 text-xs font-semibold text-slate-500">
            共 {{ grantedTitles.length }} 条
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

        <div class="mt-6">
          <div class="mb-3 flex items-center justify-between">
            <div class="text-sm font-semibold text-slate-900">已授予头衔记录</div>
            <div class="text-xs text-slate-400">按时间倒序展示</div>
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
        </div>
      </section>

      <section class="rounded-[28px] border border-slate-100 bg-slate-50/70 p-5">
        <div class="flex flex-col gap-5 xl:flex-row xl:items-start xl:justify-between">
          <div>
            <div class="text-base font-semibold text-slate-900">知识库运营</div>
            <p class="mt-1 text-sm text-slate-500">支持手动录入知识、筛选已有条目并直接调整同步状态。</p>
          </div>
          <div class="rounded-full bg-white px-4 py-2 text-xs font-semibold text-slate-500">
            当前展示 {{ knowledgeList.length }} 条
          </div>
        </div>

        <div class="mt-5 grid gap-6 xl:grid-cols-[360px_minmax(0,1fr)]">
          <div class="rounded-[22px] bg-white p-4">
            <div class="text-sm font-semibold text-slate-900">手动添加知识库内容</div>
            <div class="mt-4 space-y-4">
              <el-input v-model="knowledgeForm.questionText" maxlength="1000" placeholder="问题" />
              <el-input v-model="knowledgeForm.answerText" type="textarea" :rows="5" placeholder="答案" />
              <div class="grid gap-4 sm:grid-cols-2">
                <el-input v-model="knowledgeForm.category" maxlength="64" placeholder="分类" />
                <el-input v-model="knowledgeForm.rewardPoints" placeholder="贡献积分（选填）" />
              </div>
              <el-button type="danger" class="!w-full !border-brand !bg-brand hover:!bg-brand-dark" @click="$emit('create-knowledge')">写入知识条目</el-button>
            </div>
          </div>

          <div class="space-y-4">
            <div class="rounded-[22px] bg-white p-4">
              <div class="text-sm font-semibold text-slate-900">筛选知识条目</div>
              <div class="mt-4 grid gap-3 lg:grid-cols-[minmax(0,1fr)_140px_180px_auto]">
                <el-input v-model="knowledgeFilters.keyword" clearable placeholder="搜索问题/答案" @keyup.enter="$emit('reload-knowledge')" />
                <el-select v-model="knowledgeFilters.status" clearable placeholder="状态" class="!w-full">
                  <el-option label="待同步检索库" :value="1" />
                  <el-option label="已启用" :value="2" />
                  <el-option label="已下线" :value="4" />
                </el-select>
                <el-input v-model="knowledgeFilters.category" clearable placeholder="分类" @keyup.enter="$emit('reload-knowledge')" />
                <el-button class="!border-brand/15 !text-brand" @click="$emit('reload-knowledge')">筛选</el-button>
              </div>
            </div>

            <div class="space-y-3">
              <div v-for="item in knowledgeList" :key="item.id" class="rounded-[20px] bg-white p-4">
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
              <div v-if="!knowledgeList.length" class="rounded-[20px] bg-white p-4 text-sm text-slate-500">暂无知识库条目。</div>
            </div>
          </div>
        </div>
      </section>
    </div>

    <section class="rounded-[28px] border border-slate-100 bg-slate-50/70 p-5">
      <div class="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between">
        <div>
          <div class="text-base font-semibold text-slate-900">操作日志</div>
          <p class="mt-1 text-sm text-slate-500">追踪后台治理、知识库状态变更和头衔发放动作。</p>
        </div>
        <div class="rounded-full bg-white px-4 py-2 text-xs font-semibold text-slate-500">
          当前展示 {{ adminLogs.length }} 条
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
    </section>
  </div>
</template>

<script setup>
defineProps({
  grantTitleForm: { type: Object, required: true },
  titleOptions: { type: Array, default: () => [] },
  grantedTitles: { type: Array, default: () => [] },
  knowledgeForm: { type: Object, required: true },
  knowledgeFilters: { type: Object, required: true },
  knowledgeList: { type: Array, default: () => [] },
  logFilters: { type: Object, required: true },
  adminLogs: { type: Array, default: () => [] },
  formatTime: { type: Function, required: true },
  knowledgeStatusLabel: { type: Function, required: true },
  targetTypeLabel: { type: Function, required: true }
})

defineEmits([
  'grant-title',
  'revoke-title',
  'create-knowledge',
  'reload-knowledge',
  'change-knowledge-status',
  'reload-logs'
])
</script>
