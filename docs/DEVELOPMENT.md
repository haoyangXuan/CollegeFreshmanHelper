# 开发文档

## 1. 当前开发状态

### 已完成

- 注册、登录、退出、当前用户信息
- 登录 / 注册前端基础校验
- 注册补充 `confirmPassword`、`role`、`admissionYear`
- 账号文案统一替换“用户名”
- 导航校徽资源替换为 `resources/pictures/xiaohui.png`
- 论坛发帖、帖子列表、帖子详情
- 论坛分类筛选、热门排序、无限滚动
- 论坛返回列表位置恢复
- 多层回复语义支持，前端双层展示
- 帖子点赞、回复点赞
- “我的点赞”接口与前端展示
- 作者删除自己的帖子
- 作者删除自己的回复
- 登录用户浏览去重
- 个人中心概览、我的帖子、我的回复、我的点赞、我的获赞
- 用户资料、头像、身份、入学年份修改
- 头衔统一到 `sys_title`
- 自动授予 / 自动佩戴头衔
- 后台人工授予 / 撤销头衔
- 后台管理员账号管理
- 后台帖子管理、评论管理、用户治理
- 后台知识库管理
- 后台操作日志查询
- 本地论坛测试造数脚本
- 智能问答第一版
- 百炼 LLM / Embedding 接入
- 知识导入脚本串起 `MySQL -> Embedding -> Qdrant -> 回写状态`
- 智能问答流式输出
- 智能问答 Markdown 渲染

### 已删除

- 奖励申请整条业务线已经移除
- 奖励申请审核接口已经移除
- 个人中心奖励资格相关文案已经移除
- 前端曾加过的分页 UI 已按要求删除

### 未完成

- 文本审核
- 图片审核
- RabbitMQ 审核链路
- OSS 上传
- 论坛高价值回复提炼入库
- Qdrant 在线检索
- 更完整的匿名防刷

说明：

- `Qdrant` 不是完全未接，只是还没接到问答运行时主链路
- `LLM / Embedding` 已接入，不再属于未完成项

## 2. 模块说明

### `auth`

负责：

- 注册
- 登录
- 退出
- 获取当前用户

补充说明：

- 前端文案叫“账号”，后端字段仍是 `username`
- 注册默认 `admissionYear = 2026`

### `forum`

负责：

- 帖子创建、列表、详情
- 回复创建与双层组装
- 帖子点赞 / 回复点赞
- 浏览计数
- 作者自删帖子 / 回复

当前前端策略：

- 后端仍提供分页接口
- 前端用无限滚动持续拉取分页数据

### `user`

负责：

- 我的概览
- 我的帖子
- 我的回复
- 我的点赞
- 我的获赞
- 用户资料维护
- 用户统计
- 头衔显示与规则计算

### `admin`

负责后台治理能力，包括：

- 管理员账号管理
- 帖子治理
- 评论治理
- 用户封禁治理
- 头衔管理
- 知识库管理
- 操作日志

### `knowledge`

负责：

- 知识条目分页查询
- 手动新增知识条目
- 更新知识条目状态
- 联动用户统计

### `rag`

负责：

- 智能问答入口
- 百炼 LLM / Embedding 接入
- 文本召回、候选重排、答案组织
- 流式问答输出

### `workflow`

负责：

- 论坛飞轮预留入口

当前状态：

- 只有接口预留
- 还没有实现类

### `common`

负责：

- 通用响应
- 全局异常
- 配置
- 静态资源映射
- MyBatis-Plus 分页配置

## 3. 当前问答链路

### 3.1 已实现的问答方式

- `POST /api/assistant/stream-ask`

### 3.2 当前检索方式

当前不是“问题直接去 Qdrant 检索”，而是：

1. 从 MySQL `knowledge_qa_trace` 读取已启用知识
2. 在 Java 中做文本匹配与加权打分
3. 用 Embedding 对候选条目做 rerank
4. 交给百炼 LLM 输出答案

### 3.3 0 命中策略

- `matchedCount = 0` 时
- 不再直接走固定兜底文案
- 优先由大模型输出“知识未命中前提下的谨慎回复”
- 只有模型不可用或失败时，才退回固定兜底

## 4. 当前核心规则

### 4.1 回复模型

- 数据层允许回复任意回复
- 展示层强制压成双层
- 一级回复删除时级联删除子回复
- 二级回复删除时仅删自身

### 4.2 点赞模型

- 点赞关系持久化在 `forum_like_record`
- 点赞时间可持久化查询
- Redis 负责关系缓存和计数缓存
- 定时回刷最终计数到 MySQL

### 4.3 头衔模型

- 用户只能拥有一个头衔
- 用户也只能佩戴这一个头衔
- 管理员手动头衔优先级最高
- 自动头衔根据 `sys_title(grant_type=1)` 规则计算
- 自动头衔变更时直接更新用户当前唯一头衔记录

### 4.4 统计模型

`user_stats` 当前至少包含：

- 回复数
- 获赞数
- 知识贡献数
- 精选回答数

其中：

- `knowledgeContributionCount` 来源于 `knowledge_qa_trace.contributor_user_id`
- `featuredAnswerCount` 来源于 `knowledge_qa_trace.source_reply_id is not null`

### 4.5 知识库状态模型

当前知识条目状态展示：

- `1`：待同步检索库
- `2`：已启用
- `3`：失败
- `4`：已下线

说明：

- “待同步检索库”表示知识已在 MySQL 中，但还需要重新做 Embedding / Qdrant 同步

## 5. 后台管理能力现状

### 管理员账号

- 超级管理员新增普通管理员
- 超级管理员启用 / 禁用普通管理员
- 支持筛选和列表查询

### 帖子管理

- 支持搜索
- 支持隐藏、恢复、删除帖子

### 评论管理

- 支持搜索
- 支持隐藏、恢复、删除评论

### 用户治理

- 支持按账号 / 昵称 / 用户 ID 搜索
- 支持角色、状态筛选
- 管理员可封禁普通用户
- 管理员可解封普通用户
- 不能处理超级管理员

### 头衔管理

- 读取头衔列表
- 按账号授予头衔
- 撤销头衔
- 查看用户当前头衔

### 知识库管理

- 新增知识条目
- 上下线知识条目
- 将知识打回“待同步检索库”
- 查询知识条目
- 联动刷新贡献统计和自动头衔

## 6. 前端结构现状

### 已拆分的页面

- “我的”页面已拆成：
  - `MePage.vue`
  - `useMyCenter.js`
  - `components/me/*`
- “后台管理”页面已拆成：
  - `AdminPage.vue`
  - `useAdminConsole.js`
  - `components/admin/*`
- “智能问答”页面已拆成：
  - `AssistantPage.vue`
  - `useAssistantChat.js`
  - `components/assistant/*`

### 智能问答前端现状

- 页面已精简为：标题、提问框、回答、来源
- 支持流式逐段显示
- 支持停止生成
- 支持 Markdown 渲染

## 7. 本地联调

### 后端启动

```bash
mvn spring-boot:run
```

### 前端启动

```bash
cd frontend
npm install
npm run dev
```

### 编译检查

```bash
mvn -q -DskipTests compile
cd frontend && npm run build
```

### 种子知识导入

```bash
mvn -q -DskipTests dependency:build-classpath -Dmdep.outputFile=/tmp/cfh_cp.txt
bash -lc 'CP="target/classes:$(cat /tmp/cfh_cp.txt)"; javac -cp "$CP" scripts/ImportKnowledgeJson.java && java -cp "$CP:scripts" ImportKnowledgeJson'
```

## 8. Flyway 与数据库注意事项

### 当前迁移

- `V1__init_schema.sql`
- `V2__seed_superadmin_login.sql`
- `V3__fix_user_stats_deleted_column.sql`
- `V4__add_forum_like_record.sql`
- `V5__enforce_single_user_title.sql`

### 说明

- 初始化 SQL 已经去掉奖励申请逻辑
- 老开发库如果执行过更早版本，可能需要重建或 `repair`
- `V5` 会把 `sys_user_title` 收口成单用户唯一记录

## 9. 当前推荐下一步

1. 将 Qdrant 在线检索接入问答主链路
2. 实现论坛回复提炼入知识库飞轮
3. 在飞轮里补 `contributor_user_id` 与 `source_reply_id`
4. 接入内容审核
5. 补 OSS 上传与风控
