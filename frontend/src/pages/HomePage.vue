<template>
  <MainLayout>
    <section class="mx-auto w-full max-w-7xl px-4 py-6 sm:px-6 sm:py-10 lg:px-8 lg:py-12">
      <div class="overflow-hidden rounded-[28px] border border-brand/10 bg-white shadow-soft sm:rounded-[40px]">
        <div class="grid gap-0 lg:grid-cols-[1.08fr_0.92fr]">
          <div class="relative overflow-hidden bg-[linear-gradient(135deg,#fff_0%,#f8efed_28%,#f8fafc_100%)] px-5 py-8 sm:px-10 sm:py-11 lg:px-12 lg:py-14">
            <div class="absolute -right-20 top-10 h-52 w-52 rounded-full bg-brand/5 blur-3xl sm:h-64 sm:w-64"></div>
            <div class="absolute -bottom-12 left-6 h-28 w-28 rounded-full bg-slate-200/50 blur-3xl sm:left-12 sm:h-40 sm:w-40"></div>
            <div class="relative">
              <div class="text-xs font-bold uppercase tracking-[0.35em] text-brand">Freshman Helper</div>
              <h1 class="mt-5 max-w-3xl text-3xl font-bold tracking-tight text-slate-900 sm:mt-6 sm:text-5xl lg:text-6xl">
                你好，新同学！
              </h1>
              <p class="mt-4 max-w-2xl text-sm leading-7 text-slate-600 sm:mt-6 sm:text-base sm:leading-8">
                从报到、住宿、军训到论坛交流和后续智能问答，这里会把新生最常用的信息入口集中到一个地方。
              </p>
              <div class="mt-6 grid gap-3 sm:mt-8 sm:flex sm:flex-wrap sm:gap-4">
                <RouterLink
                  v-if="featureSwitches.forumEnabled"
                  to="/forum"
                  class="rounded-2xl bg-brand px-5 py-3 text-center text-sm font-semibold text-white transition hover:bg-brand-dark sm:px-7 sm:py-4 sm:text-base"
                >
                  进入论坛交流
                </RouterLink>
                <span
                  v-else
                  class="rounded-2xl bg-slate-200 px-5 py-3 text-center text-sm font-semibold text-slate-500 sm:px-7 sm:py-4 sm:text-base"
                >
                  论坛交流已关闭
                </span>
                <RouterLink
                  v-if="featureSwitches.assistantEnabled"
                  to="/assistant"
                  class="rounded-2xl border border-brand/20 bg-white/80 px-5 py-3 text-center text-sm font-semibold text-brand transition hover:bg-brand/5 sm:px-7 sm:py-4 sm:text-base"
                >
                  去问问智能问答
                </RouterLink>
                <span
                  v-else
                  class="rounded-2xl border border-slate-200 bg-slate-100 px-5 py-3 text-center text-sm font-semibold text-slate-500 sm:px-7 sm:py-4 sm:text-base"
                >
                  智能问答已关闭
                </span>
              </div>
              <div class="mt-8 grid gap-3 sm:mt-12 sm:gap-4 sm:grid-cols-3">
                <div class="rounded-[22px] bg-white/80 p-4 shadow-soft ring-1 ring-white sm:rounded-[26px] sm:p-5">
                  <div class="text-xs font-bold uppercase tracking-[0.28em] text-brand">Forum</div>
                  <div class="mt-2 text-xl font-bold text-slate-900 sm:mt-3 sm:text-2xl">贴吧式交流</div>
                  <div class="mt-2 text-sm leading-7 text-slate-500">先看帖，再进入主楼与楼中楼讨论。</div>
                </div>
                <div class="rounded-[22px] bg-white/80 p-4 shadow-soft ring-1 ring-white sm:rounded-[26px] sm:p-5">
                  <div class="text-xs font-bold uppercase tracking-[0.28em] text-brand">Guide</div>
                  <div class="mt-2 text-xl font-bold text-slate-900 sm:mt-3 sm:text-2xl">入学指引</div>
                  <div class="mt-2 text-sm leading-7 text-slate-500">宿舍、学习、军训、校园生活分类查看。</div>
                </div>
                <div class="rounded-[22px] bg-white/80 p-4 shadow-soft ring-1 ring-white sm:rounded-[26px] sm:p-5">
                  <div class="text-xs font-bold uppercase tracking-[0.28em] text-brand">Campus</div>
                  <div class="mt-2 text-xl font-bold text-slate-900 sm:mt-3 sm:text-2xl">全景校园</div>
                  <div class="mt-2 text-sm leading-7 text-slate-500">通过外部全景入口快速了解校园环境。</div>
                </div>
              </div>
            </div>
          </div>

          <div class="grid gap-3 bg-[linear-gradient(180deg,#f8fafc_0%,#ffffff_100%)] p-5 sm:gap-4 sm:grid-cols-2 sm:p-8 lg:p-10">
            <div class="rounded-[22px] bg-white p-5 shadow-soft sm:rounded-[28px] sm:p-6">
              <div class="text-sm font-bold uppercase tracking-[0.28em] text-brand">Campus Notes</div>
              <div class="mt-3 text-xl font-bold text-slate-900 sm:mt-4 sm:text-2xl">新生最关心</div>
              <div class="mt-3 space-y-2 text-sm leading-7 text-slate-500">
                <div>宿舍床垫需不需要自己准备</div>
                <div>军训时间和强度</div>
                <div>学校食堂和作息</div>
              </div>
            </div>
            <div class="rounded-[22px] bg-brand p-5 text-white shadow-soft sm:rounded-[28px] sm:p-6">
              <div class="text-sm font-bold uppercase tracking-[0.28em] text-white/75">Community</div>
              <div class="mt-3 text-xl font-bold sm:mt-4 sm:text-2xl">交流先行</div>
              <div class="mt-3 text-sm leading-7 text-white/80">
                当前系统最完整的能力是论坛交流，适合先沉淀新生问题和老生经验。
              </div>
            </div>
            <div class="rounded-[22px] bg-white p-5 shadow-soft sm:col-span-2 sm:rounded-[28px] sm:p-6">
              <div class="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between sm:gap-4">
                <div>
                  <div class="text-sm font-bold uppercase tracking-[0.28em] text-brand">University</div>
                  <div class="mt-3 text-xl font-bold text-slate-900 sm:mt-4 sm:text-2xl">个人学习使用，非官方网站</div>
                </div>
                <span class="inline-flex w-fit rounded-full bg-emerald-50 px-4 py-2 text-sm font-semibold text-emerald-700"></span>
              </div>
              <div class="mt-3 text-sm leading-7 text-slate-500 sm:mt-4">
                河北工程大学坐落于河北邯郸，是省重点骨干大学、省部共建高校，学科门类齐全，兼具工程特色与应用型人才培养优势。
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  </MainLayout>
</template>

<script setup>
import { RouterLink } from 'vue-router'
import MainLayout from '../layouts/MainLayout.vue'
import { useAppShell } from '../stores/appShell'

const { featureSwitches } = useAppShell()
</script>
