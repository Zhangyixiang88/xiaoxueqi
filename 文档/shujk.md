toolName: view_files
            
status: success
          
            
filePath: d:\zhuomian\小学期设计\教学资源管理系统_最终技术方案.md
          

        
            
toolName: view_files
            
status: success
          
            
filePath: d:\zhuomian\小学期设计\教学资源管理系统_最终技术方案.md
          
以下是数据库全部 23 张表、每张表每个字段的完整说明。

---

## 数据库全字段详解（23 张表）

---

### 一、用户与权限（1 张）

### `sys_user` — 用户表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键，自增 |
| `username` | VARCHAR(50) UNIQUE | 登录用户名，不可重复 |
| `password` | VARCHAR(255) | BCrypt 加密后的密码 |
| `nickname` | VARCHAR(50) | 显示昵称，可修改 |
| `email` | VARCHAR(100) UNIQUE | 邮箱，不可重复 |
| `role` | ENUM | ADMIN / TEACHER / STUDENT / **JUDGE**（评委） |
| `avatar` | VARCHAR(500) | 头像 URL |
| `enabled` | TINYINT(1) | 1=启用, 0=禁用 |
| `created_at` | DATETIME | 注册时间 |
| `updated_at` | DATETIME | 最后更新时间（自动） |

---

### 二、分类与标签（2 张）

### `sys_category` — 分类表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `name` | VARCHAR(100) | 分类名，如"教育技术""数字媒体艺术" |
| `parent_id` | BIGINT FK | 父分类ID，支持二级树 |
| `level` | INT | 层级：1=一级分类, 2=二级 |
| `sort_order` | INT | 排序权重，越小越靠前 |
| `icon` | VARCHAR(200) | 分类图标 URL |

### `sys_tag` — 标签表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `name` | VARCHAR(50) UNIQUE | 标签名，如"教学微课""UI""3D建模" |
| `tag_category` | ENUM | EDUCATION_TECH（教育技术专用）/ DIGITAL_MEDIA（数字媒体专用）/ GENERAL（通用） |
| `color` | VARCHAR(20) | 标签颜色，如 #89AACC |

> 关联方式：`resource_tag`(资源-标签) / `work_tag`(作品-标签) 是多对多中间表，只有两个 FK 字段，不再单独列出。

---

### 三、核心资源（3 张）

### `resource` — 资源表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `title` | VARCHAR(200) | ★必填：资源标题 |
| `description` | TEXT | ★必填：资源描述 |
| `file_path` | VARCHAR(500) | 文件在服务器上的存储路径 |
| `file_size` | BIGINT | 文件大小（字节） |
| `file_type` | VARCHAR(50) | 文件类型：mp4/pdf/docx/zip/jpg... |
| `cover_url` | VARCHAR(500) | 封面缩略图 URL |
| `category_id` | BIGINT FK | 所属分类ID |
| `uploader_id` | BIGINT FK | 上传者用户ID |
| `status` | ENUM | **7状态**：DRAFT→PENDING_REVIEW→UNDER_REVIEW→APPROVED→PUBLISHED / REJECTED / DELETED |
| `reject_reason` | TEXT | 驳回原因（REJECTED 时填写） |
| `reviewer_id` | BIGINT FK | 当前审核人ID（UNDER_REVIEW 时锁定） |
| `submitted_at` | DATETIME | 提交审核时间 |
| `reviewed_at` | DATETIME | 审核完成时间 |
| `published_at` | DATETIME | 发布时间 |
| `deleted_at` | DATETIME | 软删除时间（30天后物理清除） |
| `deleted_by` | BIGINT FK | 删除操作人ID |
| `version` | INT | 版本号，每次修改 +1 |
| `view_count` | BIGINT | 累计浏览量 |
| `like_count` | BIGINT | 累计点赞数 |
| `comment_count` | BIGINT | 累计评论数 |
| `download_count` | BIGINT | 累计下载次数 |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 最后更新时间（自动） |

### `resource_content` — 资源全文内容

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `resource_id` | BIGINT FK UNIQUE | 关联资源，一对一 |
| `text_content` | LONGTEXT | 文档解析出的纯文本（PDF/Word/PPT 等） |

> 例如上传一个 PDF，系统提取文字存到这里，供 ES 全文索引使用。

### `video_transcript` — 视频语音转写

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `resource_id` | BIGINT FK UNIQUE | 关联视频资源，一对一 |
| `transcript_text` | LONGTEXT | 完整语音转写文本，**有 FULLTEXT 索引** |
| `segments` | JSON | 分段结果 `[{start_ms:0, end_ms:5000, text:"大家好..."}]` |
| `asr_model` | VARCHAR(50) | ASR 模型名，默认 qwen-asr |
| `audio_duration_ms` | BIGINT | 音频总时长（毫秒） |
| `created_at` | DATETIME | 转写完成时间 |

---

### 四、统一作品（3 张）

### `work` — 作品表（替代旧的 student_work + case_collection）

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `title` | VARCHAR(200) | ★必填：作品标题 |
| `description` | TEXT | ★必填：作品描述 |
| `author_name` | VARCHAR(50) | ★必填：作者姓名 |
| `video_url` | VARCHAR(500) | 视频作品的文件地址 |
| `cover_url` | VARCHAR(500) | ★视频类型必填：16:9 封面图 |
| `submitter_id` | BIGINT FK | 提交者用户ID |
| `category_id` | BIGINT FK | 所属分类ID |
| `work_type` | ENUM | VIDEO / IMAGE / DOCUMENT / OTHER |
| `status` | ENUM | **7状态**（同 resource） |
| `reject_reason` | TEXT | 驳回原因 |
| `reviewer_id` | BIGINT FK | 审核人ID |
| `submitted_at` | DATETIME | 提交时间 |
| `reviewed_at` | DATETIME | 审核时间 |
| `published_at` | DATETIME | 发布时间 |
| `deleted_at` | DATETIME | 软删除时间 |
| `deleted_by` | BIGINT FK | 删除人ID |
| `version` | INT | 版本号 |
| `view_count` | BIGINT | 累计浏览量 |
| `like_count` | BIGINT | 累计点赞数 |
| `comment_count` | BIGINT | 累计评论数 |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 最后更新时间（自动） |

### `work_file` — 作品附件表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `work_id` | BIGINT FK | 所属作品ID |
| `file_path` | VARCHAR(500) | 附件文件路径 |
| `file_type` | VARCHAR(50) | 附件类型 |
| `sort_order` | INT | 排序，控制展示顺序 |

---

### 五、内容互动（3 张）

### `comment` — 评论表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `user_id` | BIGINT FK | 评论者 |
| `target_id` | BIGINT | 被评论对象ID |
| `target_type` | ENUM | RESOURCE / WORK（多态关联） |
| `parent_id` | BIGINT FK | 父评论ID（NULL=顶层，非NULL=回复） |
| `content` | TEXT | 评论正文 |
| `is_deleted` | TINYINT(1) | 软删除标记：0=正常, 1=已删除（显示"评论已删除"） |
| `created_at` | DATETIME | 评论时间 |
| `updated_at` | DATETIME | 最后更新（自动） |

### `like_record` — 点赞记录表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `user_id` | BIGINT FK | 点赞用户 |
| `target_id` | BIGINT | 被赞对象ID |
| `target_type` | ENUM | RESOURCE / WORK |
| `created_at` | DATETIME | 点赞时间 |

> UNIQUE(`user_id`,`target_id`,`target_type`) — Toggle 模式：再点一次取消

### `view_log` — 浏览日志表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `user_id` | BIGINT FK | 浏览用户（未登录则为 NULL） |
| `target_id` | BIGINT | 浏览对象ID |
| `target_type` | ENUM | RESOURCE / WORK |
| `ip_address` | VARCHAR(45) | 浏览者 IP（匿名用户靠 IP 去重） |
| `created_at` | DATETIME | 浏览时间 |

> 日去重：同一用户+同一目标+同一天，只计1次浏览

---

### 六、审核与审计（3 张）

### `resource_review` — 审核记录表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `resource_id` | BIGINT FK | 审核的资源ID |
| `work_id` | BIGINT FK | 审核的作品ID |
| `reviewer_id` | BIGINT FK | 审核人 |
| `action` | ENUM | APPROVE / REJECT / REQUEST_CHANGES / RECLAIM / DELETE |
| `comment` | TEXT | 审核意见 |
| `from_status` | VARCHAR(50) | 审核前状态 |
| `to_status` | VARCHAR(50) | 审核后状态 |
| `created_at` | DATETIME | 审核时间 |

### `audit_log` — 全局审计日志

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `user_id` | BIGINT FK | 操作人 |
| `target_id` | BIGINT | 操作对象ID |
| `target_type` | ENUM | RESOURCE / WORK / USER |
| `action` | ENUM | CREATE / SUBMIT / APPROVE / REJECT / PUBLISH / DELETE / RECLAIM / UPDATE / RESUBMIT / LOGIN / PREVIEW / COMMENT / LIKE |
| `detail` | JSON | 操作详情（可变结构，如 `{"new_role":"JUDGE"}`） |
| `ip_address` | VARCHAR(45) | 操作 IP |
| `user_agent` | VARCHAR(500) | 浏览器 UA |
| `created_at` | DATETIME | 操作时间 |

### `preview_log` — 预览日志表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `user_id` | BIGINT FK | 预览者 |
| `resource_id` | BIGINT FK | 预览的资源ID |
| `work_id` | BIGINT FK | 预览的作品ID |
| `target_type` | ENUM | RESOURCE / WORK |
| `preview_mode` | ENUM | ADMIN_REVIEW（审核预览）/ ADMIN_POST（管理员查看）/ USER_PUBLISHED（普通用户查看已发布） |
| `file_type` | VARCHAR(50) | 预览文件类型 |
| `load_duration_ms` | BIGINT | 预览加载耗时（毫秒） |
| `result` | ENUM | SUCCESS / FAILED / UNSUPPORTED |
| `error_detail` | TEXT | 失败原因 |
| `created_at` | DATETIME | 预览时间 |

---

### 七、用户画像（1 张）

### `user_profile` — 用户画像表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `user_id` | BIGINT FK UNIQUE | 关联用户，一对一 |
| `interest_tags` | JSON | 兴趣标签 `["教学微课","UI"]` |
| `subject_preference` | JSON | 学科偏好 `{"教育技术":0.8,"数字媒体":0.3}` |
| `activity_score` | DECIMAL(5,2) | 活跃度评分 |
| `last_active` | DATETIME | 最后活跃时间 |

---

### 八、PPT 设计（1 张）

### `ppt_design` — PPT 设计表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `user_id` | BIGINT FK | 创建者 |
| `title` | VARCHAR(200) | PPT 标题 |
| `file_path` | VARCHAR(500) | **PPTX 文件本地路径**，如 `d:/.../projects/ppt_1_123/exports/xxx.pptx` |
| `cover_url` | VARCHAR(500) | 封面缩略图 |
| `source_work_ids` | JSON | 引用的已审核作品ID列表 `[1,3,5]` |
| `created_at` | DATETIME | 生成时间 |

---

### 九、竞赛系统（5 张）

### `competition` — 竞赛表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `title` | VARCHAR(200) | 竞赛名称，如"小学期实践比赛" |
| `description` | TEXT | 竞赛描述 |
| `deadline` | DATETIME | **提交截止时间**（到期自动 CLOSE） |
| `lottery_time` | DATETIME | 抽签启动时间 |
| `review_start` | DATETIME | 评审开始时间 |
| `review_end` | DATETIME | 评审结束时间 |
| `status` | ENUM | **6状态**：DRAFT → OPEN → SUBMISSION_CLOSED → LOTTERY → REVIEWING → COMPLETED |
| `created_at` | DATETIME | 创建时间 |

### `competition_judge` — 评委分配表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `competition_id` | BIGINT FK | 竞赛ID |
| `judge_id` | BIGINT FK | 评委用户ID（role=JUDGE） |
| `created_at` | DATETIME | 分配时间 |

> UNIQUE(`competition_id`,`judge_id`) — 同一评委不能重复分配

### `competition_submission` — 参赛提交表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `competition_id` | BIGINT FK | 所属竞赛 |
| `submitter_id` | BIGINT FK | 提交者（队长） |
| `project_name` | VARCHAR(200) | ★必填：项目名称 |
| `video_url` | VARCHAR(500) | ★必填：项目演示视频 |
| `team_name` | VARCHAR(100) | ★必填：团队名称 |
| `team_members` | JSON | ★必填：`[{"name":"张三","studentId":"2024001"}]` |
| `description` | TEXT | ★必填：项目描述 |
| `package_path` | VARCHAR(500) | 项目包路径（.zip） |
| `submitted_at` | DATETIME | 提交时间 |

> UNIQUE(`competition_id`,`submitter_id`) — 同一竞赛每人只能提交一次

### `competition_lottery` — 抽签表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `submission_id` | BIGINT FK UNIQUE | 关联提交，一对一 |
| `lottery_number` | INT | **抽签序号**（1~N 随机分配） |
| `created_at` | DATETIME | 抽签时间 |

> UNIQUE(`lottery_number`) — 序号全局唯一

### `competition_score` — 评分表

| 字段 | 类型 | 说明 |
|------|------|------|
| `id` | BIGINT PK | 主键 |
| `submission_id` | BIGINT FK | 被评分的提交 |
| `judge_id` | BIGINT FK | 评委用户ID |
| `score` | INT | **评分 0-100** |
| `comment` | TEXT | 评语 |
| `created_at` | DATETIME | 打分时间 |
| `updated_at` | DATETIME | 最后修改时间（自动） |

> UNIQUE(`submission_id`,`judge_id`) — 同一评委对同一项目只能打一次分

---

### 关系总览

```
sys_user ──┬── resource ──┬── video_transcript (1:1)
           │              ├── resource_content (1:1)
           │              ├── resource_tag ←→ sys_tag
           │              └── comment / like_record / view_log (多态)
           │
           ├── work ──┬── work_file (1:N)
           │          ├── work_tag ←→ sys_tag
           │          ├── ppt_design (work 作为源材料)
           │          └── comment / like_record / view_log (多态)
           │
           ├── ppt_design (用户创建的PPT)
           │
           ├── competition ──┬── competition_judge (评委分配)
           │                  ├── competition_submission ──┬── competition_lottery (1:1)
           │                  │                            └── competition_score (评委打分)
           │                  │
           ├── resource_review (审核记录)
           ├── audit_log (全局审计)
           └── user_profile (1:1)
```