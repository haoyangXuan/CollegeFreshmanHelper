<template>
  <MainLayout>
    <section class="bg-[linear-gradient(180deg,#fff8ef_0%,#fff7ef_160px,#ffffff_420px)]">
      <div class="mx-auto w-full max-w-5xl px-4 py-8 sm:px-6 sm:py-10 lg:px-8">
        <div class="space-y-6">
          <div class="overflow-hidden rounded-[32px] border border-brand/10 bg-white shadow-soft">
            <div class="bg-[radial-gradient(circle_at_top_left,rgba(154,52,18,0.08),transparent_34%),linear-gradient(180deg,#fffdf8_0%,#ffffff_100%)] px-6 py-7 sm:px-8">
              <div class="flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between">
                <div class="max-w-3xl">
                  <div class="text-xs font-bold uppercase tracking-[0.35em] text-brand">Assistant</div>
                  <h1 class="mt-3 text-4xl font-bold tracking-tight text-slate-900 sm:text-5xl">智能问答</h1>
                  <p class="mt-3 text-sm leading-7 text-slate-500 sm:text-[15px]">
                    目前知识库内容较少，大多数问题无法回答，可尝试询问示例问题
                  </p>
                </div>

                <div class="grid grid-cols-2 gap-3 sm:w-auto">
                  <div class="rounded-[20px] border border-white/80 bg-white/80 px-4 py-3 shadow-sm backdrop-blur">
                    <div class="text-[11px] font-semibold uppercase tracking-[0.2em] text-slate-400">Mode</div>
                    <div class="mt-1 text-sm font-semibold text-slate-700">问答检索</div>
                  </div>
                  <div class="rounded-[20px] border border-white/80 bg-white/80 px-4 py-3 shadow-sm backdrop-blur">
                    <div class="text-[11px] font-semibold uppercase tracking-[0.2em] text-slate-400">Source</div>
                    <div class="mt-1 text-sm font-semibold text-slate-700">显示来源</div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <div v-if="!featureSwitches.assistantEnabled" class="rounded-[30px] border border-rose-100 bg-rose-50 px-6 py-7 text-sm leading-7 text-rose-700 shadow-soft sm:px-8">
            {{ featureSwitches.assistantCloseMessage }}
          </div>

          <template v-else>
            <AssistantInputBox
              :form="form"
              :loading="loading"
              @submit="submitQuestion"
              @fill-example="fillExample"
              @stop="stopStreaming"
            />

            <AssistantAnswerCard
              v-if="result"
              :question="lastQuestion"
              :result="result"
              :loading="loading"
            />

            <AssistantSourceList
              v-if="result"
              :sources="result.sources || []"
            />
          </template>
        </div>
      </div>
    </section>
  </MainLayout>
</template>

<script setup>
import AssistantAnswerCard from '../components/assistant/AssistantAnswerCard.vue'
import AssistantInputBox from '../components/assistant/AssistantInputBox.vue'
import AssistantSourceList from '../components/assistant/AssistantSourceList.vue'
import { useAssistantChat } from '../composables/useAssistantChat'
import MainLayout from '../layouts/MainLayout.vue'
import { useAppShell } from '../stores/appShell'

const { featureSwitches } = useAppShell()

const {
  form,
  loading,
  result,
  lastQuestion,
  submitQuestion,
  fillExample,
  stopStreaming
} = useAssistantChat()
</script>
