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
                  <div class="mt-2 text-xl font-bold text-slate-900 sm:mt-3 sm:text-2xl">论坛交流</div>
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
              <div class="text-sm font-bold uppercase tracking-[0.28em] text-brand">Features</div>
              <div class="mt-3 text-xl font-bold text-slate-900 sm:mt-4 sm:text-2xl">网站主要功能</div>
              <div class="mt-3 space-y-2 text-sm leading-7 text-slate-500">
                <div>论坛支持发帖、楼中楼回复、点赞互动与内容沉淀</div>
                <div>后台管理覆盖审核、举报处理、数据查看与系统开关</div>
                <div>文本审核贯穿发帖与回复流程，辅助拦截不合规内容</div>
              </div>
            </div>
            <div class="rounded-[22px] bg-brand p-5 text-white shadow-soft sm:rounded-[28px] sm:p-6">
              <div class="text-sm font-bold uppercase tracking-[0.28em] text-white/75">Knowledge Loop</div>
              <div class="mt-3 text-xl font-bold sm:mt-4 sm:text-2xl">知识飞轮</div>
              <div class="mt-3 text-sm leading-7 text-white/80">
                新生提问与老生回答先在论坛里沉淀，经过审核与筛选后进入知识候选，再补充为结构化内容，最后回流到智能问答里继续服务下一批问题。
              </div>
            </div>
            <div class="rounded-[22px] bg-white p-5 shadow-soft sm:col-span-2 sm:rounded-[28px] sm:p-6">
              <div>
                <div>
                  <div class="text-sm font-bold uppercase tracking-[0.28em] text-brand">Assistant</div>
                  <div class="mt-3 text-xl font-bold text-slate-900 sm:mt-4 sm:text-2xl">智能问答</div>
                </div>
              </div>
              <div class="mt-3 text-sm leading-7 text-slate-500 sm:mt-4">
                智能问答基于 RAG 方案运行：先把用户问题转成检索请求，从知识库中召回最相关内容，再把检索结果连同问题一起交给模型生成回答，因此比纯模型直答更贴近站内已沉淀的信息来源。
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
