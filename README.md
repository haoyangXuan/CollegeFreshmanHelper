# 高校新生入学服务与交流平台

面向高校新生的校园论坛、个人中心、后台治理、知识库与智能问答项目。

当前主线已经落地为：

- 论坛
- 个人中心
- 后台管理
- 智能问答第一版
- 知识审核台第一版
- 头衔系统第一版

仍在后续迭代中的部分主要是：

- 内容审核
- 论坛飞轮入知识库
- 检索效果优化
- OSS 上传
- 更严格的风控与防刷

## 1. 当前实际状态

### 已完成

- 注册、登录、退出、当前用户信息
- 登录 / 注册前端基础校验与规则提示
- 前端“用户名”文案统一改成“账号”
- 注册补充 `confirmPassword`、`role`、`admissionYear`
- 注册默认入学年份 `2026`
- 导航校徽替换为 `resources/pictures/xiaohui.png`
- 论坛发帖、帖子详情、双层展示回复、点赞、浏览数、热门排序、分类筛选
- 回复“多层语义、双层展示”模型
- 作者删除自己的帖子和回复
- 论坛无限滚动
- 从帖子详情返回论坛时恢复列表状态与滚动位置
- 个人中心“我的资料 / 我的帖子 / 我的回复 / 我的点赞 / 我的获赞”
- 头衔系统统一到 `sys_title + sys_user_title`
- 自动授予 / 自动佩戴头衔
- 后台按账号人工授予 / 撤销头衔
- 后台管理员账号、帖子、评论、用户、问题审核、知识库、头衔、操作日志治理
- 后台多页签自定义分页
- 知识库种子数据导入脚本
- 智能问答第一版
- 百炼 LLM / Embedding 接入
- Qdrant 在线检索接入主问答链路
- 智能问答流式输出
- 智能问答 Markdown 渲染

### 未完成

- 文本审核
- 图片审核
- RabbitMQ 驱动审核链路
- 论坛高价值回复自动提炼入知识库
- OSS 直传上传
- 更完整的匿名防刷与风控

## 2. 技术栈

### 后端

- Java 17
- Spring Boot 3.4.0
- MyBatis-Plus 3.5.10.1
- Sa-Token 1.44.0 + JWT
- MySQL 8.x
- Redis
- RabbitMQ
- Flyway

### 前端

- Vue 3.5
- Vue Router 4
- Element Plus 2.10
- Tailwind CSS 3
- Axios
- Vite 6
- Marked
- DOMPurify

### 当前已接入 / 预备外部能力

- 阿里云百炼 LLM / Embedding
- Qdrant
- 阿里云 OSS（未正式接入业务链路）
- 阿里云内容安全（未接入）

## 3. 目录结构

```text
CollegeFreshmanHelper/
├─ src/main/java/com/example/collegefreshmanhelper/
│  ├─ admin/        后台治理、知识库、头衔、操作日志
│  ├─ auth/         注册登录与登录态
│  ├─ common/       通用响应、异常、配置、分页
│  ├─ forum/        帖子、回复、点赞、浏览
│  ├─ knowledge/    知识条目业务层
│  ├─ rag/          智能问答、百炼接入、检索编排
│  ├─ user/         个人中心、资料、统计、头衔显示
│  └─ workflow/     论坛飞轮预留入口
├─ src/main/resources/db/migration/
│  ├─ V1__init_schema.sql
│  ├─ V2__seed_superadmin_login.sql
│  ├─ V3__fix_user_stats_deleted_column.sql
│  ├─ V4__add_forum_like_record.sql
│  └─ V5__enforce_single_user_title.sql
├─ frontend/src/
│  ├─ api/
│  ├─ components/
│  │  ├─ admin/
│  │  ├─ assistant/
│  │  └─ me/
│  ├─ composables/
│  ├─ layouts/
│  ├─ pages/
│  ├─ router/
│  ├─ stores/
│  └─ utils/
├─ docs/
├─ scripts/
│  ├─ ImportKnowledgeJson.java
│  ├─ InspectDb.java
│  └─ SeedForumData.java
└─ src/main/resources/static/data/
   └─ data.json
```

## 4. 核心业务能力

### 4.1 认证与用户

- 注册、登录、退出、当前用户信息
- 注册支持身份选择：`我是新生 / 我是老生`
- 注册支持可选入学年份，默认值为 `2026`
- 可修改昵称、头像 URL、身份、入学年份

### 4.2 论坛

- 帖子列表分页接口
- 前端无限滚动加载
- 排序：`最新发布 / 热门优先`
- 分类筛选：`宿舍 / 学习 / 食堂 / 军训 / 其他`
- 帖子详情、图片展示、浏览计数
- 一级回复和楼中楼展示
- 帖子点赞 / 取消点赞
- 回复点赞 / 取消点赞
- 作者删除自己的帖子
- 作者删除自己的回复
- 从详情返回论坛时恢复原列表位置

### 4.3 个人中心

- 我的资料
- 我的帖子
- 我的回复
- 我的点赞
- 我的获赞
- 头衔展示与规则说明

### 4.4 后台管理

当前后台一级 tab：

- 管理员账号
- 帖子管理
- 评论管理
- 用户治理
- 问题审核
- 头衔发放
- 知识库运营
- 操作日志

当前后台已完成统一自定义分页的页面：

- 问题审核
- 知识库运营
- 帖子管理
- 评论管理
- 用户治理
- 头衔发放
- 操作日志

分页规则：

- 不使用 `el-pagination`
- 使用自定义分页按钮
- 支持每页 `5 / 10 / 20 / 50`
- 底部统一展示：
  - 上一页
  - 数字页码
  - 下一页

### 4.5 智能问答第一版

- 页面已拆分为 `page + composable + components`
- 仅保留流式问答接口
- 支持 LLM 返回 Markdown 格式的前端渲染
- 0 命中时不再直接输出固定兜底文案，而是优先由大模型给出谨慎回答

## 5. 当前 RAG 实际形态

当前在线问答主链路已经切到 Qdrant 在线检索。

整体流程：

1. 接收用户问题
2. 通过 Embedding 生成查询向量
3. 直接到 Qdrant 做在线向量检索
4. 将召回到的知识片段交给百炼 LLM 组织答案
5. 以流式方式返回前端

当前链路约束：

- 已删除一次性问答接口
- 只保留流式问答
- 不允许再降级回 Java 本地手工文本加权检索
- Qdrant 检索失败时，直接返回“未检索到内容”
- Qdrant 不可用时，直接返回“当前检索不可用”
- 命中为 0 时，不再固定走旧兜底文案，而是允许大模型继续回答

## 6. 核心设计约束

### 6.1 回复模型

- 一级回复：`parent_id = 0`
- 楼中楼回复：`parent_id = 所属一级回复ID`
- 实际回复目标：`reply_to_reply_id`
- 实际回复用户：`reply_to_user_id`

说明：

- 数据层允许回复任意回复
- 展示层强制压成双层
- 一级回复删除时级联删除子回复
- 二级回复删除时仅删自身

### 6.2 点赞模型

- `forum_like_record` 持久化点赞关系与点赞时间
- Redis 保存点赞关系和计数缓存
- 定时任务回刷最终计数到 MySQL
- “我的点赞”按持久化点赞记录查询

### 6.3 浏览数模型

- 当前仅对登录用户做去重
- 维度：`postId + userId`
- TTL：12 小时

### 6.4 头衔模型

- 头衔统一来自 `sys_title`
- 用户实际佩戴状态统一来自 `sys_user_title`
- 一个用户只能有一条 `sys_user_title`
- 管理员手动授予优先级最高
- 没有管理员头衔时，系统根据规则自动授予 / 自动切换默认头衔

### 6.5 知识库状态模型

后台知识条目当前主要状态文案为：

- `1`：待同步检索库
- `2`：已启用
- `4`：已下线

其中“待同步检索库”表示：

- 条目已进入 MySQL
- 但还需要重新做 Embedding / Qdrant 同步

## 7. 头衔现状

当前前后端统一使用 `sys_title`，默认头衔不再前端硬编码。

当前展示颜色规则：

- `热心答主`：蓝色
- `高赞答主`：蓝色
- `知识共建者`：蓝色
- `校园百晓生`：紫色
- `官方认证学长`：金色

## 8. 当前知识飞轮状态

当前已完成第一版：

- 扫描论坛候选
- 候选问题审核
- AI 整理知识草稿
- 保存草稿
- 通过入库
- 驳回候选

当前审核规则：

- “生成草稿”文案已改为“AI整理为知识草稿”
- AI 整理不覆盖答案
- 答案默认始终保留原始内容
- AI 只整理问题、分类、补充说明
- “上下文”字段已改为“补充说明”

后续需要继续补：

- 论坛回复提炼入知识库时自动写 `contributor_user_id`
- 如果来源是回复，再写 `source_reply_id`

## 9. 数据库与迁移

### 9.1 迁移版本

- [V1__init_schema.sql](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/db/migration/V1__init_schema.sql)
- [V2__seed_superadmin_login.sql](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/db/migration/V2__seed_superadmin_login.sql)
- [V3__fix_user_stats_deleted_column.sql](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/db/migration/V3__fix_user_stats_deleted_column.sql)
- [V4__add_forum_like_record.sql](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/db/migration/V4__add_forum_like_record.sql)
- [V5__enforce_single_user_title.sql](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/db/migration/V5__enforce_single_user_title.sql)

### 9.2 核心表

- `sys_user`
- `user_stats`
- `sys_title`
- `sys_user_title`
- `forum_post`
- `forum_post_image`
- `forum_reply`
- `forum_like_record`
- `knowledge_qa_trace`
