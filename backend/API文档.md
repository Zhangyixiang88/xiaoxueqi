# 教学资源管理与智能推荐系统 — API 接口文档

> 版本: v1.0 | 基准路径: http://localhost:8080/api

## 统一响应规范

### 成功响应
```json
{
  "code": 200,
  "message": "成功",
  "data": { },
  "timestamp": 1718956800000
}
```

### 分页响应
```json
{
  "code": 200,
  "message": "成功",
  "data": {
    "content": [],
    "totalElements": 100,
    "totalPages": 10,
    "number": 0,
    "size": 10
  }
}
```

### 错误响应
```json
{
  "code": 4001,
  "message": "密码强度不足",
  "data": null,
  "timestamp": 1718956800000
}
```

## 错误码速查
| 错误码 | 说明 | HTTP状态 |
|--------|------|----------|
| 200 | 成功 | 200 |
| 1001 | 用户名已存在 | 400 |
| 1002 | 邮箱已注册 | 400 |
| 2001 | 登录失败 | 401 |
| 2002 | Token已过期 | 401 |
| 2003 | 无权限访问 | 403 |
| 3001 | 资源不存在 | 404 |
| 3002 | 状态不合法 | 400 |
| 3003 | 审核锁冲突 | 409 |
| 4001 | 密码强度不足 | 400 |
| 4002 | 令牌无效 | 400 |
| 4003 | CSRF校验失败 | 400 |
| 4004 | 令牌已被使用 | 400 |
| 4005 | 令牌已过期 | 400 |
| 4290 | 请求过于频繁 | 429 |
| 5001 | 文件上传失败 | 500 |
| 5002 | 文件大小超限 | 400 |
| 5003 | 文件类型不支持 | 400 |
| 6001 | 竞赛不存在 | 404 |
| 6002 | 竞赛状态不合法 | 400 |
| 6003 | 已提交过作品 | 409 |
| 6004 | 超出截止时间 | 400 |
| 6005 | 评分超出范围 | 400 |
| 9001 | 服务器内部错误 | 500 |

---

## 认证模块 `/api/auth`

### 1. 用户注册
```
POST /api/auth/register
```

**Request Body:**
```json
{
  "username": "testuser",
  "password": "Test@1234",
  "nickname": "测试用户",
  "email": "test@example.com",
  "role": "STUDENT"
}
```

**Response:**
```json
{
  "code": 200,
  "message": "成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "userId": 1,
    "username": "testuser",
    "nickname": "测试用户",
    "role": "STUDENT",
    "avatar": null
  }
}
```

### 2. 用户登录
```
POST /api/auth/login
```

**Request Body:**
```json
{
  "username": "admin",
  "password": "admin123"
}
```

**Response:** (同上，含token)

### 3. 获取当前用户
```
GET /api/auth/me
Header: Authorization: Bearer {token}
```

**Response:**
```json
{
  "code": 200,
  "data": {
    "id": 1,
    "username": "admin",
    "nickname": "系统管理员",
    "email": "admin@eduresource.com",
    "role": "ADMIN",
    "avatar": null,
    "enabled": true
  }
}
```

### 4. 忘记密码
```
POST /api/auth/forgot-password
```

**Request Body:**
```json
{ "email": "test@example.com" }
```

**Response:**
```json
{ "code": 200, "message": "已发送重置邮件" }
```

### 5. 验证重置令牌
```
POST /api/auth/validate-reset-token
```

**Request Body:**
```json
{ "token": "...", "csrfToken": "..." }
```

**Response:**
```json
{ "code": 200, "message": "令牌有效" }
```

### 6. 重置密码
```
POST /api/auth/reset-password
```

**Request Body:**
```json
{ "token": "...", "newPassword": "NewTest@123", "csrfToken": "..." }
```

**Response:**
```json
{ "code": 200, "message": "密码重置成功" }
```

---

## 资源模块 `/api/resources`

### 1. 上传资源
```
POST /api/resources/upload
Header: Authorization: Bearer {token}
Content-Type: multipart/form-data
```

**Form Data:**
- `file`: (binary file, max 500MB)
- `title`: "教学微课 - Python基础"
- `description`: "Python编程入门微课视频"
- `categoryId`: 3
- `tagIds`: 1,2
- `majorCategory`: "EDUCATION_TECH"
- `status`: "DRAFT" (or "PENDING_REVIEW")

**Response:** ResourceVO

### 2. 获取资源列表
```
GET /api/resources?status=PUBLISHED&categoryId=3&page=0&size=20
```

**Response:** PageResponse<ResourceVO>

### 3. 获取资源详情
```
GET /api/resources/{id}
```

**Response:** ResourceDetailVO (含 liked, fileUrl, previewUrl, tags)

### 4. 更新资源
```
PUT /api/resources/{id}
Header: Authorization: Bearer {token}
```

**Body:** ResourceUpdateRequest

### 5. 提交审核
```
POST /api/resources/{id}/submit
Header: Authorization: Bearer {token}
```

### 6. 重新提交
```
POST /api/resources/{id}/resubmit
Header: Authorization: Bearer {token}
```

**Body:** ResourceUpdateRequest

### 7. 删除资源（软删除）
```
DELETE /api/resources/{id}
Header: Authorization: Bearer {token}
```

### 8. 下载资源
```
GET /api/resources/{id}/download
```

### 9. 获取预览URL
```
GET /api/resources/{id}/preview
```

**Response:**
```json
{ "previewUrl": "http://localhost:8012/..." }
```

### 10. 我的资源
```
GET /api/resources/my?page=0&size=20
Header: Authorization: Bearer {token}
```

---

## 作品模块 `/api/works`

### 1. 创建作品
```
POST /api/works/create
Header: Authorization: Bearer {token}
Content-Type: multipart/form-data
```

**Form Data:** files[], title, description, categoryId, workType, tagIds, status

### 2. 获取作品列表
```
GET /api/works?status=PUBLISHED&categoryId=3&workType=VIDEO&page=0&size=20
```

### 3. 获取作品详情
```
GET /api/works/{id}
```

### 4. 更新作品
```
PUT /api/works/{id}
```

### 5. 提交审核
```
POST /api/works/{id}/submit
```

### 6. 重新提交
```
POST /api/works/{id}/resubmit
```

### 7. 删除作品
```
DELETE /api/works/{id}
```

### 8. 热门作品
```
GET /api/works/top?limit=10
```

### 9. 我的作品
```
GET /api/works/my?page=0&size=20
```

---

## 评论模块 `/api/comments`

### 1. 发表评论
```
POST /api/comments/create
Header: Authorization: Bearer {token}
```

**Request Body:**
```json
{
  "content": "很有用的资源",
  "targetType": "RESOURCE",
  "targetId": 1,
  "parentId": null
}
```

### 2. 获取评论列表
```
GET /api/comments/list?targetType=RESOURCE&targetId=1&page=0&size=20
```

### 3. 获取回复
```
GET /api/comments/replies/{parentId}?page=0&size=20
```

### 4. 删除评论
```
DELETE /api/comments/{id}
Header: Authorization: Bearer {token}
```

---

## 点赞模块 `/api/likes`

### 1. 切换点赞
```
POST /api/likes/toggle
Header: Authorization: Bearer {token}
```

**Request Body:**
```json
{ "targetType": "RESOURCE", "targetId": 1 }
```

**Response:**
```json
{ "liked": true, "likeCount": 5 }
```

### 2. 查询点赞状态
```
GET /api/likes/status?targetType=RESOURCE&targetId=1
```

### 3. 查询点赞数
```
GET /api/likes/count?targetType=RESOURCE&targetId=1
```

---

## 浏览模块 `/api/views`

### 1. 记录浏览
```
POST /api/views/record
```

**Request Body:**
```json
{ "targetType": "RESOURCE", "targetId": 1 }
```

### 2. 查询浏览数
```
GET /api/views/count?targetType=RESOURCE&targetId=1
```

### 3. 热门浏览
```
GET /api/views/top?targetType=RESOURCE&limit=10
```

---

## 搜索模块 `/api/search`

### 1. 全文搜索
```
GET /api/search?keyword=Python&categoryId=3&tagId=1&fileType=mp4&page=0&size=20
```

---

## 分类与标签 `/api/categories` `/api/tags`

### 获取分类树
```
GET /api/categories
```

### 获取标签
```
GET /api/tags?majorCategory=EDUCATION_TECH
```

---

## 用户模块 `/api/user`

### 更新昵称
```
PUT /api/user/profile/nickname
```

**Request Body:**
```json
{ "nickname": "新昵称" }
```

### 更新头像
```
PUT /api/user/profile/avatar
```

**Request Body:**
```json
{ "avatar": "/static/avatars/xxx.jpg" }
```

### 获取个人资料
```
GET /api/user/profile
```

---

## 管理员模块 `/api/admin` (需要 ADMIN 角色)

### 1. 仪表盘
```
GET /api/admin/dashboard
```

### 2. 审核队列
```
GET /api/admin/review-queue?type=resource&page=0&size=20
```

### 3. 获取审核详情
```
GET /api/admin/review/{type}/{id}
```

### 4. 认领审核项
```
POST /api/admin/claim/{type}/{id}
```

### 5. 审核通过
```
POST /api/admin/approve/{type}/{id}
```

### 6. 驳回
```
POST /api/admin/reject/{type}/{id}
```

**Request Body:**
```json
{ "reason": "内容不符合要求" }
```

### 7. 发布
```
POST /api/admin/publish/{type}/{id}
```

### 8. 软删除
```
DELETE /api/admin/delete/{type}/{id}
```

### 9. 审计日志
```
GET /api/admin/audit-logs?page=0&size=20
```

### 10. 用户管理
```
GET /api/admin/users?page=0&size=20
```

```
PUT /api/admin/users/{id}/role
```

**Request Body:**
```json
{ "role": "TEACHER" }
```

---

## 竞赛模块（学生端） `/api/competition`

### 1. 竞赛列表
```
GET /api/competition?status=OPEN&page=0&size=20
```

### 2. 竞赛详情
```
GET /api/competition/{id}
```

### 3. 提交作品
```
POST /api/competition/{id}/submit
Header: Authorization: Bearer {token}
```

**Request Body:**
```json
{
  "projectName": "...",
  "description": "...",
  "videoUrl": "...",
  "teamMembers": "[...]"
}
```

### 4. 我的提交
```
GET /api/competition/{id}/my-submission
Header: Authorization: Bearer {token}
```

### 5. 抽签
```
POST /api/competition/{id}/lottery
Header: Authorization: Bearer {token}
```

### 6. 我的抽签结果
```
GET /api/competition/{id}/my-lottery
Header: Authorization: Bearer {token}
```

### 7. 查看排名
```
GET /api/competition/{id}/results
```

---

## 竞赛模块（评委端） `/api/judge/competition`

### 1. 盲审提交列表
```
GET /api/judge/competition/{id}/submissions
Header: Authorization: Bearer {token} (JUDGE/ADMIN)
```

**Response:** 提交列表（隐藏提交人信息，仅序号+项目名+视频）

### 2. 打分
```
POST /api/judge/competition/{id}/score
```

**Request Body:**
```json
{ "submissionId": 1, "score": 85.5, "comment": "..." }
```

### 3. 我的评分
```
GET /api/judge/competition/{id}/my-scores
Header: Authorization: Bearer {token}
```

---

## 竞赛管理（管理员端） `/api/admin/competition`

### 创建/发布/关闭提交/分配评委/抽签/评审/完成
```
POST /api/admin/competition/create
POST /api/admin/competition/{id}/publish
POST /api/admin/competition/{id}/close-submission
POST /api/admin/competition/{id}/assign-judges
POST /api/admin/competition/{id}/start-lottery
POST /api/admin/competition/{id}/start-review
POST /api/admin/competition/{id}/complete
```

### 获取所有评分
```
GET /api/admin/competition/{id}/all-scores
```

### 获取评委列表
```
GET /api/admin/competition/{id}/judges
```

---

## PPT设计 `/api/ppt`

### 生成PPT
```
POST /api/ppt/generate
```

**Request Body:**
```json
{
  "title": "教学资源报告",
  "workIds": [1, 2, 3],
  "pageCount": 10,
  "style": "简约风格"
}
```

### PPT列表
```
GET /api/ppt/list?page=0&size=20
```

### PPT详情
```
GET /api/ppt/{id}
```

### 删除PPT
```
DELETE /api/ppt/{id}
```

### 下载PPT
```
GET /api/ppt/{id}/download
```

---

## 语音处理 `/api/audio`

### 开始转写
```
POST /api/audio/process/{resourceId}
```

### 获取转写
```
GET /api/audio/transcript/{resourceId}
```

### 搜索语音内容
```
GET /api/audio/search?keyword=知识点
```

### 转写状态
```
GET /api/audio/status/{resourceId}
```

---

## 推荐模块 `/api/recommend`

### 推荐资源
```
GET /api/recommend/resources?limit=10
```

### 推荐作品
```
GET /api/recommend/works?limit=10
```

### 相似资源
```
GET /api/recommend/similar/{resourceId}?limit=5
```

---

## WebSocket `/ws/ranking/{competitionId}`

- 连接: SockJS端点: `/ws/ranking`
- 订阅: `/topic/ranking/{competitionId}`
- 消息格式:
```json
[
  {
    "lotteryNumber": 1,
    "projectName": "项目A",
    "averageScore": 87.50,
    "highestScore": 95.00,
    "lowestScore": 70.00,
    "judgeCount": 4
  }
]
```
