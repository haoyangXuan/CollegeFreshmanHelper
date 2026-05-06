<template>
  <MainLayout>
    <section class="bg-[linear-gradient(180deg,#fff8ef_0%,#fff_220px)]">
      <div class="mx-auto w-full max-w-4xl px-4 py-10 sm:px-6 lg:px-8">
        <div class="space-y-6">
          <div class="rounded-[30px] border border-brand/10 bg-white px-6 py-7 shadow-soft sm:px-8">
            <div class="text-xs font-bold uppercase tracking-[0.35em] text-brand">Assistant</div>
            <h1 class="mt-3 text-4xl font-bold tracking-tight text-slate-900">智能问答</h1>
            <p class="mt-3 text-sm leading-7 text-slate-500">
              输入问题，直接查看回答和来源。
            </p>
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
