-- 演示重置脚本：清空选课过程数据与名额计数，保留账号与课程/教学班/时间片
-- 执行前请务必确认当前连接的是演示/测试数据库！
USE course_selection;

START TRANSACTION;

DELETE FROM enrollment;
DELETE FROM bid;
DELETE FROM student_round_account;
DELETE FROM seat_release_batch;
DELETE FROM admin_action_log WHERE action <> 'IMPORT_COURSES';

UPDATE teaching_class
SET enrolled_count = 0,
    pending_release_count = 0;

UPDATE selection_round
SET state = 'NOT_STARTED',
    opened_at = NULL,
    closed_at = NULL,
    drawn_at = NULL,
    published_at = NULL;

UPDATE selection_campaign
SET state = 'DRAFT',
    current_round = 0;

COMMIT;
