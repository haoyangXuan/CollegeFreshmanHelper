# API 文档

本文档基于当前后端控制器源码整理，范围只包含：

- 认证接口
- 论坛接口
- 后台管理接口

不包含完整返回字段逐项枚举，也不替代 Swagger。

## 1. 通用约定

### 1.1 Base URL

生产环境通常通过 Nginx 暴露，示例：

```text
https://your-domain.com
```

接口前缀统一为：

```text
/api
```

### 1.2 认证方式

需要登录的接口使用请求头：

```http
Authorization: Bearer <token>
```

对应配置：

- token 名：`Authorization`
- token 前缀：`Bearer`

### 1.3 统一响应格式

成功响应：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

失败响应示例：

```json
{
  "code": 400,
  "message": "错误信息",
  "data": null
}
```

### 1.4 分页参数

通用分页查询默认参数：

- `pageNum=1`
- `pageSize=10`

分页响应通常为：

```json
{
  "pageNum": 1,
  "pageSize": 10,
  "total": 100,
  "records": []
}
```

### 1.5 角色说明

系统内角色映射：

- `user`：所有登录用户
- `freshman`：`role = 1`
- `senior`：`role = 2`
- `admin`：`role = 8 或 9`
- `super-admin`：`role = 9`

后台接口一般要求：

- 管理后台：`admin`
- 创建管理员、调整管理员状态：`super-admin`

---

## 2. 认证接口

### 2.1 发送注册邮箱验证码

- 方法：`POST`
- 路径：`/api/auth/register/code`
- 鉴权：否

请求体：

```json
{
  "email": "user@example.com"
}
```

说明：

- 邮箱格式必须合法
- 接口本身有 IP 级限流
- 业务层还有邮箱冷却、邮箱日上限、IP 小时上限、超限封禁

### 2.2 注册

- 方法：`POST`
- 路径：`/api/auth/register`
- 鉴权：否

请求体：

```json
{
  "email": "user@example.com",
  "emailCode": "123456",
  "password": "Password123",
  "nickname": "张三",
  "role": 1,
  "admissionYear": 2026
}
```

字段说明：

- `role`：注册身份，前端当前使用身份选择
- `admissionYear`：入学年份

### 2.3 登录

- 方法：`POST`
- 路径：`/api/auth/login`
- 鉴权：否

请求体：

```json
{
  "email": "user@example.com",
  "password": "Password123"
}
```

兼容字段：

```json
{
  "username": "legacy-login",
  "password": "Password123"
}
```

说明：

- 当前正式口径是邮箱登录
- `username` 仅保留给旧客户端兼容，不建议新接入继续使用

### 2.4 获取当前登录用户

- 方法：`GET`
- 路径：`/api/auth/me`
- 鉴权：是

### 2.5 退出登录

- 方法：`POST`
- 路径：`/api/auth/logout`
- 鉴权：是

---

## 3. 论坛接口

### 3.1 帖子

#### 3.1.1 发布帖子

- 方法：`POST`
- 路径：`/api/posts`
- 鉴权：是

请求体：

```json
{
  "title": "报到当天行李太多怎么办？",
  "content": "如果一个人带两个箱子，是否有校内帮助渠道？",
  "imageUploadIds": [1001, 1002],
  "imageUrls": [],
  "tags": "报到,行李"
}
```

说明：

- `imageUploadIds` 最多 6 个
- 接口有用户级发帖限流

#### 3.1.2 删除自己的帖子

- 方法：`DELETE`
- 路径：`/api/posts/{postId}`
- 鉴权：是

#### 3.1.3 获取帖子详情

- 方法：`GET`
- 路径：`/api/posts/{postId}`
- 鉴权：否

查询参数：

- `incrementView`：是否增加浏览量，默认 `true`

#### 3.1.4 分页查询帖子

- 方法：`GET`
- 路径：`/api/posts/page`
- 鉴权：否

查询参数：

- `pageNum`
- `pageSize`
- `sortType`：默认 `latest`
- `tag`：可选

#### 3.1.5 点赞帖子

- 方法：`POST`
- 路径：`/api/posts/{postId}/like`
- 鉴权：是

#### 3.1.6 取消点赞帖子

- 方法：`DELETE`
- 路径：`/api/posts/{postId}/like`
- 鉴权：是

### 3.2 评论 / 回复

#### 3.2.1 发表评论

- 方法：`POST`
- 路径：`/api/posts/{postId}/replies`
- 鉴权：是

请求体：

```json
{
  "parentId": 0,
  "replyToReplyId": null,
  "replyToUserId": null,
  "content": "可以提前联系学院志愿者。",
  "imageUrl": ""
}
```

说明：

- 顶层评论可不传 `parentId`
- 回复评论时可带 `replyToReplyId`
- 接口有用户级回复限流

#### 3.2.2 删除自己的评论

- 方法：`DELETE`
- 路径：`/api/posts/{postId}/replies/{replyId}`
- 鉴权：是

#### 3.2.3 获取帖子评论树

- 方法：`GET`
- 路径：`/api/posts/{postId}/replies`
- 鉴权：否

#### 3.2.4 点赞评论

- 方法：`POST`
- 路径：`/api/posts/{postId}/replies/{replyId}/like`
- 鉴权：是

#### 3.2.5 取消点赞评论

- 方法：`DELETE`
- 路径：`/api/posts/{postId}/replies/{replyId}/like`
- 鉴权：是

### 3.3 帖子图片上传

#### 3.3.1 上传临时图片

- 方法：`POST`
- 路径：`/api/posts/images/temp`
- 鉴权：是
- Content-Type：`multipart/form-data`

表单字段：

- `image`：图片文件

说明：

- 用户级频控：60 秒最多 6 次
- 业务层还有单图大小、单帖张数、日限额等限制

#### 3.3.2 删除临时图片

- 方法：`DELETE`
- 路径：`/api/posts/images/temp/{uploadId}`
- 鉴权：是

### 3.4 举报

#### 3.4.1 提交举报

- 方法：`POST`
- 路径：`/api/reports`
- 鉴权：是

请求体：

```json
{
  "targetType": 2,
  "targetId": 123456789,
  "reasonType": 1,
  "reasonDetail": "补充说明"
}
```

字段说明：

- `targetType`：`2` 帖子，`3` 评论
- `reasonType`：`1 ~ 6`
- `reasonDetail`：可选，最大 255 字符

---

## 4. 后台管理接口

以下接口默认都要求管理员权限。

### 4.1 用户管理

#### 4.1.1 分页查询用户

- 方法：`GET`
- 路径：`/api/admin/users/page`
- 鉴权：`admin`

查询参数：

- `pageNum`
- `pageSize`
- `keyword`
- `role`
- `status`

#### 4.1.2 查询用户详情

- 方法：`GET`
- 路径：`/api/admin/users/{userId}`
- 鉴权：`admin`

#### 4.1.3 创建管理员

- 方法：`POST`
- 路径：`/api/admin/users/admins`
- 鉴权：`super-admin`

请求体：

```json
{
  "email": "admin@example.com",
  "password": "Admin123456",
  "nickname": "新管理员"
}
```

#### 4.1.4 更新管理员状态

- 方法：`POST`
- 路径：`/api/admin/users/{userId}/status`
- 鉴权：`super-admin`

查询参数：

- `status`

#### 4.1.5 封禁用户

- 方法：`POST`
- 路径：`/api/admin/users/{userId}/ban`
- 鉴权：`admin`

请求体：

```json
{
  "reason": "违规发言",
  "banExpireAt": "2026-05-10T18:00:00"
}
```

#### 4.1.6 解封用户

- 方法：`POST`
- 路径：`/api/admin/users/{userId}/unban`
- 鉴权：`admin`

### 4.2 帖子管理

#### 4.2.1 分页查询帖子

- 方法：`GET`
- 路径：`/api/admin/posts/page`
- 鉴权：`admin`

查询参数：

- `pageNum`
- `pageSize`
- `keyword`
- `status`
- `visibility`
- `userId`

#### 4.2.2 更新帖子可见性

- 方法：`POST`
- 路径：`/api/admin/posts/{postId}/visibility`
- 鉴权：`admin`

请求体：

```json
{
  "visible": false,
  "reason": "隐藏原因"
}
```

#### 4.2.3 删除帖子

- 方法：`POST`
- 路径：`/api/admin/posts/{postId}/delete`
- 鉴权：`admin`

请求体：

```json
{
  "reason": "删除原因"
}
```

请求体可为空。

#### 4.2.4 通过帖子审核

- 方法：`POST`
- 路径：`/api/admin/posts/{postId}/approve`
- 鉴权：`admin`

#### 4.2.5 驳回帖子

- 方法：`POST`
- 路径：`/api/admin/posts/{postId}/reject`
- 鉴权：`admin`

请求体：

```json
{
  "reason": "驳回原因"
}
```

### 4.3 评论管理

#### 4.3.1 分页查询评论

- 方法：`GET`
- 路径：`/api/admin/replies/page`
- 鉴权：`admin`

查询参数：

- `pageNum`
- `pageSize`
- `keyword`
- `postId`
- `status`
- `visibility`
- `userId`

#### 4.3.2 更新评论可见性

- 方法：`POST`
- 路径：`/api/admin/replies/{replyId}/visibility`
- 鉴权：`admin`

请求体：

```json
{
  "visible": false,
  "reason": "隐藏原因"
}
```

#### 4.3.3 通过评论审核

- 方法：`POST`
- 路径：`/api/admin/replies/{replyId}/approve`
- 鉴权：`admin`

#### 4.3.4 驳回评论

- 方法：`POST`
- 路径：`/api/admin/replies/{replyId}/reject`
- 鉴权：`admin`

请求体：

```json
{
  "reason": "驳回原因"
}
```

说明：

- 当前业务只允许驳回“待审核”的评论

#### 4.3.5 删除评论

- 方法：`POST`
- 路径：`/api/admin/replies/{replyId}/delete`
- 鉴权：`admin`

请求体：

```json
{
  "reason": "删除原因"
}
```

请求体可为空。

### 4.4 举报处理

#### 4.4.1 分页查询举报

- 方法：`GET`
- 路径：`/api/admin/reports/page`
- 鉴权：`admin`

查询参数：

- `pageNum`
- `pageSize`
- `keyword`
- `status`
- `targetType`
- `reasonType`

#### 4.4.2 处理举报

- 方法：`POST`
- 路径：`/api/admin/reports/{reportId}/resolve`
- 鉴权：`admin`

请求体：

```json
{
  "action": 2,
  "remark": "举报属实，已删除内容"
}
```

字段说明：

- `action`：`1` 关闭举报但不处置内容，`2` 对内容执行治理动作

#### 4.4.3 驳回举报

- 方法：`POST`
- 路径：`/api/admin/reports/{reportId}/dismiss`
- 鉴权：`admin`

请求体：

```json
{
  "remark": "驳回原因"
}
```

### 4.5 头衔管理

#### 4.5.1 查询启用中的头衔列表

- 方法：`GET`
- 路径：`/api/admin/titles`
- 鉴权：`admin`

#### 4.5.2 分页查询用户头衔发放记录

- 方法：`GET`
- 路径：`/api/admin/titles/grants/page`
- 鉴权：`admin`

查询参数：

- `pageNum`
- `pageSize`
- `userId`

#### 4.5.3 发放头衔

- 方法：`POST`
- 路径：`/api/admin/titles/grant`
- 鉴权：`admin`

请求体：

```json
{
  "email": "user@example.com",
  "titleId": 2000000000000000005,
  "remark": "运营活动奖励",
  "expiredAt": "2026-12-31T23:59:59"
}
```

说明：

- 当前按邮箱定位目标用户

#### 4.5.4 撤销头衔

- 方法：`POST`
- 路径：`/api/admin/titles/grants/{userTitleId}/revoke`
- 鉴权：`admin`

请求体：

```json
{
  "reason": "撤销原因"
}
```

请求体可为空。

### 4.6 知识库运营

#### 4.6.1 分页查询知识库内容

- 方法：`GET`
- 路径：`/api/admin/knowledge/page`
- 鉴权：`admin`

查询参数：

- `pageNum`
- `pageSize`
- `keyword`
- `status`
- `category`

#### 4.6.2 新建知识

- 方法：`POST`
- 路径：`/api/admin/knowledge`
- 鉴权：`admin`

请求体：

```json
{
  "questionText": "军训需要自己买鞋垫吗？",
  "answerText": "视学院要求而定，建议以辅导员通知为准。",
  "category": "入学准备",
  "collectionName": "freshman_qa",
  "embeddingModel": "text-embedding-v4",
  "llmModel": "qwen-plus",
  "rewardPoints": 0
}
```

#### 4.6.3 更新知识状态

- 方法：`POST`
- 路径：`/api/admin/knowledge/{knowledgeId}/status`
- 鉴权：`admin`

请求体：

```json
{
  "status": 1,
  "reason": "状态变更说明"
}
```

### 4.7 问题审核 / 候选知识

#### 4.7.1 分页查询候选问题

- 方法：`GET`
- 路径：`/api/admin/knowledge/candidates/page`
- 鉴权：`admin`

查询参数：

- `pageNum`
- `pageSize`
- `keyword`
- `status`
- `sourceType`

#### 4.7.2 扫描生成候选问题

- 方法：`POST`
- 路径：`/api/admin/knowledge/candidates/scan`
- 鉴权：`admin`

#### 4.7.3 生成知识草稿

- 方法：`POST`
- 路径：`/api/admin/knowledge/candidates/{candidateId}/generate-draft`
- 鉴权：`admin`

#### 4.7.4 保存草稿

- 方法：`PUT`
- 路径：`/api/admin/knowledge/candidates/{candidateId}/draft`
- 鉴权：`admin`

请求体：

```json
{
  "questionText": "问题内容",
  "answerText": "答案内容",
  "category": "分类",
  "contextText": "补充上下文"
}
```

#### 4.7.5 审核通过候选问题

- 方法：`POST`
- 路径：`/api/admin/knowledge/candidates/{candidateId}/approve`
- 鉴权：`admin`

#### 4.7.6 驳回候选问题

- 方法：`POST`
- 路径：`/api/admin/knowledge/candidates/{candidateId}/reject`
- 鉴权：`admin`

请求体：

```json
{
  "reason": "驳回原因"
}
```

### 4.8 操作日志

#### 4.8.1 分页查询操作日志

- 方法：`GET`
- 路径：`/api/admin/logs/page`
- 鉴权：`admin`

查询参数：

- `pageNum`
- `pageSize`
- `adminUserId`
- `targetType`
- `operationType`

---

## 5. 个人中心补充接口

虽然不在“认证 / 论坛 / 后台”三大类中，但前端当前实际依赖较多，这里顺手列出。

### 5.1 我的概览

- `GET /api/users/me/summary`

### 5.2 我的帖子

- `GET /api/users/me/posts`

### 5.3 我的评论

- `GET /api/users/me/replies`

### 5.4 我的获赞统计

- `GET /api/users/me/likes`

### 5.5 我的获赞明细

- `GET /api/users/me/likes/details`

### 5.6 我点赞过的内容

- `GET /api/users/me/liked-items`

### 5.7 修改个人资料

- `PUT /api/users/me/profile`

请求体：

```json
{
  "nickname": "新昵称",
  "gender": 0,
  "admissionYear": 2026,
  "collegeName": "土木工程学院",
  "majorName": "计算机科学与技术",
  "bio": "个人简介"
}
```

### 5.8 直接更新头像地址

- `PUT /api/users/me/avatar`

请求体：

```json
{
  "avatarUrl": "https://example.com/avatar.png"
}
```

### 5.9 上传头像文件

- `POST /api/users/me/avatar`
- Content-Type：`multipart/form-data`

表单字段：

- `avatar`

---

## 6. 智能问答接口

### 6.1 流式问答

- 方法：`POST`
- 路径：`/api/assistant/stream-ask`
- 鉴权：否
- 响应类型：`application/x-ndjson`

请求体：

```json
{
  "question": "宿舍几点熄灯？",
  "category": "宿舍生活",
  "sessionId": "session-001"
}
```

说明：

- 返回为 NDJSON 流，不是一次性 JSON
- 前端需要按行消费

---

## 7. 公开用户接口

### 7.1 根据 ID 查询公开用户信息

- `GET /api/users/{id}`

### 7.2 分页查询用户

- `GET /api/users/page`

---

## 8. 接口变更说明

当前已知的重要接口口径：

1. 登录已经切换为邮箱登录
2. 注册要求邮箱验证码
3. 管理后台中“按账号查人”的能力已统一改为按邮箱
4. 评论驳回当前只允许对待审核评论执行

如果后续继续扩展接口，建议同步维护本文档，至少更新：

- 路径
- 请求体字段
- 鉴权要求
- 是否分页
- 是否流式返回
