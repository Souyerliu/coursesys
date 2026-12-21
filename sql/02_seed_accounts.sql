-- 预置账号初始化脚本（MySQL 8.0，幂等可执行）
-- 1. 教务账号（2 个）：admin / admin2，默认密码：Admin@123
-- 2. 学生账号（2,000 个）：2023-2026 级各 500 人（20230001..20260500），默认密码：Student@123
-- 生产部署前请务必替换默认密码！

USE course_selection;

SET NAMES utf8mb4;
SET SESSION cte_max_recursion_depth = 3000;

-- 1. 预置教务账号（BCrypt: Admin@123）
INSERT IGNORE INTO sys_user (username, password_hash, role, display_name, enabled)
VALUES
    ('admin',  '$2a$10$MGBG4FbrUifeDvlbBpNUm.a.tXLQnlQBuhE/RYFTb/2j.tlOj73PK', 'ADMIN', '教务管理员', 1),
    ('admin2', '$2a$10$MGBG4FbrUifeDvlbBpNUm.a.tXLQnlQBuhE/RYFTb/2j.tlOj73PK', 'ADMIN', '教务助理',   1);

-- 2. 预置 2,000 个学生 sys_user（BCrypt: Student@123）
INSERT IGNORE INTO sys_user (username, password_hash, role, display_name, enabled)
WITH RECURSIVE seq(n) AS (
    SELECT 1
    UNION ALL
    SELECT n + 1 FROM seq WHERE n < 2000
),
student_gen AS (
    SELECT
        n,
        CASE
            WHEN n <= 500  THEN 2023
            WHEN n <= 1000 THEN 2024
            WHEN n <= 1500 THEN 2025
            ELSE 2026
        END AS grade_year,
        ((n - 1) % 500) + 1 AS seq_in_grade
    FROM seq
)
SELECT
    CONCAT(grade_year, LPAD(seq_in_grade, 4, '0')) AS username,
    '$2a$10$HITqpdVQKWqczeftGyvF9upiEanuOdvMobpGec/0Gyscdwd3EL3n6' AS password_hash,
    'STUDENT' AS role,
    CONCAT('学生', grade_year, LPAD(seq_in_grade, 4, '0')) AS display_name,
    1 AS enabled
FROM student_gen;

-- 3. 预置 2,000 个学生档案 student_profile（与 sys_user 1:1 关联）
INSERT IGNORE INTO student_profile (user_id, student_no, name, grade_year, college, major)
SELECT
    u.id AS user_id,
    u.username AS student_no,
    u.display_name AS name,
    CAST(LEFT(u.username, 4) AS UNSIGNED) AS grade_year,
    ELT((CAST(RIGHT(u.username, 4) AS UNSIGNED) % 5) + 1,
        '计算机科学与技术学院',
        '软件工程学院',
        '数据科学与工程学院',
        '数学科学学院',
        '传播学院') AS college,
    ELT((CAST(RIGHT(u.username, 4) AS UNSIGNED) % 5) + 1,
        '计算机科学与技术',
        '软件工程',
        '数据科学与大数据技术',
        '数学与应用数学',
        '新闻传播学') AS major
FROM sys_user u
WHERE u.role = 'STUDENT';
