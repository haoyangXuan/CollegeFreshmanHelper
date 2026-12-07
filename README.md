# 新生入学帮助系统

面向新生的入学指南、论坛交流和智能问答项目。管理员可以审核论坛内容，把有参考价值的帖子和回复整理成知识，供新生提问时查阅。

## 主要功能

- **入学指南与论坛**。浏览入学信息，发帖、回复、点赞和举报。
- **账号与个人中心**。通过邮箱验证码注册，查看个人资料和头衔。
- **智能问答**。按问题检索知识库并生成回答，同时展示命中的知识来源。
- **管理后台**。审核内容、处理举报、管理用户和头衔，维护知识库并查看操作日志。

前端使用 Vue 3、Vite 和 Element Plus，后端使用 Java 17、Spring Boot 3.4 和 MyBatis-Plus。MySQL 存储业务数据，Redis 用于验证码、限流等功能，Flyway 管理数据库迁移。问答使用百炼和 Qdrant。

## 本地启动

准备 JDK 17、Maven、Node.js 20、MySQL 8 和 Redis。在项目根目录执行以下步骤。

1. 在 MySQL 中创建开发数据库。应用启动时，Flyway 会自动初始化表结构和默认管理员。

   ```sql
   CREATE DATABASE IF NOT EXISTS college_freshman_helper
     DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

2. 在启动后端的终端中配置数据库账号，再启动 Spring Boot。

   ```bash
   export DB_URL='jdbc:mysql://127.0.0.1:3306/college_freshman_helper?serverTimezone=Asia/Shanghai'
   export DB_USERNAME='你的数据库用户名'
   export DB_PASSWORD='你的数据库密码'
   mvn spring-boot:run
   ```

   后端默认端口为 `8080`，Redis 默认地址为 `127.0.0.1:6379`。其他配置见 [application-dev.yml](src/main/resources/application-dev.yml)。

3. 另开一个终端，在项目根目录启动前端。

   ```bash
   cd frontend
   npm ci
   npm run dev
   ```

   打开 [本地页面](http://127.0.0.1:5173/)。Vite 会将 `/api` 请求转发到后端。

按需配置外部服务：

| 功能 | 配置 |
| --- | --- |
| 邮箱验证码 | 设置 `MAIL_HOST`、`MAIL_PORT`、`MAIL_USERNAME` 和 `MAIL_PASSWORD` |
| 智能问答 | 设置 `BAILIAN_API_KEY` 和 `QDRANT_BASE_URL`，并在 Qdrant 中创建与配置同名、维度与 Embedding 模型匹配的集合。Qdrant 启用认证时设置 `QDRANT_API_KEY` |
| 云存储与内容审核 | 按需启用阿里云 OSS、文本审核或图片审核 |

## 演示流程

默认开发管理员邮箱为 `superadmin@admin.local`，密码为 `Admin@123456`。公开部署前请更换默认密码。

可在本地演示库中导入 [演示数据](sql/realistic_demo_all_in_one.sql)。该脚本会先清理现有业务数据再导入。

```bash
mysql --default-character-set=utf8mb4 -h 127.0.0.1 -u "$DB_USERNAME" -p < sql/realistic_demo_all_in_one.sql
```

配置好问答服务后，可在「知识库审核」扫描论坛候选、编辑草稿并审核入库。在「智能问答」中提出相关问题并查看来源，再到「知识库运营」下线该条知识。用同一个问题重新提问，检查回答来源里是否还有该知识 ID。

## 代码与文档

| 路径 | 内容 |
| --- | --- |
| [frontend/](frontend/) | 前端页面、组件和 API 封装 |
| [src/main/java/](src/main/java/) | 后端业务代码 |
| [db/migration/](src/main/resources/db/migration/) | Flyway 数据库迁移和种子数据 |
| [API.md](API.md) | 接口说明 |
| [README-prod.md](README-prod.md) | 构建、部署与运维 |
