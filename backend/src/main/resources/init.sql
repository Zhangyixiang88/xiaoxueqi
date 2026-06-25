-- ============================================================
-- Teaching Resource Management System - Database Initialization
-- MySQL 8.0+ / utf8mb4
-- ============================================================

CREATE DATABASE IF NOT EXISTS teaching_resource
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE teaching_resource;

-- ============================================================
-- 1. sys_user (用户表)
-- ============================================================
CREATE TABLE IF NOT EXISTS sys_user (
  id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
  username    VARCHAR(50)  NOT NULL,
  password    VARCHAR(255) NOT NULL COMMENT 'BCrypt encoded',
  nickname    VARCHAR(50),
  email       VARCHAR(100),
  role        ENUM('ADMIN','TEACHER','STUDENT','JUDGE') NOT NULL DEFAULT 'STUDENT',
  avatar      VARCHAR(500),
  enabled     TINYINT(1)   NOT NULL DEFAULT 1,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY  uk_username (username),
  UNIQUE KEY  uk_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_user_role  ON sys_user (role);
-- Note: idx_user_email is covered by UNIQUE KEY uk_email above
CREATE INDEX idx_user_email ON sys_user (email);

-- ============================================================
-- 2. sys_category (分类表 - 二级树形)
-- ============================================================
CREATE TABLE IF NOT EXISTS sys_category (
  id              BIGINT      AUTO_INCREMENT PRIMARY KEY,
  name            VARCHAR(100) NOT NULL,
  parent_id       BIGINT       DEFAULT NULL,
  sort_order      INT          DEFAULT 0,
  major_category  ENUM('EDUCATION_TECH','DIGITAL_MEDIA','GENERAL') NOT NULL,
  created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (parent_id) REFERENCES sys_category(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_category_parent ON sys_category (parent_id);
CREATE INDEX idx_category_major  ON sys_category (major_category);

-- ============================================================
-- 3. sys_tag (标签表)
-- ============================================================
CREATE TABLE IF NOT EXISTS sys_tag (
  id              BIGINT      AUTO_INCREMENT PRIMARY KEY,
  name            VARCHAR(100) NOT NULL,
  major_category  ENUM('EDUCATION_TECH','DIGITAL_MEDIA','GENERAL') NOT NULL,
  created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_tag_major ON sys_tag (major_category);

-- ============================================================
-- 4. resource (资源表 - 核心表, 7状态)
-- ============================================================
CREATE TABLE IF NOT EXISTS resource (
  id              BIGINT       AUTO_INCREMENT PRIMARY KEY,
  title           VARCHAR(200) NOT NULL,
  description     TEXT,
  file_path       VARCHAR(500),
  file_size       BIGINT       DEFAULT 0,
  file_type       VARCHAR(50),
  cover_url       VARCHAR(500),
  category_id     BIGINT       DEFAULT NULL,
  uploader_id     BIGINT       NOT NULL,
  status          ENUM('DRAFT','PENDING_REVIEW','UNDER_REVIEW','APPROVED','PUBLISHED','REJECTED','DELETED')
                              NOT NULL DEFAULT 'DRAFT',
  reject_reason   TEXT,
  reviewer_id     BIGINT       DEFAULT NULL,
  submitted_at    DATETIME     DEFAULT NULL,
  reviewed_at     DATETIME     DEFAULT NULL,
  published_at    DATETIME     DEFAULT NULL,
  deleted_at      DATETIME     DEFAULT NULL,
  version         INT          DEFAULT 1,
  view_count      BIGINT       DEFAULT 0,
  like_count      BIGINT       DEFAULT 0,
  comment_count   BIGINT       DEFAULT 0,
  download_count  BIGINT       DEFAULT 0,
  created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (category_id) REFERENCES sys_category(id) ON DELETE SET NULL,
  FOREIGN KEY (uploader_id) REFERENCES sys_user(id)     ON DELETE CASCADE,
  FOREIGN KEY (reviewer_id) REFERENCES sys_user(id)     ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_resource_status   ON resource (status);
CREATE INDEX idx_resource_uploader ON resource (uploader_id);
CREATE INDEX idx_resource_category ON resource (category_id);
CREATE INDEX idx_resource_published ON resource (status, published_at);
CREATE INDEX idx_resource_reviewer ON resource (reviewer_id);

-- ============================================================
-- 5. resource_content (资源全文内容 1:1 resource)
-- ============================================================
CREATE TABLE IF NOT EXISTS resource_content (
  id           BIGINT   AUTO_INCREMENT PRIMARY KEY,
  resource_id  BIGINT   NOT NULL,
  text_content LONGTEXT COMMENT 'Extracted full text for ES indexing',
  created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY   uk_resource_content (resource_id),
  FOREIGN KEY  (resource_id) REFERENCES resource(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 6. video_transcript (视频语音转写 1:0..1 resource)
-- ============================================================
CREATE TABLE IF NOT EXISTS video_transcript (
  id              BIGINT   AUTO_INCREMENT PRIMARY KEY,
  resource_id     BIGINT   NOT NULL,
  transcript_text LONGTEXT,
  segments        JSON     COMMENT 'Array of {start_ms, end_ms, text}',
  status          ENUM('PENDING','PROCESSING','COMPLETED','FAILED') DEFAULT 'PENDING',
  created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY      uk_vt_resource (resource_id),
  FOREIGN KEY     (resource_id) REFERENCES resource(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 7. work (作品表 - 统一作品模块, 7状态)
-- ============================================================
CREATE TABLE IF NOT EXISTS work (
  id              BIGINT       AUTO_INCREMENT PRIMARY KEY,
  title           VARCHAR(200) NOT NULL,
  description     TEXT,
  cover_url       VARCHAR(500),
  category_id     BIGINT       DEFAULT NULL,
  uploader_id     BIGINT       NOT NULL,
  work_type       ENUM('VIDEO','IMAGE','DOCUMENT','OTHER') NOT NULL,
  status          ENUM('DRAFT','PENDING_REVIEW','UNDER_REVIEW','APPROVED','PUBLISHED','REJECTED','DELETED')
                              NOT NULL DEFAULT 'DRAFT',
  reject_reason   TEXT,
  reviewer_id     BIGINT       DEFAULT NULL,
  submitted_at    DATETIME     DEFAULT NULL,
  reviewed_at     DATETIME     DEFAULT NULL,
  published_at    DATETIME     DEFAULT NULL,
  deleted_at      DATETIME     DEFAULT NULL,
  version         INT          DEFAULT 1,
  view_count      BIGINT       DEFAULT 0,
  like_count      BIGINT       DEFAULT 0,
  comment_count   BIGINT       DEFAULT 0,
  created_at      DATETIME     DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (category_id) REFERENCES sys_category(id) ON DELETE SET NULL,
  FOREIGN KEY (uploader_id) REFERENCES sys_user(id)     ON DELETE CASCADE,
  FOREIGN KEY (reviewer_id) REFERENCES sys_user(id)     ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_work_status   ON work (status);
CREATE INDEX idx_work_uploader ON work (uploader_id);
CREATE INDEX idx_work_category ON work (category_id);

-- ============================================================
-- 8. work_file (作品附件 1:N work)
-- ============================================================
CREATE TABLE IF NOT EXISTS work_file (
  id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
  work_id    BIGINT       NOT NULL,
  file_path  VARCHAR(500) NOT NULL,
  file_size  BIGINT       DEFAULT 0,
  file_type  VARCHAR(50),
  sort_order INT          DEFAULT 0,
  created_at DATETIME     DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (work_id) REFERENCES work(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 9. comment (二级嵌套评论)
-- ============================================================
CREATE TABLE IF NOT EXISTS comment (
  id          BIGINT        AUTO_INCREMENT PRIMARY KEY,
  content     VARCHAR(1000) NOT NULL,
  user_id     BIGINT        NOT NULL,
  target_type ENUM('RESOURCE','WORK') NOT NULL,
  target_id   BIGINT        NOT NULL,
  parent_id   BIGINT        DEFAULT NULL,
  is_deleted  TINYINT(1)    DEFAULT 0,
  created_at  DATETIME      DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id)   REFERENCES sys_user(id) ON DELETE CASCADE,
  FOREIGN KEY (parent_id) REFERENCES comment(id)   ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_cmt_target ON comment (target_type, target_id);
CREATE INDEX idx_cmt_parent ON comment (parent_id);
CREATE INDEX idx_cmt_user   ON comment (user_id);

-- ============================================================
-- 10. like_record (Toggle点赞)
-- ============================================================
CREATE TABLE IF NOT EXISTS like_record (
  id          BIGINT   AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT   NOT NULL,
  target_type ENUM('RESOURCE','WORK') NOT NULL,
  target_id   BIGINT   NOT NULL,
  created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY  uk_like (user_id, target_id, target_type),
  FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_like_target ON like_record (target_type, target_id);

-- ============================================================
-- 11. view_log (日去重浏览日志)
-- ============================================================
CREATE TABLE IF NOT EXISTS view_log (
  id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT       DEFAULT NULL,
  ip_address  VARCHAR(45),
  target_type ENUM('RESOURCE','WORK') NOT NULL,
  target_id   BIGINT       NOT NULL,
  view_date   DATE         NOT NULL,
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_vl_target    ON view_log (target_type, target_id);
CREATE INDEX idx_vl_user_date ON view_log (user_id, view_date);
CREATE INDEX idx_vl_ip_date   ON view_log (ip_address, view_date);

-- ============================================================
-- 12. resource_review (审核操作记录)
-- ============================================================
CREATE TABLE IF NOT EXISTS resource_review (
  id          BIGINT   AUTO_INCREMENT PRIMARY KEY,
  resource_id BIGINT   NOT NULL,
  reviewer_id BIGINT   NOT NULL,
  action      ENUM('APPROVE','REJECT','REQUEST_CHANGES','RECLAIM','DELETE') NOT NULL,
  comment     TEXT,
  created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (resource_id) REFERENCES resource(id) ON DELETE CASCADE,
  FOREIGN KEY (reviewer_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 13. audit_log (全局审计日志, 13种操作)
-- ============================================================
CREATE TABLE IF NOT EXISTS audit_log (
  id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT       DEFAULT NULL,
  target_type VARCHAR(50),
  target_id   BIGINT       DEFAULT NULL,
  action      ENUM('CREATE','SUBMIT','APPROVE','REJECT','PUBLISH','DELETE',
                   'RECLAIM','UPDATE','RESUBMIT','LOGIN','PREVIEW','COMMENT','LIKE') NOT NULL,
  detail      TEXT,
  ip_address  VARCHAR(45),
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_audit_user    ON audit_log (user_id);
CREATE INDEX idx_audit_target  ON audit_log (target_type, target_id);
CREATE INDEX idx_audit_created ON audit_log (created_at);

-- ============================================================
-- 14. preview_log (预览日志)
-- ============================================================
CREATE TABLE IF NOT EXISTS preview_log (
  id           BIGINT       AUTO_INCREMENT PRIMARY KEY,
  user_id      BIGINT       DEFAULT NULL,
  target_type  VARCHAR(50)  NOT NULL,
  target_id    BIGINT       NOT NULL,
  preview_mode ENUM('ADMIN_REVIEW','ADMIN_POST','USER_PUBLISHED') NOT NULL,
  result       ENUM('SUCCESS','FAILED','UNSUPPORTED') NOT NULL,
  error_message TEXT,
  created_at   DATETIME     DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_preview_target ON preview_log (target_type, target_id);

-- ============================================================
-- 15. user_profile (用户画像 1:1 sys_user)
-- ============================================================
CREATE TABLE IF NOT EXISTS user_profile (
  id                BIGINT   AUTO_INCREMENT PRIMARY KEY,
  user_id           BIGINT   NOT NULL,
  interest_tags     JSON     COMMENT 'e.g. {"1": 5.0, "2": 3.0}',
  subject_preference JSON    COMMENT 'e.g. {"1": 8.0, "2": 2.0}',
  activity_score    INT      DEFAULT 0 COMMENT '0-100',
  updated_at        DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY        uk_up_user (user_id),
  FOREIGN KEY       (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 16. ppt_design (AI生成PPT记录)
-- ============================================================
CREATE TABLE IF NOT EXISTS ppt_design (
  id            BIGINT       AUTO_INCREMENT PRIMARY KEY,
  user_id       BIGINT       NOT NULL,
  title         VARCHAR(200) NOT NULL,
  page_count    INT,
  style         VARCHAR(50),
  pptx_path     VARCHAR(500),
  work_ids      JSON         COMMENT 'Array of referenced work IDs',
  status        ENUM('PENDING','PROCESSING','COMPLETED','FAILED') DEFAULT 'PENDING',
  error_message TEXT,
  created_at    DATETIME     DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_ppt_user ON ppt_design (user_id);

-- ============================================================
-- 17. competition (竞赛表, 6状态)
-- ============================================================
CREATE TABLE IF NOT EXISTS competition (
  id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
  title       VARCHAR(200) NOT NULL,
  description TEXT,
  cover_url   VARCHAR(500),
  start_time  DATETIME,
  end_time    DATETIME     COMMENT 'Submission deadline',
  status      ENUM('DRAFT','OPEN','SUBMISSION_CLOSED','LOTTERY','REVIEWING','COMPLETED')
                           NOT NULL DEFAULT 'DRAFT',
  created_by  BIGINT       NOT NULL,
  created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  updated_at  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  FOREIGN KEY (created_by) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_comp_status ON competition (status);

-- ============================================================
-- 18. competition_judge (评委分配)
-- ============================================================
CREATE TABLE IF NOT EXISTS competition_judge (
  id             BIGINT   AUTO_INCREMENT PRIMARY KEY,
  competition_id BIGINT   NOT NULL,
  judge_id       BIGINT   NOT NULL,
  assigned_at    DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY     uk_comp_judge (competition_id, judge_id),
  FOREIGN KEY (competition_id) REFERENCES competition(id) ON DELETE CASCADE,
  FOREIGN KEY (judge_id)       REFERENCES sys_user(id)  ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 19. competition_submission (参赛提交)
-- ============================================================
CREATE TABLE IF NOT EXISTS competition_submission (
  id             BIGINT       AUTO_INCREMENT PRIMARY KEY,
  competition_id BIGINT       NOT NULL,
  submitter_id   BIGINT       NOT NULL,
  project_name   VARCHAR(200) NOT NULL,
  description    TEXT,
  video_url      VARCHAR(500),
  team_members   JSON         COMMENT 'Array of team member info',
  created_at     DATETIME     DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY     uk_comp_user (competition_id, submitter_id),
  FOREIGN KEY (competition_id) REFERENCES competition(id) ON DELETE CASCADE,
  FOREIGN KEY (submitter_id)   REFERENCES sys_user(id)   ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_submission_comp ON competition_submission (competition_id);

-- ============================================================
-- 20. competition_lottery (抽签序号 1:1 submission)
-- ============================================================
CREATE TABLE IF NOT EXISTS competition_lottery (
  id              BIGINT   AUTO_INCREMENT PRIMARY KEY,
  submission_id   BIGINT   NOT NULL,
  lottery_number  INT      NOT NULL,
  created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY      uk_lottery_submission (submission_id),
  UNIQUE KEY      uk_lottery_number   (lottery_number),
  FOREIGN KEY (submission_id) REFERENCES competition_submission(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 21. competition_score (评委评分)
-- ============================================================
CREATE TABLE IF NOT EXISTS competition_score (
  id            BIGINT        AUTO_INCREMENT PRIMARY KEY,
  submission_id BIGINT        NOT NULL,
  judge_id      BIGINT        NOT NULL,
  score         DECIMAL(5,2)  NOT NULL COMMENT '0-100',
  comment       TEXT,
  created_at    DATETIME      DEFAULT CURRENT_TIMESTAMP,
  updated_at    DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY    uk_score (submission_id, judge_id),
  FOREIGN KEY (submission_id) REFERENCES competition_submission(id) ON DELETE CASCADE,
  FOREIGN KEY (judge_id)      REFERENCES sys_user(id)            ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_score_submission ON competition_score (submission_id);

-- ============================================================
-- 22. password_reset_token (密码重置令牌)
-- ============================================================
CREATE TABLE IF NOT EXISTS password_reset_token (
  id         BIGINT       AUTO_INCREMENT PRIMARY KEY,
  user_id    BIGINT       NOT NULL,
  token_hash VARCHAR(255) NOT NULL COMMENT 'SHA-256 hash of token+salt+secret',
  used       TINYINT(1)   DEFAULT 0,
  expires_at DATETIME     NOT NULL,
  created_at DATETIME     DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 23. resource_tag (资源-标签 多对多)
-- ============================================================
CREATE TABLE IF NOT EXISTS resource_tag (
  id          BIGINT   AUTO_INCREMENT PRIMARY KEY,
  resource_id BIGINT   NOT NULL,
  tag_id      BIGINT   NOT NULL,
  UNIQUE KEY  uk_res_tag (resource_id, tag_id),
  FOREIGN KEY (resource_id) REFERENCES resource(id) ON DELETE CASCADE,
  FOREIGN KEY (tag_id)      REFERENCES sys_tag(id)  ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 24. work_tag (作品-标签 多对多)
-- ============================================================
CREATE TABLE IF NOT EXISTS work_tag (
  id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  work_id BIGINT NOT NULL,
  tag_id  BIGINT NOT NULL,
  UNIQUE KEY uk_work_tag (work_id, tag_id),
  FOREIGN KEY (work_id) REFERENCES work(id)    ON DELETE CASCADE,
  FOREIGN KEY (tag_id)  REFERENCES sys_tag(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 21. notification (通知表)
-- ============================================================
CREATE TABLE IF NOT EXISTS notification (
  id          BIGINT       AUTO_INCREMENT PRIMARY KEY,
  user_id     BIGINT       NOT NULL COMMENT '接收通知的用户ID',
  type        VARCHAR(30)  NOT NULL COMMENT '通知类型: SUBMITTED/APPROVED/REJECTED/PUBLISHED/SYSTEM',
  title       VARCHAR(200) NOT NULL COMMENT '通知标题',
  message     TEXT         NOT NULL COMMENT '通知内容',
  target_type VARCHAR(20)  NULL     COMMENT '关联目标类型 RESOURCE/WORK',
  target_id   BIGINT       NULL     COMMENT '关联目标ID',
  is_read     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否已读',
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX idx_notif_user      (user_id),
  INDEX idx_notif_user_read (user_id, is_read),
  INDEX idx_notif_created   (created_at),
  FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- 25. resource_summary (AI资源总结 1:0..1 resource)
-- ============================================================
CREATE TABLE IF NOT EXISTS resource_summary (
  id              BIGINT   AUTO_INCREMENT PRIMARY KEY,
  resource_id     BIGINT   NOT NULL,
  summary_text    LONGTEXT COMMENT 'DeepSeek生成的内容总结',
  error_message   TEXT,
  status          ENUM('PENDING','PROCESSING','COMPLETED','FAILED') DEFAULT 'PENDING',
  created_at      DATETIME DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY      uk_rs_resource (resource_id),
  FOREIGN KEY     (resource_id) REFERENCES resource(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================================
-- Default Data
-- ============================================================

-- Admin user (password: admin123, BCrypt encoded)
INSERT INTO sys_user (username, password, nickname, email, role, enabled)
VALUES ('admin',
        '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5Eh',
        '系统管理员',
        'admin@eduresource.com',
        'ADMIN',
        1);

-- Categories (two root categories + children)
-- Root: 教育技术学 (id=1)
INSERT INTO sys_category (name, parent_id, sort_order, major_category) VALUES
  ('教育技术学', NULL, 1, 'EDUCATION_TECH');
-- Children of 教育技术学
INSERT INTO sys_category (name, parent_id, sort_order, major_category) VALUES
  ('教学微课资源', 1, 1, 'EDUCATION_TECH'),
  ('教学课程资源', 1, 2, 'EDUCATION_TECH'),
  ('教学工具',     1, 3, 'EDUCATION_TECH'),
  ('小学期实践',   1, 4, 'EDUCATION_TECH');

-- Root: 数字媒体艺术 (id=6)
INSERT INTO sys_category (name, parent_id, sort_order, major_category) VALUES
  ('数字媒体艺术', NULL, 2, 'DIGITAL_MEDIA');
-- Children of 数字媒体艺术
INSERT INTO sys_category (name, parent_id, sort_order, major_category) VALUES
  ('UI',     6, 1, 'DIGITAL_MEDIA'),
  ('海报',   6, 2, 'DIGITAL_MEDIA'),
  ('3D建模', 6, 3, 'DIGITAL_MEDIA'),
  ('影视',   6, 4, 'DIGITAL_MEDIA'),
  ('摄影',   6, 5, 'DIGITAL_MEDIA'),
  ('动画',   6, 6, 'DIGITAL_MEDIA'),
  ('小学期实践', 6, 7, 'DIGITAL_MEDIA');

-- Tags for EDUCATION_TECH
INSERT INTO sys_tag (name, major_category) VALUES
  ('教学微课资源', 'EDUCATION_TECH'),
  ('教学课程资源', 'EDUCATION_TECH'),
  ('教学工具',     'EDUCATION_TECH'),
  ('小学期实践',   'EDUCATION_TECH'),
  ('视频',         'EDUCATION_TECH'),
  ('图片',         'EDUCATION_TECH'),
  ('文档',         'EDUCATION_TECH'),
  ('音频',         'EDUCATION_TECH');

-- Tags for DIGITAL_MEDIA
INSERT INTO sys_tag (name, major_category) VALUES
  ('UI',         'DIGITAL_MEDIA'),
  ('海报',       'DIGITAL_MEDIA'),
  ('3D建模',     'DIGITAL_MEDIA'),
  ('影视',       'DIGITAL_MEDIA'),
  ('摄影',       'DIGITAL_MEDIA'),
  ('动画',       'DIGITAL_MEDIA'),
  ('小学期实践', 'DIGITAL_MEDIA'),
  ('视频',       'DIGITAL_MEDIA'),
  ('图片',       'DIGITAL_MEDIA'),
  ('文档',       'DIGITAL_MEDIA'),
  ('音频',       'DIGITAL_MEDIA');
