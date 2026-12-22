-- 高校选课平台数据库初始化脚本（MySQL 8.0 / InnoDB / utf8mb4）
-- 执行顺序：01_schema.sql -> 02_seed_accounts.sql -> 03_seed_campaign.sql

CREATE DATABASE IF NOT EXISTS course_selection
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE course_selection;

SET NAMES utf8mb4;

-- 1. 系统登录账号
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL COMMENT '学号或教务工号',
    password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码哈希',
    role VARCHAR(16) NOT NULL COMMENT 'STUDENT / ADMIN',
    display_name VARCHAR(64) NOT NULL COMMENT '展示姓名',
    enabled TINYINT(1) NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 禁用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username),
    CONSTRAINT chk_sys_user_role CHECK (role IN ('STUDENT', 'ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 2. 学生档案（与 sys_user 1:1）
CREATE TABLE IF NOT EXISTS student_profile (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    student_no VARCHAR(32) NOT NULL COMMENT '学号',
    name VARCHAR(64) NOT NULL COMMENT '姓名',
    grade_year SMALLINT NOT NULL COMMENT '入学年级，如 2023-2026',
    college VARCHAR(64) NOT NULL COMMENT '学院',
    major VARCHAR(64) NOT NULL COMMENT '专业',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_profile_user_id (user_id),
    UNIQUE KEY uk_student_profile_student_no (student_no),
    CONSTRAINT fk_student_profile_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3. 课程主表（以 kch 为业务主键）
CREATE TABLE IF NOT EXISTS course (
    kch VARCHAR(32) NOT NULL COMMENT '课程号',
    kcmc VARCHAR(128) NOT NULL COMMENT '课程名称',
    kkxy VARCHAR(64) NOT NULL COMMENT '开课学院',
    xf DECIMAL(4,1) NOT NULL COMMENT '学分',
    rwzxs INT NOT NULL DEFAULT 0 COMMENT '任务总学时',
    xn VARCHAR(16) NOT NULL COMMENT '学年，如 2026-2027',
    kcxzmc VARCHAR(32) NULL COMMENT '默认课程性质（以教学班为准）',
    kzmc VARCHAR(64) NULL COMMENT '课程模块/组名称',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (kch),
    KEY idx_course_kkxy (kkxy)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 4. 教学班表（以 jxbmc 为唯一业务键）
CREATE TABLE IF NOT EXISTS teaching_class (
    id BIGINT NOT NULL AUTO_INCREMENT,
    jxbmc VARCHAR(64) NOT NULL COMMENT '教学班名称（唯一）',
    kch VARCHAR(32) NOT NULL COMMENT '课程号',
    zjs VARCHAR(64) NULL COMMENT '主讲教师',
    jszc VARCHAR(255) NULL COMMENT '职称/教师字段',
    jsxx VARCHAR(255) NULL COMMENT '教师信息',
    campus_code VARCHAR(16) NULL COMMENT '校区代码（源字段 xq）',
    schedule_text VARCHAR(1000) NULL COMMENT '上课时间展示文本（源字段 sksj）',
    location_text VARCHAR(500) NULL COMMENT '上课地点展示文本（源字段 jxdd）',
    nj VARCHAR(64) NULL COMMENT '年级限制文本（仅展示）',
    jxbzc VARCHAR(255) NULL COMMENT '教学班组成/院系限制文本（仅展示）',
    xkbz VARCHAR(255) NULL COMMENT '选课备注',
    kcxzmc VARCHAR(32) NULL COMMENT '教学班课程性质（优先使用）',
    kzmc VARCHAR(64) NULL COMMENT '课程模块/组名称',
    capacity INT NOT NULL COMMENT '容量（源字段 limit）',
    enrolled_count INT NOT NULL DEFAULT 0 COMMENT '当前 CONFIRMED 选课数',
    pending_release_count INT NOT NULL DEFAULT 0 COMMENT '第三轮退课待释放名额',
    available_count INT GENERATED ALWAYS AS (capacity - enrolled_count - pending_release_count) STORED COMMENT '公开余量',
    source_row_id VARCHAR(32) NULL COMMENT '导入溯源 row_id',
    raw_json LONGTEXT NULL COMMENT '原始 JSON 记录',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_teaching_class_jxbmc (jxbmc),
    KEY idx_teaching_class_kch (kch),
    KEY idx_teaching_class_available (available_count),
    CONSTRAINT fk_teaching_class_course FOREIGN KEY (kch) REFERENCES course (kch),
    CONSTRAINT chk_tc_capacity_pos CHECK (capacity > 0),
    CONSTRAINT chk_tc_enrolled_nonneg CHECK (enrolled_count >= 0),
    CONSTRAINT chk_tc_pending_nonneg CHECK (pending_release_count >= 0),
    CONSTRAINT chk_tc_total_le_capacity CHECK (enrolled_count + pending_release_count <= capacity)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 5. 教学班时间片（用于位图冲突检测）
CREATE TABLE IF NOT EXISTS class_meeting (
    id BIGINT NOT NULL AUTO_INCREMENT,
    class_id BIGINT NOT NULL,
    seq INT NOT NULL DEFAULT 1 COMMENT '时间片序号',
    weekday TINYINT NOT NULL DEFAULT 0 COMMENT '0 表示无固定时间，1-7 表示周一至周日',
    week_mask INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '周次位图（bit 0 = 第 1 周，最高支持 17+ 周）',
    period_mask INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '节次位图（bit 0 = 第 1 节，最高支持 14+ 节）',
    week_text VARCHAR(128) NULL COMMENT '周次展示文本（源字段 qsjsz）',
    period_text VARCHAR(32) NULL COMMENT '节次展示文本（源字段 skjc）',
    time_text VARCHAR(1000) NULL COMMENT '时间展示文本（源字段 sksj）',
    location VARCHAR(500) NULL COMMENT '上课地点（源字段 jxdd）',
    source_row_id VARCHAR(32) NULL COMMENT '导入溯源 row_id',
    raw_json LONGTEXT NULL COMMENT '原始 JSON 记录',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_class_meeting_sig (class_id, weekday, week_mask, period_mask),
    KEY idx_class_meeting_class_id (class_id),
    CONSTRAINT fk_class_meeting_class FOREIGN KEY (class_id) REFERENCES teaching_class (id) ON DELETE CASCADE,
    CONSTRAINT chk_class_meeting_weekday CHECK (weekday BETWEEN 0 AND 7)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 6. 选课活动
CREATE TABLE IF NOT EXISTS selection_campaign (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(128) NOT NULL COMMENT '活动名称',
    term VARCHAR(32) NOT NULL COMMENT '学期编码，如 2026-2027-2',
    state VARCHAR(16) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT / RUNNING / FINISHED',
    current_round TINYINT NOT NULL DEFAULT 0 COMMENT '当前轮次 0/1/2/3',
    wish_points INT NOT NULL DEFAULT 100 COMMENT '每轮初始意愿值',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_selection_campaign_term (term),
    CONSTRAINT chk_campaign_state CHECK (state IN ('DRAFT', 'RUNNING', 'FINISHED')),
    CONSTRAINT chk_campaign_round CHECK (current_round BETWEEN 0 AND 3)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 7. 选课轮次
CREATE TABLE IF NOT EXISTS selection_round (
    id BIGINT NOT NULL AUTO_INCREMENT,
    campaign_id BIGINT NOT NULL,
    round_no TINYINT NOT NULL COMMENT '1 / 2 / 3',
    state VARCHAR(16) NOT NULL DEFAULT 'NOT_STARTED' COMMENT 'NOT_STARTED / BIDDING / GRABBING / CLOSED / DRAWN / PUBLISHED',
    opened_at DATETIME NULL,
    closed_at DATETIME NULL,
    drawn_at DATETIME NULL,
    published_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_campaign_round (campaign_id, round_no),
    CONSTRAINT fk_selection_round_campaign FOREIGN KEY (campaign_id) REFERENCES selection_campaign (id),
    CONSTRAINT chk_round_no CHECK (round_no IN (1, 2, 3)),
    CONSTRAINT chk_round_state CHECK (state IN ('NOT_STARTED', 'BIDDING', 'GRABBING', 'CLOSED', 'DRAWN', 'PUBLISHED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 8. 学生单轮意愿值账户（第 1、2 轮独立 100 点，不跨轮结转）
CREATE TABLE IF NOT EXISTS student_round_account (
    id BIGINT NOT NULL AUTO_INCREMENT,
    round_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    total_points INT NOT NULL DEFAULT 100,
    used_points INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_round_student (round_id, student_id),
    CONSTRAINT fk_sra_round FOREIGN KEY (round_id) REFERENCES selection_round (id),
    CONSTRAINT fk_sra_student FOREIGN KEY (student_id) REFERENCES student_profile (id),
    CONSTRAINT chk_sra_points CHECK (used_points >= 0 AND used_points <= total_points)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 9. 第 1/2 轮志愿与抽签结果
CREATE TABLE IF NOT EXISTS bid (
    id BIGINT NOT NULL AUTO_INCREMENT,
    round_id BIGINT NOT NULL,
    student_id BIGINT NOT NULL,
    class_id BIGINT NOT NULL,
    course_code VARCHAR(32) NOT NULL COMMENT '冗余 kch，用于同轮同课唯一约束',
    points INT NOT NULL COMMENT '投出意愿值 1-100',
    weight_snapshot INT NULL COMMENT '抽签时权重快照',
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE / WON / LOST / WITHDRAWN',
    active_flag TINYINT GENERATED ALWAYS AS (CASE WHEN status = 'ACTIVE' THEN 1 ELSE NULL END) STORED,
    result_rank INT NULL COMMENT '抽签排序名次',
    withdrawn_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_bid_active_course (round_id, student_id, course_code, active_flag),
    KEY idx_bid_round_class_status (round_id, class_id, status),
    KEY idx_bid_student_round_status (student_id, round_id, status),
    CONSTRAINT fk_bid_round FOREIGN KEY (round_id) REFERENCES selection_round (id),
    CONSTRAINT fk_bid_student FOREIGN KEY (student_id) REFERENCES student_profile (id),
    CONSTRAINT fk_bid_class FOREIGN KEY (class_id) REFERENCES teaching_class (id),
    CONSTRAINT fk_bid_course FOREIGN KEY (course_code) REFERENCES course (kch),
    CONSTRAINT chk_bid_points CHECK (points BETWEEN 1 AND 100),
    CONSTRAINT chk_bid_status CHECK (status IN ('ACTIVE', 'WON', 'LOST', 'WITHDRAWN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 10. 第三轮模拟 12:00 放号批次
CREATE TABLE IF NOT EXISTS seat_release_batch (
    id BIGINT NOT NULL AUTO_INCREMENT,
    round_id BIGINT NOT NULL,
    triggered_by BIGINT NOT NULL COMMENT '操作教务 sys_user.id',
    triggered_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_released INT NOT NULL DEFAULT 0 COMMENT '本次释放总名额',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_srb_round_id (round_id),
    CONSTRAINT fk_srb_round FOREIGN KEY (round_id) REFERENCES selection_round (id),
    CONSTRAINT fk_srb_user FOREIGN KEY (triggered_by) REFERENCES sys_user (id),
    CONSTRAINT chk_srb_total CHECK (total_released >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 11. 最终选课记录（抽签中签 / 第三轮抢课）
CREATE TABLE IF NOT EXISTS enrollment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    student_id BIGINT NOT NULL,
    class_id BIGINT NOT NULL,
    course_code VARCHAR(32) NOT NULL COMMENT '冗余 kch，用于同课唯一有效录取约束',
    round_id BIGINT NOT NULL,
    source VARCHAR(16) NOT NULL COMMENT 'LOTTERY / FCFS',
    status VARCHAR(16) NOT NULL DEFAULT 'CONFIRMED' COMMENT 'CONFIRMED / WITHDRAWN',
    active_flag TINYINT GENERATED ALWAYS AS (CASE WHEN status = 'CONFIRMED' THEN 1 ELSE NULL END) STORED,
    withdrawal_mode VARCHAR(16) NULL COMMENT 'IMMEDIATE / PENDING / NULL',
    withdrawn_at DATETIME NULL,
    release_batch_id BIGINT NULL COMMENT '第三轮退课关联的放号批次',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_enrollment_active_course (student_id, course_code, active_flag),
    KEY idx_enrollment_student_status (student_id, status),
    KEY idx_enrollment_class_status (class_id, status),
    KEY idx_enrollment_round_status (round_id, status),
    CONSTRAINT fk_enrollment_student FOREIGN KEY (student_id) REFERENCES student_profile (id),
    CONSTRAINT fk_enrollment_class FOREIGN KEY (class_id) REFERENCES teaching_class (id),
    CONSTRAINT fk_enrollment_course FOREIGN KEY (course_code) REFERENCES course (kch),
    CONSTRAINT fk_enrollment_round FOREIGN KEY (round_id) REFERENCES selection_round (id),
    CONSTRAINT fk_enrollment_release_batch FOREIGN KEY (release_batch_id) REFERENCES seat_release_batch (id),
    CONSTRAINT chk_enrollment_source CHECK (source IN ('LOTTERY', 'FCFS')),
    CONSTRAINT chk_enrollment_status CHECK (status IN ('CONFIRMED', 'WITHDRAWN')),
    CONSTRAINT chk_enrollment_withdrawal_mode CHECK (withdrawal_mode IS NULL OR withdrawal_mode IN ('IMMEDIATE', 'PENDING'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 12. 教务关键操作审计日志
CREATE TABLE IF NOT EXISTS admin_action_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    actor_id BIGINT NOT NULL COMMENT '操作人 sys_user.id',
    action VARCHAR(64) NOT NULL COMMENT '动作类型，如 IMPORT_COURSES / START_ROUND / DRAW_ROUND / RELEASE_PENDING',
    target_type VARCHAR(32) NOT NULL COMMENT '目标类型，如 CAMPAIGN / ROUND / COURSE',
    target_id VARCHAR(64) NOT NULL COMMENT '目标标识',
    detail_json LONGTEXT NULL COMMENT '操作摘要 JSON',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_admin_log_created_at (created_at),
    KEY idx_admin_log_actor_id (actor_id),
    CONSTRAINT fk_admin_log_actor FOREIGN KEY (actor_id) REFERENCES sys_user (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
