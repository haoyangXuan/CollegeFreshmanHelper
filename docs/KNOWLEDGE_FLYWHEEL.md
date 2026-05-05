# 知识入库飞轮开发文档

本文档定义“论坛内容 -> 知识提炼 -> 知识入库 -> RAG 可检索 -> 继续反哺论坛”的第一版开发方案。

适用项目：

- `/Users/xuan/IdeaProjects/CollegeFreshmanHelper`

## 1. 目标

知识入库飞轮要解决的不是“手工录知识”，而是把论坛里持续产生的高价值内容稳定转成知识库内容，并进入问答主链路。

第一版目标：

1. 从论坛帖子 / 回复中识别候选知识内容
2. 支持后台人工确认后入库
3. 入库后自动写入 MySQL
4. 自动完成 Embedding 和 Qdrant 写入
5. 成功后进入 RAG 在线检索
6. 把贡献关系反写到用户与知识记录上

明确不在第一版内的内容：

- 全自动无审核入库
- 复杂知识分类体系
- 多知识源混合抽取
- 高级重排 / 评测平台

## 2. 当前基础

当前项目已经具备以下能力：

- 论坛帖子、回复、点赞、删除链路已完成
- 知识表 `knowledge_qa_trace` 已存在
- 百炼 Embedding 已接入
- Qdrant 已接入
- RAG 流式问答已接入
- `knowledge_qa_trace` 已有 `contributor_user_id`
- `knowledge_qa_trace` 已有 `source_reply_id`

当前已明确的业务约束：

1. 论坛回复被提炼进知识库时，自动写 `contributor_user_id`
2. 如果是从回复提炼来的，再写 `source_reply_id`

补充建议：

- 如果来源于帖子，也应写 `source_post_id`
- 一条知识只保留一个主来源，避免来源关系混乱

## 3. 飞轮全链路

第一版推荐链路：

1. 论坛产生内容
2. 系统识别“可能有价值”的帖子 / 回复
3. 进入“待提炼”池
4. 后台管理员点击“提炼为知识”
5. 调用 LLM 将原始内容整理成标准问答
6. 人工确认后写入 `knowledge_qa_trace`
7. 生成 embedding
8. 写入 Qdrant
9. 回写同步状态
10. 后续被问答命中，继续沉淀使用效果

这套链路的核心原则：

- 内容来源于论坛
- 入库前有人审一次
- 入库后自动完成检索同步
- 知识与贡献用户保持可追踪

## 4. 第一版范围

第一版只做“半自动飞轮”。

也就是：

- 候选内容来源自动识别
- 知识问答内容可由 LLM 辅助生成
- 最终是否入库由后台人工确认

不要一开始就做成全自动直入库。原因很直接：

- 论坛回复噪音很大
- 很多内容是情绪表达，不适合做知识
- 一旦自动写入检索库，脏数据会直接污染问答质量

## 5. 数据模型设计

### 5.1 已有表复用

已有表：

- `forum_post`
- `forum_reply`
- `knowledge_qa_trace`
- `user_stats`

`knowledge_qa_trace` 第一版重点使用字段：

- `id`
- `question_text`
- `answer_text`
- `context_text`
- `category`
- `source_post_id`
- `source_reply_id`
- `contributor_user_id`
- `like_count_snapshot`
- `reward_points`
- `status`
- `sync_status`
- `enabled`

### 5.2 建议新增候选表

建议新增：

- `knowledge_extract_candidate`

用途：

- 承接论坛中的“待提炼内容”
- 记录候选来源
- 记录提炼状态
- 记录生成草稿
- 避免直接把半成品写进正式知识表

建议字段：

- `id`
- `source_type`
  可选值：`post` / `reply`
- `source_post_id`
- `source_reply_id`
- `contributor_user_id`
- `title_snapshot`
- `content_snapshot`
- `like_count_snapshot`
- `reply_count_snapshot`
- `status`
  可选值：`pending` / `processing` / `reviewing` / `approved` / `rejected` / `imported`
- `draft_question`
- `draft_answer`
- `draft_context`
- `draft_category`
- `extract_reason`
- `review_admin_id`
- `review_remark`
- `created_at`
- `updated_at`
- `deleted`

建议索引：

- `idx_kec_status`
- `idx_kec_source_post_id`
- `idx_kec_source_reply_id`
- `idx_kec_contributor_user_id`

### 5.3 为什么需要候选表

不要直接从论坛一键写 `knowledge_qa_trace`，原因有三点：

1. 正式知识表应该只存“可上线”的知识
2. 候选内容可能会多次重试提炼
3. 后台需要看到“待处理队列”

## 6. 候选识别规则

第一版不要搞太复杂，先走可解释规则。

### 6.1 回复候选优先级最高

优先从回复中提炼，因为论坛里真正可复用的知识，通常先出现在高质量回复里。

第一版可用规则：

1. 回复字数达到阈值，例如 `>= 40`
2. 回复被点赞数达到阈值，例如 `>= 3`
3. 不是纯表情、纯语气词、纯灌水
4. 不是“同问”“不知道”“哈哈哈”这类低信息内容
5. 未被删除
6. 未被隐藏

### 6.2 帖子候选作为补充

帖子也可以入候选池，但优先级低于回复。

适合提炼为知识的帖子通常是：

- 标题明确
- 正文结构完整
- 本身就在讲流程、经验、注意事项

### 6.3 候选触发时机

推荐三种触发方式：

1. 定时扫描
2. 管理员手动加入候选
3. 后续再补“高赞后自动入候选”

第一版建议先做前两种：

- 定时任务每天 / 每小时扫一次
- 后台列表支持管理员手动加入候选

## 7. 知识提炼规则

从论坛内容提炼知识时，不是原文照搬，而是整理成标准 QA。

### 7.1 输出格式

建议统一输出：

- `question_text`
- `answer_text`
- `context_text`
- `category`

约束：

- `question_text`：一句清晰问题
- `answer_text`：直接可回答用户
- `context_text`：保留补充说明、限制条件、原始上下文
- `category`：可空

### 7.2 提炼提示词要求

LLM 提炼时要明确要求：

1. 只基于原文，不要编造
2. 保留学校场景和条件限制
3. 输出可直接进入知识库的中文问答
4. 若原文信息不足，标记“不建议入库”

### 7.3 管理员审核点

后台审核时至少看四件事：

1. 问题是否明确
2. 回答是否完整
3. 是否存在幻觉补充
4. 是否适合长期复用

## 8. 入库与同步链路

正式入库建议严格按这个顺序执行：

1. 写 MySQL `knowledge_qa_trace`
2. 生成 embedding
3. 写 Qdrant
4. 回写同步状态
5. 更新用户统计
6. 触发头衔重算

原因：

- MySQL 是主数据源
- Qdrant 是检索加速层，不应成为唯一真相源

### 8.1 写入 `knowledge_qa_trace` 时必须补齐的字段

来源于回复时：

- `contributor_user_id = reply.user_id`
- `source_reply_id = reply.id`
- `source_post_id = reply.post_id`

来源于帖子时：

- `contributor_user_id = post.user_id`
- `source_post_id = post.id`
- `source_reply_id = null`

建议同时写快照：

- `like_count_snapshot`
- `reward_points`

即使奖励逻辑删除了，字段如果还在表里，也可以先写 `0`，保证结构稳定。

### 8.2 同步状态建议

建议继续沿用你当前文案：

- `1`：待同步检索库
- `2`：已启用
- `3`：失败
- `4`：已下线

推荐语义：

- MySQL 写入成功后：`1`
- Qdrant 写入成功后：`2`
- Embedding / Qdrant 任一步失败：`3`
- 后台手动停用：`4`

## 9. 后台功能设计

第一版后台至少要有三块。

### 9.1 候选列表

页面建议：

- `后台管理 -> 知识运营 -> 候选池`

字段建议：

- 来源类型
- 来源内容摘要
- 来源作者
- 点赞数 / 回复数
- 候选状态
- 创建时间
- 操作

操作建议：

- 查看原帖 / 原回复
- LLM 生成知识草稿
- 编辑草稿
- 审核通过并入库
- 驳回

### 9.2 知识草稿编辑弹窗

字段：

- 问题
- 回答
- 上下文
- 分类

按钮：

- 重新生成
- 保存草稿
- 确认入库

### 9.3 正式知识管理

这一块你已经有知识库管理页，第一版只需要补两点：

1. 显示来源帖子 / 来源回复
2. 显示贡献用户

## 10. 后端模块拆分建议

建议新增模块如下。

### 10.1 service

- `KnowledgeExtractCandidateService`
- `KnowledgeExtractionService`
- `KnowledgeIngestionService`

职责划分：

- `KnowledgeExtractCandidateService`
  负责候选扫描、候选创建、状态流转
- `KnowledgeExtractionService`
  负责调用 LLM 生成知识草稿
- `KnowledgeIngestionService`
  负责正式入库、embedding、Qdrant、状态回写

### 10.2 controller

建议新增后台接口：

- `GET /api/admin/knowledge/candidates`
- `POST /api/admin/knowledge/candidates/{id}/generate-draft`
- `PUT /api/admin/knowledge/candidates/{id}/draft`
- `POST /api/admin/knowledge/candidates/{id}/approve`
- `POST /api/admin/knowledge/candidates/{id}/reject`
- `POST /api/admin/knowledge/candidates/manual-add`

### 10.3 定时任务

建议新增：

- `KnowledgeCandidateScanJob`

职责：

- 定时扫描最近新增的帖子 / 回复
- 根据规则生成候选
- 避免重复入候选

## 11. 任务拆分顺序

建议按下面顺序开发，不要乱穿插。

### 第一步：候选池表结构

完成内容：

- 新增 Flyway migration
- 创建 `knowledge_extract_candidate`
- 建索引

### 第二步：候选池后端

完成内容：

- entity / mapper / service / controller
- 候选列表
- 手动加入候选
- 状态流转

### 第三步：候选扫描任务

完成内容：

- 扫描高质量回复
- 扫描高质量帖子
- 去重插入候选池

### 第四步：LLM 提炼草稿

完成内容：

- 从候选内容生成 `question / answer / context / category`
- 支持后台二次编辑

### 第五步：正式入库服务

完成内容：

- 写 `knowledge_qa_trace`
- 生成 embedding
- 写 Qdrant
- 回写同步状态
- 更新 `user_stats`

### 第六步：后台前端

完成内容：

- 候选池列表页
- 草稿编辑弹窗
- 审核入库动作

### 第七步：联调验收

完成内容：

- 候选生成成功
- 草稿生成成功
- 正式入库成功
- RAG 可命中
- 贡献用户可展示

## 12. 验收标准

第一版完成，至少满足以下验收条件：

1. 管理员能在后台看到候选内容
2. 候选内容能生成知识草稿
3. 草稿可编辑后入库
4. 入库后 MySQL 有正式知识记录
5. 入库后 Qdrant 有对应向量
6. 问答接口能检索到新知识
7. 知识记录能回溯到来源帖子 / 回复
8. 知识记录能回溯到贡献用户

## 13. 风险点

第一版最容易出问题的地方有四个。

1. 候选识别噪音太高
2. LLM 提炼时编造信息
3. MySQL 成功但 Qdrant 失败，导致状态不一致
4. 同一条回复被重复提炼入库

对应处理：

1. 候选先走保守阈值
2. 草稿必须人工审核
3. 明确同步状态与失败重试机制
4. 对 `source_reply_id` / `source_post_id` 做幂等校验

## 14. 第二版可继续扩展

第一版跑通后，再考虑这些增强：

1. 高赞回复自动提炼
2. 管理员一键“从帖子精选回复生成知识”
3. 提炼后自动生成多个问法
4. 知识质量评分
5. 失效知识自动下线
6. 命中率 / 引用率 / 点踩率分析
7. 回答被采纳后自动提高候选优先级

## 15. 最终结论

你这个项目的知识入库飞轮，最稳妥的第一版不是“论坛内容直接进知识库”，而是：

`论坛内容 -> 候选池 -> LLM 生成草稿 -> 人工确认 -> 写 MySQL -> Embedding -> 写 Qdrant -> RAG 检索`

这样做的好处是：

- 不会把论坛噪音直接灌进检索库
- 能保留论坛贡献关系
- 能和你现在的后台管理、用户头衔、知识统计自然接起来
- 后续要做自动化，只需要逐步减少人工审核占比，不需要推翻结构
