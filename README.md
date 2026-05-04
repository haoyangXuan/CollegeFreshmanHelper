# 高校新生入学服务与交流平台

面向高校新生的入学服务、论坛交流与智能问答项目。当前主线已经落地为：

- 论坛
- 个人中心
- 后台管理
- 智能问答第一版

仍在后续迭代中的部分主要是：

- 内容审核
- 论坛飞轮入知识库
- Qdrant 在线检索接入主问答链路
- OSS 上传
- 更严格的风控与防刷

## 1. 当前实际状态

### 已完成

- 注册、登录、退出、当前用户信息
- 登录 / 注册前端基础校验与字段级提示
- 注册补充 `confirmPassword`、`role`、`admissionYear`
- 前端“用户名”文案统一改成“账号”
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
- 后台管理员账号、帖子、评论、用户、知识库、操作日志治理
- 知识库种子数据导入脚本
- 智能问答第一版
- 百炼 LLM / Embedding 接入
- 智能问答流式输出
- 智能问答 Markdown 渲染

### 未完成

- 文本审核
- 图片审核
- RabbitMQ 驱动审核链路
- 论坛高价值回复自动提炼入知识库
- Qdrant 在线检索接入问答主链路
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
│  ├─ rag/          智能问答、百炼接入、问答编排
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

- 管理员账号管理
- 帖子管理
- 评论管理
- 用户治理
- 运营台
- 知识库管理
- 头衔管理
- 操作日志查询

### 4.5 智能问答第一版

- 页面已拆分为 `page + composable + components`
- 仅保留流式问答接口
- 支持 LLM 返回 Markdown 格式的前端渲染
- 0 命中时不再直接输出固定兜底文案，而是优先由大模型给出谨慎回答

说明：

- 当前问答链路已经可用
- 但检索主干仍不是 Qdrant 在线向量召回

## 5. 当前 RAG 实际形态

当前不是“纯向量检索 RAG”，而是：

1. 从 MySQL `knowledge_qa_trace` 读取已启用知识
2. 在 Java 中做文本匹配和加权打分
3. 如果 Embedding 可用，对候选知识做一次相似度重排
4. 将前几条候选知识交给百炼 LLM 组织回答
5. 如果 0 命中，则让 LLM 基于“知识未命中”的前提输出谨慎回复

当前状态可以概括为：

- MySQL：主知识源
- Java 文本匹配：主召回
- Embedding：候选重排
- LLM：答案组织与 0 命中自然回复
- Qdrant：已接入导入链路，但未成为在线检索主入口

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
- `3`：失败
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

## 8. 数据库与迁移

### 8.1 迁移版本

- [V1__init_schema.sql](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/db/migration/V1__init_schema.sql)
- [V2__seed_superadmin_login.sql](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/db/migration/V2__seed_superadmin_login.sql)
- [V3__fix_user_stats_deleted_column.sql](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/db/migration/V3__fix_user_stats_deleted_column.sql)
- [V4__add_forum_like_record.sql](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/db/migration/V4__add_forum_like_record.sql)
- [V5__enforce_single_user_title.sql](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/db/migration/V5__enforce_single_user_title.sql)

### 8.2 核心表

- `sys_user`
- `user_stats`
- `sys_title`
- `sys_user_title`
- `forum_post`
- `forum_post_image`
- `forum_reply`
- `forum_like_record`
- `knowledge_qa_trace`
- `admin_operation_log`

### 8.3 已知说明

- `knowledge_qa_trace` 已预留 `contributor_user_id`、`source_reply_id`
- 论坛飞轮真正接入后，需要在“回复提炼进知识库”时补齐这两个字段
- 当前本地库已经造过较多论坛测试数据，便于联调无限滚动和互动数据
- 本地还提供了 `data.json` 种子知识导入脚本

### 8.4 默认超级管理员

- 账号：`superadmin`
- 密码：`Admin@123456`

上线前必须修改默认密码。

## 9. 本地联调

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

### 知识导入脚本

```bash
mvn -q -DskipTests dependency:build-classpath -Dmdep.outputFile=/tmp/cfh_cp.txt
bash -lc 'CP="target/classes:$(cat /tmp/cfh_cp.txt)"; javac -cp "$CP" scripts/ImportKnowledgeJson.java && java -cp "$CP:scripts" ImportKnowledgeJson'
```

说明：

- 当前脚本会按 `MySQL -> Embedding -> Qdrant -> 回写状态` 执行

## 10. 当前推荐下一步

1. 将 Qdrant 在线检索接入问答主链路
2. 实现论坛回复提炼入知识库飞轮
3. 在飞轮里补 `contributor_user_id` 与 `source_reply_id`
4. 接入内容审核
5. 补 OSS 上传与风控

## 11. 特别说明

- 奖励申请整条业务线已经删除，不要再恢复
- 内容审核明确放到最后做
