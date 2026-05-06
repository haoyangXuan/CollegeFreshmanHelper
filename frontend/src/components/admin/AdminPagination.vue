<template>
  <div class="flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between">
    <div class="text-sm text-slate-500">
      第 {{ pagination.pageNum }} 页，每页 {{ pagination.pageSize }} 条，共 {{ total }} 条
    </div>
    <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-end">
      <div class="flex items-center gap-2 text-sm text-slate-500">
        <span>每页条数</span>
        <el-select :model-value="pagination.pageSize" class="!w-28" @change="emit('change-page-size', $event)">
          <el-option label="5 条" :value="5" />
          <el-option label="10 条" :value="10" />
          <el-option label="20 条" :value="20" />
          <el-option label="50 条" :value="50" />
        </el-select>
      </div>
      <div class="flex flex-wrap items-center justify-end gap-2">
        <el-button
          size="small"
          class="!border-brand/15 !text-brand"
          :disabled="pagination.pageNum <= 1"
          @click="emit('change-page', pagination.pageNum - 1)"
        >
          上一页
        </el-button>
        <template v-for="item in pageItems" :key="item.key">
          <span v-if="item.type === 'ellipsis'" class="px-1 text-sm text-slate-400">...</span>
          <el-button
            v-else
            size="small"
            :type="item.value === pagination.pageNum ? 'danger' : 'default'"
            :plain="item.value === pagination.pageNum"
            class="!min-w-10"
            @click="emit('change-page', item.value)"
          >
            {{ item.value }}
          </el-button>
        </template>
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
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  total: { type: Number, default: 0 },
  pagination: { type: Object, required: true }
})

const emit = defineEmits(['change-page', 'change-page-size'])

const totalPages = computed(() => Math.max(1, Math.ceil((props.total || 0) / (props.pagination.pageSize || 10))))

const pageItems = computed(() => {
  const current = Number(props.pagination.pageNum || 1)
  const total = totalPages.value

  if (total <= 7) {
    return Array.from({ length: total }, (_, index) => ({
      key: `page-${index + 1}`,
      type: 'page',
      value: index + 1
    }))
  }

  const items = [{ key: 'page-1', type: 'page', value: 1 }]
  let start = Math.max(2, current - 1)
  let end = Math.min(total - 1, current + 1)

  if (current <= 3) {
    end = 4
  } else if (current >= total - 2) {
    start = total - 3
  }

  if (start > 2) {
    items.push({ key: 'ellipsis-left', type: 'ellipsis' })
  }

  for (let page = start; page <= end; page += 1) {
    items.push({ key: `page-${page}`, type: 'page', value: page })
  }

  if (end < total - 1) {
    items.push({ key: 'ellipsis-right', type: 'ellipsis' })
  }

  items.push({ key: `page-${total}`, type: 'page', value: total })
  return items
})
</script>
