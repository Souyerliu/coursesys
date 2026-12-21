-- 选课平台数据一致性审计 SQL（压测、抽签、演示后执行）
-- 所有查询正常情况下均应返回 0 行
USE course_selection;

-- 1. 是否出现超容（enrolled_count + pending_release_count > capacity）
SELECT id, jxbmc, capacity, enrolled_count, pending_release_count
FROM teaching_class
WHERE enrolled_count + pending_release_count > capacity;

-- 2. teaching_class.enrolled_count 与实际 CONFIRMED 选课数是否一致
SELECT tc.id, tc.jxbmc, tc.enrolled_count, COUNT(e.id) AS actual_enrolled
FROM teaching_class tc
LEFT JOIN enrollment e
    ON e.class_id = tc.id AND e.status = 'CONFIRMED'
GROUP BY tc.id, tc.jxbmc, tc.enrolled_count
HAVING tc.enrolled_count <> actual_enrolled;

-- 3. teaching_class.pending_release_count 与实际待释放退课记录数是否一致
SELECT tc.id, tc.jxbmc, tc.pending_release_count, COUNT(e.id) AS actual_pending
FROM teaching_class tc
LEFT JOIN enrollment e
    ON e.class_id = tc.id
    AND e.status = 'WITHDRAWN'
    AND e.withdrawal_mode = 'PENDING'
    AND e.release_batch_id IS NULL
GROUP BY tc.id, tc.jxbmc, tc.pending_release_count
HAVING tc.pending_release_count <> actual_pending;

-- 4. 同一学生同一课程是否出现多条 CONFIRMED 录取
SELECT student_id, course_code, COUNT(*) AS cnt
FROM enrollment
WHERE status = 'CONFIRMED'
GROUP BY student_id, course_code
HAVING cnt > 1;

-- 5. 同一轮同一学生同一课程是否出现多条 ACTIVE 志愿
SELECT round_id, student_id, course_code, COUNT(*) AS cnt
FROM bid
WHERE status = 'ACTIVE'
GROUP BY round_id, student_id, course_code
HAVING cnt > 1;

-- 6. 同一学生已确认课程之间是否存在时间冲突
SELECT e1.student_id, e1.class_id AS class_a, e2.class_id AS class_b, m1.weekday
FROM enrollment e1
JOIN enrollment e2
    ON e1.student_id = e2.student_id
    AND e1.id < e2.id
    AND e1.status = 'CONFIRMED'
    AND e2.status = 'CONFIRMED'
JOIN class_meeting m1 ON m1.class_id = e1.class_id
JOIN class_meeting m2 ON m2.class_id = e2.class_id
WHERE m1.weekday <> 0
  AND m1.weekday = m2.weekday
  AND (m1.week_mask & m2.week_mask) <> 0
  AND (m1.period_mask & m2.period_mask) <> 0;

-- 7. 志愿账户已用点数与本轮有效/中签志愿是否一致（检查负值或超额）
SELECT id, round_id, student_id, total_points, used_points
FROM student_round_account
WHERE used_points < 0 OR used_points > total_points;
