# 河北工程大学新生入学帮助系统

面向新生入学阶段的问答、交流与运营后台项目，包含前端站点、Spring Boot 后端、论坛内容治理、邮箱验证码注册、知识库运营、RAG 问答和管理员控制台。

## 项目概览

本项目当前覆盖的核心能力包括：

- 邮箱验证码注册、邮箱登录、当前用户态获取
- 首页、入学指南、论坛交流、个人中心、后台管理
- 帖子发布、回复、点赞、图片上传、内容审核
- 举报提交与后台举报处理
- 管理员后台的帖子管理、评论管理、用户治理、问题审核、头衔发放、知识库运营、操作日志
- 自动头衔与管理员手动头衔
- 基于知识库和向量检索的智能问答

前后端当前是分离开发、同域部署模式：

- 前端：Vue 3 + Vite
- 后端：Spring Boot 3
- 接口前缀：`/api`
- 生产部署建议：Nginx 托管前端静态文件，并将 `/api` 反向代理到后端服务

## 技术栈

### 前端

- Vue 3
- Vue Router
- Vite
- Element Plus
- Tailwind CSS
- Axios

### 后端

- Java 17
- Spring Boot 3.4
- MyBatis-Plus
- Sa-Token + JWT
- Flyway
- MySQL
- Redis
- RabbitMQ
- Spring Mail

### 可选基础设施

- 阿里云内容审核
- 阿里云 OSS
- 阿里云百炼
- Qdrant

## 目录结构

```text
.
├── frontend/                     # Vue 3 前端
│   ├── src/api/                  # 前端 API 封装
│   ├── src/components/           # 页面组件与后台组件
│   ├── src/layouts/              # 主布局
│   ├── src/pages/                # 页面级组件
│   ├── src/router/               # 路由配置
│   └── src/stores/               # 状态管理
├── src/main/java/com/example/collegefreshmanhelper/
│   ├── admin/                    # 后台管理
│   ├── auth/                     # 登录、注册、邮箱验证码
│   ├── common/                   # 通用配置、异常、拦截器、工具类
│   ├── forum/                    # 帖子、回复、点赞、审核、图片
│   ├── knowledge/                # 知识库服务
│   ├── rag/                      # 问答与向量检索
│   ├── report/                   # 举报系统
│   ├── user/                     # 用户中心、头衔、统计
│   └── workflow/                 # 流程编排相关服务
├── src/main/resources/
│   ├── application.yml           # 公共配置
│   ├── application-dev.yml       # 开发环境配置
│   ├── application-prod.yml      # 生产环境配置
│   ├── db/migration/             # Flyway 数据库迁移脚本
│   └── pictures/                 # 后端静态资源
└── src/test/                     # 后端测试
```

## 主要页面

前端当前路由包括：

- `/` 首页
- `/assistant` 智能问答
- `/forum` 论坛交流
- `/forum/:postId` 帖子详情
- `/guide` 入学指南
- `/me` 个人中心
- `/admin` 后台管理

## 本地开发环境要求

建议准备以下环境：

- JDK 17
- Maven 3.9+
- Node.js 18+
- MySQL 8
- Redis 6+
- RabbitMQ 3+

按功能启用的可选依赖：

- 邮箱验证码注册：需要可用 SMTP
- 智能问答：需要 Qdrant，启用百炼时还需要百炼 API Key
- 头像和帖子图片上传：启用 OSS 时需要阿里云 OSS 配置
- 文本/图片审核：启用阿里云内容审核时需要对应密钥

## 快速启动

### 1. 初始化数据库

创建数据库，例如：

```sql
CREATE DATABASE college_freshman_helper
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
```

应用启动后会通过 Flyway 自动执行 `src/main/resources/db/migration` 下的迁移脚本。

### 2. 配置开发环境变量

开发环境默认读取 `application.yml + application-dev.yml`，常用变量如下：

| 变量 | 说明 |
|---|---|
| `DB_URL` | MySQL 连接串 |
| `DB_USERNAME` | MySQL 用户名 |
| `DB_PASSWORD` | MySQL 密码 |
| `REDIS_HOST` | Redis 主机 |
| `REDIS_PORT` | Redis 端口 |
| `REDIS_PASSWORD` | Redis 密码，可空 |
| `RABBITMQ_HOST` | RabbitMQ 主机 |
| `RABBITMQ_PORT` | RabbitMQ 端口 |
| `RABBITMQ_USERNAME` | RabbitMQ 用户名 |
| `RABBITMQ_PASSWORD` | RabbitMQ 密码 |
| `MAIL_HOST` | SMTP 主机 |
| `MAIL_PORT` | SMTP 端口 |
| `MAIL_USERNAME` | 发信邮箱 |
| `MAIL_PASSWORD` | SMTP 授权码，不是网页登录密码 |
| `MAIL_FROM_ADDRESS` | 发件人地址，可选，默认取 `MAIL_USERNAME` |
| `MAIL_SMTP_SSL_ENABLE` | 465 端口通常设为 `true` |
| `MAIL_SMTP_STARTTLS_ENABLE` | 587 端口通常设为 `true` |
| `ALIYUN_TEXT_MODERATION_ENABLED` | 是否启用文本审核 |
| `ALIYUN_IMAGE_MODERATION_ENABLED` | 是否启用图片审核 |
| `ALIYUN_OSS_ENABLED` | 是否启用 OSS |
| `BAILIAN_ENABLED` | 是否启用百炼 |
| `QDRANT_ENABLED` | 是否启用 Qdrant |

如果使用 163 邮箱的 `465` 端口，建议：

```env
MAIL_PORT=465
MAIL_SMTP_SSL_ENABLE=true
MAIL_SMTP_STARTTLS_ENABLE=false
```

### 3. 启动后端

```bash
mvn spring-boot:run
```

后端默认监听：

```text
http://127.0.0.1:8080
```

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端默认监听：

```text
http://127.0.0.1:5173
```

开发环境下，前端通过同源路径访问 `/api`。如果你单独打开 Vite 开发服务器，需要确保本地代理或网关把 `/api` 转发到后端。

## 默认管理员账号

数据库迁移包含开发联调用的超级管理员种子数据。

当前迁移链执行完成后，默认管理员登录邮箱为：

```text
superadmin@admin.local
```

默认密码为：

```text
Admin@123456
```

这组账号仅用于开发联调。上线前必须修改默认密码，必要时直接替换默认管理员账号。

## 核心业务说明

### 认证与注册

- 登录方式已统一为邮箱登录
- 注册需要邮箱验证码
- 注册验证码已实现基础限流：
  - 单邮箱冷却
  - 单邮箱每日上限
  - 单 IP 小时上限
  - 超限后临时封禁

### 论坛与审核

- 支持发帖、回帖、帖子点赞、回复点赞
- 支持帖子图片上传
- 评论和帖子支持审核状态、可见性控制、驳回原因记录
- 举报系统支持后台集中处理

### 头衔机制

- 支持自动头衔
- 支持管理员手动授予头衔
- 管理员头衔优先级高于自动头衔
- 用户行为与统计同步时会触发头衔自动更新

### 知识库与问答

- 支持知识库内容维护
- 支持高价值内容沉淀
- 支持接入向量库与问答服务

## 构建

### 后端打包

```bash
mvn clean package -DskipTests
```

打包完成后，Jar 通常位于：

```text
target/college-freshman-helper-0.0.1-SNAPSHOT.jar
```

### 前端构建

```bash
cd frontend
npm run build
```

构建产物位于：

```text
frontend/dist
```

## 生产部署建议

推荐将前后端分开部署：

1. 后端使用 Jar 方式运行
2. 前端构建为静态文件后交给 Nginx
3. Nginx 将 `/api` 反向代理到 Spring Boot

后端启动示例：

```bash
java -jar target/college-freshman-helper-0.0.1-SNAPSHOT.jar \
  --spring.profiles.active=prod
```

Nginx 配置示例：

```nginx
server {
    listen 80;
    server_name your-domain.com;

    root /path/to/frontend/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

## 上线前检查

至少完成以下动作：

1. 修改默认管理员密码
2. 使用生产库完整跑一遍 Flyway
3. 不再修改历史迁移文件，只新增新的 `V*.sql`
4. 准备生产环境的 MySQL、Redis、RabbitMQ、SMTP 配置
5. 如果启用图片上传，确认 OSS bucket 权限与公网域名
6. 如果启用问答，确认 Qdrant 与百炼配置可用
7. 跑通邮箱注册、登录、发帖、回帖、举报、后台审核、管理员登录全链路

## 数据库迁移规则

项目使用 Flyway 管理数据库结构和种子数据。

需要遵守两条规则：

1. 已经执行过的历史迁移文件不要修改内容
2. 任何数据库变更都新增新的版本脚本，例如 `V12__xxx.sql`

否则生产环境容易出现 checksum mismatch，导致应用无法启动。

## 常用命令

```bash
# 后端编译
mvn -q -DskipTests compile

# 后端启动
mvn spring-boot:run

# 前端安装依赖
cd frontend && npm install

# 前端开发
cd frontend && npm run dev

# 前端构建
cd frontend && npm run build
```

## 说明

- 本项目当前根目录 README 为交付说明，不是接口文档
- 如果要继续对外协作，建议补一份 API 文档和一份生产环境变量模板
- 如果要上线公网，建议补充 HTTPS、日志采集、告警、备份与恢复方案
