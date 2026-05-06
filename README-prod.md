# 生产部署与运维说明

本文档只覆盖生产环境部署、配置、发布、运维与排障，不重复介绍项目功能与本地开发流程。

## 1. 部署架构

建议采用前后端分离部署：

- 前端：`frontend/dist` 由 Nginx 托管
- 后端：Spring Boot Jar 独立运行
- 反向代理：Nginx 将 `/api` 转发到后端
- 数据层：
  - MySQL
  - Redis
  - RabbitMQ
- 可选能力：
  - SMTP 邮件服务
  - 阿里云 OSS
  - 阿里云内容审核
  - 阿里云百炼
  - Qdrant

推荐网络拓扑：

```text
Browser
  -> Nginx :80/:443
    -> /           -> frontend/dist
    -> /api        -> Spring Boot :8080
Spring Boot
  -> MySQL
  -> Redis
  -> RabbitMQ
  -> SMTP
  -> OSS / 百炼 / Qdrant / 审核服务
```

## 2. 服务器准备

建议最低配置：

- 2 vCPU
- 4 GB RAM
- 40 GB SSD
- Linux x86_64 / arm64
- JDK 17
- Nginx

如果要启用知识库向量检索，Qdrant 建议单独部署，不要和 Web 进程混在同一资源极小的实例上。

## 3. 生产环境变量

后端生产配置来自 `application.yml + application-prod.yml`，启动时需指定：

```bash
--spring.profiles.active=prod
```

### 3.1 必填环境变量

#### MySQL

```env
DB_URL=jdbc:mysql://127.0.0.1:3306/college_freshman_helper?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
DB_USERNAME=***
DB_PASSWORD=***
```

#### Redis

```env
REDIS_HOST=127.0.0.1
REDIS_PORT=6379
REDIS_PASSWORD=
REDIS_DB=0
```

#### RabbitMQ

```env
RABBITMQ_HOST=127.0.0.1
RABBITMQ_PORT=5672
RABBITMQ_USERNAME=***
RABBITMQ_PASSWORD=***
RABBITMQ_VHOST=/
```

### 3.2 邮箱注册必填

```env
MAIL_HOST=smtp.163.com
MAIL_PORT=465
MAIL_USERNAME=***
MAIL_PASSWORD=***
MAIL_FROM_ADDRESS=***
MAIL_SMTP_AUTH=true
MAIL_SMTP_SSL_ENABLE=true
MAIL_SMTP_STARTTLS_ENABLE=false
MAIL_SMTP_CONNECTION_TIMEOUT=5000
MAIL_SMTP_TIMEOUT=5000
MAIL_SMTP_WRITE_TIMEOUT=5000
```

说明：

- `MAIL_PASSWORD` 必须是 SMTP 授权码，不是网页登录密码
- 163 邮箱如果走 `465`，应使用 `SSL=true`、`STARTTLS=false`
- 如果改用 `587`，则通常是 `SSL=false`、`STARTTLS=true`

### 3.3 内容审核

```env
ALIYUN_TEXT_MODERATION_ENABLED=true
ALIYUN_ACCESS_KEY_ID=***
ALIYUN_ACCESS_KEY_SECRET=***
ALIYUN_TEXT_MODERATION_ENDPOINT=green-cip.cn-shanghai.aliyuncs.com
ALIYUN_TEXT_MODERATION_SERVICE=comment_detection
ALIYUN_TEXT_MODERATION_TIMEOUT=3000
ALIYUN_TEXT_MODERATION_FALLBACK_REVIEW=true

ALIYUN_IMAGE_MODERATION_ENABLED=true
ALIYUN_IMAGE_MODERATION_ACCESS_KEY_ID=***
ALIYUN_IMAGE_MODERATION_ACCESS_KEY_SECRET=***
ALIYUN_IMAGE_MODERATION_ENDPOINT=green-cip.cn-shanghai.aliyuncs.com
ALIYUN_IMAGE_MODERATION_SERVICE=baselineCheck
ALIYUN_IMAGE_MODERATION_TIMEOUT=5000
ALIYUN_IMAGE_MODERATION_FALLBACK_REVIEW=true
```

### 3.4 OSS 图片存储

```env
ALIYUN_OSS_ENABLED=true
ALIYUN_OSS_ENDPOINT=oss-cn-beijing.aliyuncs.com
ALIYUN_OSS_ACCESS_KEY_ID=***
ALIYUN_OSS_ACCESS_KEY_SECRET=***
ALIYUN_OSS_BUCKET_NAME=***
ALIYUN_OSS_REGION_ID=cn-beijing
ALIYUN_OSS_PUBLIC_URL_BASE=https://your-cdn-or-oss-domain
```

可选图片限制：

```env
ALIYUN_OSS_AVATAR_MAX_SIZE_BYTES=2097152
ALIYUN_OSS_POST_IMAGE_MAX_SIZE_BYTES=5242880
ALIYUN_OSS_POST_IMAGE_MAX_COUNT_PER_POST=6
ALIYUN_OSS_POST_IMAGE_DAILY_LIMIT=30
ALIYUN_OSS_POST_IMAGE_RATE_LIMIT_COUNT=6
ALIYUN_OSS_POST_IMAGE_RATE_LIMIT_WINDOW_SECONDS=60
ALIYUN_OSS_POST_IMAGE_TEMP_EXPIRE_HOURS=24
ALIYUN_OSS_POST_IMAGE_CLEANUP_CRON=0 0 * * * ?
```

### 3.5 智能问答

```env
BAILIAN_ENABLED=true
BAILIAN_API_KEY=***
BAILIAN_LLM_MODEL=qwen-plus
BAILIAN_EMBEDDING_MODEL=text-embedding-v4

QDRANT_ENABLED=true
QDRANT_BASE_URL=http://127.0.0.1:6333
QDRANT_API_KEY=
QDRANT_COLLECTION_NAME=freshman_qa
QDRANT_SEARCH_LIMIT=8
QDRANT_SCORE_THRESHOLD=0.55
```

## 4. 数据库发布规则

项目使用 Flyway 管理数据库。

生产环境必须遵守：

1. 不修改已执行过的历史迁移文件
2. 所有数据库变更只新增新的 `V*.sql`
3. 发布前先在预发布库跑一次完整迁移
4. 上线前备份数据库

当前迁移目录：

```text
src/main/resources/db/migration
```

生产环境已配置：

- `spring.flyway.enabled=true`
- `spring.flyway.baseline-on-migrate=false`

因此如果迁移脚本和库内历史不一致，应用会直接启动失败。

## 5. 构建与发布

### 5.1 后端构建

```bash
mvn clean package -DskipTests
```

产物：

```text
target/college-freshman-helper-0.0.1-SNAPSHOT.jar
```

### 5.2 前端构建

```bash
cd frontend
npm install
npm run build
```

产物：

```text
frontend/dist
```

### 5.3 发布顺序

建议顺序：

1. 备份数据库
2. 发布新 Jar
3. 启动新后端实例
4. 确认 Flyway 成功
5. 再切换前端静态文件
6. 做冒烟测试

如果数据库迁移有不兼容变更，不建议先发前端。

## 6. 后端运行方式

### 6.1 直接运行

```bash
java -jar target/college-freshman-helper-0.0.1-SNAPSHOT.jar \
  --spring.profiles.active=prod
```

### 6.2 systemd 示例

`/etc/systemd/system/college-freshman-helper.service`

```ini
[Unit]
Description=College Freshman Helper Backend
After=network.target

[Service]
Type=simple
User=www
WorkingDirectory=/opt/college-freshman-helper
Environment=SPRING_PROFILES_ACTIVE=prod
Environment=DB_URL=jdbc:mysql://127.0.0.1:3306/college_freshman_helper?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
Environment=DB_USERNAME=***
Environment=DB_PASSWORD=***
Environment=REDIS_HOST=127.0.0.1
Environment=REDIS_PORT=6379
Environment=RABBITMQ_HOST=127.0.0.1
Environment=RABBITMQ_PORT=5672
ExecStart=/usr/bin/java -jar /opt/college-freshman-helper/college-freshman-helper-0.0.1-SNAPSHOT.jar
SuccessExitStatus=143
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
```

启用与启动：

```bash
sudo systemctl daemon-reload
sudo systemctl enable college-freshman-helper
sudo systemctl start college-freshman-helper
sudo systemctl status college-freshman-helper
```

查看日志：

```bash
journalctl -u college-freshman-helper -f
```

## 7. Nginx 配置示例

```nginx
server {
    listen 80;
    server_name your-domain.com;

    root /srv/college-freshman-helper/frontend/dist;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_read_timeout 300s;
    }
}
```

如果启用 HTTPS，再补证书与 `443 ssl` 配置即可。

## 8. 上线前检查清单

### 8.1 安全

- 修改默认管理员密码
- 清理开发环境默认账号
- 检查 CORS、反向代理、HTTPS
- 所有密钥仅通过环境变量注入
- 不在仓库内保留生产密钥

### 8.2 数据

- MySQL 备份
- `flyway_schema_history` 无失败记录
- 历史迁移 checksum 一致
- 确认管理员邮箱已补齐，可正常登录

### 8.3 业务链路

至少验证以下流程：

- 邮箱验证码发送
- 注册
- 邮箱登录
- 发帖
- 上传帖子图片
- 回帖
- 举报
- 后台帖子审核
- 后台评论审核
- 后台举报处理
- 头衔发放
- 智能问答

### 8.4 外部服务

- SMTP 可连通
- Redis 可写
- RabbitMQ 可连通
- OSS 可上传和读取
- Qdrant 可搜索
- 内容审核服务可调用

## 9. 运行中运维关注点

### 9.1 健康检查

应用已暴露 actuator：

- `/actuator/health`
- `/actuator/info`

建议外部探活只检查 `health`。

### 9.2 日志

生产环境当前日志级别为：

- `root=info`
- `com.example.collegefreshmanhelper=info`

不要在生产环境长期打开 debug。

### 9.3 定时与异步任务

需要关注：

- 帖子临时图片清理
- 点赞计数刷盘
- 候选问题扫描和知识草稿生成

这些能力依赖 Redis、RabbitMQ、OSS 或外部服务时，异常通常会先出现在应用日志中。

## 10. 常见故障排查

### 10.1 Flyway 启动失败

现象：

- 应用启动时报 `Validate failed`
- `checksum mismatch`

处理：

1. 确认没有改历史 `V*.sql`
2. 检查当前运行 Jar 与数据库是否匹配
3. 检查 `flyway_schema_history` 是否有 failed 记录
4. 不要直接修改历史迁移内容来“修复”

### 10.2 邮箱验证码发送失败

优先检查：

- SMTP 主机、端口、SSL/STARTTLS 组合是否正确
- `MAIL_PASSWORD` 是否为授权码
- 服务器是否能连到 SMTP
- `MAIL_FROM_ADDRESS` 是否有效

### 10.3 前端接口 401

优先检查：

- 是否已登录
- 请求头是否带 `Authorization`
- Token 是否为 `Bearer <token>`
- 后端会话是否失效

### 10.4 图片上传失败

优先检查：

- OSS 配置是否完整
- Bucket 权限
- 公网访问域名
- 单图大小是否超限
- 每帖图片数量是否超限

## 11. 备份与恢复建议

最低要求：

- MySQL 每日备份
- OSS 数据保留策略
- Qdrant 定期备份

建议在正式上线前至少做一次恢复演练，确认：

- 数据库可恢复
- 后端可用
- 前台登录和后台登录可正常工作

## 12. 不建议的做法

- 不要直接修改生产数据库结构而不补 Flyway 脚本
- 不要把生产密钥写回 `application-prod.yml`
- 不要用开发环境默认管理员密码上线
- 不要在公网直接暴露 8080
- 不要把前端和后端部署在不同域而不处理好鉴权与代理策略
