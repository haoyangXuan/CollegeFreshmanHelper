# 部署问题排查记录

本文档整理了当前项目在腾讯云 Ubuntu 服务器上使用 Docker 部署时遇到的主要问题、现象、原因和处理方案，便于后续复用。

## 当前部署方式

当前项目采用以下部署结构：

- `frontend`：Vue 前端，构建后由 Nginx 容器提供静态资源
- `backend`：Spring Boot 后端容器
- `mysql`：MySQL 8
- `redis`：Redis 7
- `qdrant`：Qdrant 向量检索
- `qdrant-init`：初始化 Qdrant collection 的一次性容器

相关文件：

- [docker-compose.yml](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/docker-compose.yml)
- [Dockerfile](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/Dockerfile)
- [frontend/Dockerfile](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/frontend/Dockerfile)
- [frontend/nginx.conf](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/frontend/nginx.conf)
- [.env.example](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/.env.example)

## 问题 1：服务器无法安装 `docker-compose-plugin`

### 现象

执行：

```bash
sudo apt install -y docker.io docker-compose-plugin
```

报错：

```text
E: Unable to locate package docker-compose-plugin
```

### 原因

腾讯云镜像源中的 Ubuntu 22.04 环境没有提供 `docker-compose-plugin` 包，但提供了独立版 `docker-compose`。

### 解决方案

改为安装：

```bash
sudo apt install -y docker.io docker-compose
sudo systemctl enable docker
sudo systemctl start docker
```

之后使用命令：

```bash
sudo docker-compose up -d --build
```

而不是：

```bash
sudo docker compose up -d --build
```

## 问题 2：拉取 Docker 镜像超时

### 现象

执行 `sudo docker-compose up -d --build` 时，拉取 `mysql:8.0` 失败，出现 `i/o timeout`。

### 原因

服务器直连 Docker Hub 超时。

### 解决方案

配置 Docker 镜像加速：

```bash
sudo mkdir -p /etc/docker
sudo tee /etc/docker/daemon.json > /dev/null <<'EOF'
{
  "registry-mirrors": [
    "https://mirror.ccs.tencentyun.com",
    "https://6c3kptqz.mirror.aliyuncs.com"
  ]
}
EOF
```

然后重启 Docker：

```bash
sudo systemctl daemon-reload
sudo systemctl restart docker
```

## 问题 3：`qdrant-init` 一直运行，后端不启动

### 现象

`docker-compose ps` 显示：

```text
qdrant-init   Up
backend       未启动
frontend      未启动
```

查看 `qdrant-init` 日志，出现：

```text
curl: (22) The requested URL returned error: 401
```

### 原因

Qdrant 开启了 API Key，但 `qdrant-init` 初始化 collection 时未正确通过认证，导致初始化容器一直卡住。由于 `backend` 依赖 `qdrant-init` 成功退出，所以后端和前端都无法继续启动。

### 解决方案

在 `.env` 中显式设置固定的 `QDRANT_API_KEY`，并保证：

- `qdrant` 容器启动时使用同一组 `QDRANT_API_KEY`
- `qdrant-init` 容器访问 Qdrant 时也使用同一组 `QDRANT_API_KEY`

之后重新启动相关容器。

当前 `docker-compose.yml` 已经包含 `qdrant-init` 自动创建 `freshman_qa` collection 的逻辑。

## 问题 4：后端连接 MySQL 失败，`useSSL=false}` 多了一个 `}`

### 现象

后端日志报错：

```text
The connection property 'useSSL' acceptable values are: 'TRUE', 'FALSE', 'YES' or 'NO'. The value 'false}' is not acceptable.
```

### 原因

`docker-compose.yml` 中 `DB_URL` 使用了嵌套默认值写法，老版本 `docker-compose 1.29.2` 对这类变量展开兼容不好，导致最终传入容器的 JDBC URL 尾部多出一个 `}`。

### 解决方案

将 `docker-compose.yml` 中 `backend.environment` 里的数据库配置改为直接读取 `.env`：

```yaml
DB_URL: ${DB_URL}
DB_USERNAME: ${DB_USERNAME}
DB_PASSWORD: ${DB_PASSWORD}
```

并在 `.env` 中显式写：

```env
DB_URL=jdbc:mysql://mysql:3306/college_freshman_helper?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false
DB_USERNAME=root
DB_PASSWORD=<填写实际数据库密码>
```

注意：

- 容器内连接 MySQL 必须使用 `mysql:3306`
- 不能写成 `127.0.0.1:3306`

## 问题 5：`docker-compose` 报 `KeyError: 'ContainerConfig'`

### 现象

执行：

```bash
sudo docker-compose up -d --force-recreate backend frontend
```

报错：

```text
KeyError: 'ContainerConfig'
```

### 原因

这是旧版 `docker-compose 1.29.2` 在重建已有容器时的兼容性问题，不是项目配置本身错误。

### 解决方案

不要在出错状态下直接反复 `--force-recreate`，而是先完整清理容器，再重新启动：

```bash
sudo docker-compose down
sudo docker-compose up -d --build
```

如有必要，再手动删除残留容器。

## 问题 6：后端启动失败，缺少 `JavaMailSender`

### 现象

后端日志报错：

```text
No qualifying bean of type 'org.springframework.mail.javamail.JavaMailSender' available
```

### 原因

生产配置文件 [application-prod.yml](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/application-prod.yml) 中原本没有 `spring.mail` 配置块。虽然 `.env` 中存在 `MAIL_HOST`、`MAIL_PORT`、`MAIL_USERNAME`、`MAIL_PASSWORD` 等环境变量，但 Spring Boot 不会自动创建 `JavaMailSender`。

### 解决方案

在 [application-prod.yml](/Users/xuan/IdeaProjects/CollegeFreshmanHelper/src/main/resources/application-prod.yml) 中补上：

```yaml
spring:
  mail:
    host: ${MAIL_HOST:smtp.163.com}
    port: ${MAIL_PORT:465}
    username: ${MAIL_USERNAME:}
    password: ${MAIL_PASSWORD:}
    default-encoding: UTF-8
    properties:
      mail:
        smtp:
          auth: ${MAIL_SMTP_AUTH:true}
          ssl:
            enable: ${MAIL_SMTP_SSL_ENABLE:true}
          starttls:
            enable: ${MAIL_SMTP_STARTTLS_ENABLE:false}
          connectiontimeout: ${MAIL_SMTP_CONNECTION_TIMEOUT:5000}
          timeout: ${MAIL_SMTP_TIMEOUT:5000}
          writetimeout: ${MAIL_SMTP_WRITE_TIMEOUT:5000}
```

同时补充：

```yaml
management:
  health:
    mail:
      enabled: ${MANAGEMENT_HEALTH_MAIL_ENABLED:false}
```

修改后需要重新构建后端镜像：

```bash
sudo docker-compose up -d --build backend
```

## 问题 7：`frontend` 显示 `unhealthy`

### 现象

启动时出现：

```text
ERROR: for frontend  Container "..." is unhealthy.
```

### 原因

这通常不是前端静态资源本身有问题，而是：

- `backend` 还没有通过健康检查
- `frontend` 依赖 `backend` 健康状态，因而启动失败

### 解决方案

优先检查后端：

```bash
sudo docker-compose logs --tail=200 backend
curl http://127.0.0.1:8080/actuator/health
```

只有后端先恢复正常后，再处理前端。

## 当前已经完成的改动

当前仓库中已经完成这些部署相关修正：

- 移除了后端的 RabbitMQ 配置和 AMQP 依赖
- 新增 Docker 部署相关文件
- 新增 `.env` 模板
- 为生产环境补充了邮件配置
- 增加了 Qdrant collection 初始化逻辑
- 修正了 Compose 中数据库变量读取方式

## 当前建议的部署顺序

```bash
sudo docker-compose down
sudo docker-compose up -d --build
sudo docker-compose ps
sudo docker-compose logs --tail=200 backend
sudo docker-compose logs --tail=200 frontend
curl http://127.0.0.1:8080/actuator/health
```

如果后端健康，再访问：

```text
http://服务器公网IP
```

## 安全提醒

部署过程中已经在终端和对话中暴露过以下敏感信息：

- 阿里云 Access Key
- 百炼 API Key
- 邮箱 SMTP 授权码

建议上线完成后尽快执行：

1. 重置阿里云 Access Key
2. 重置百炼 API Key
3. 重置邮箱 SMTP 授权码
4. 确保 `.env` 不提交到 Git 仓库
