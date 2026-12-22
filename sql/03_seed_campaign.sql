-- 初始化 2026-2027 春季学期选课活动与三轮记录（幂等）
USE course_selection;

INSERT INTO selection_campaign (name, term, state, current_round, wish_points)
VALUES ('2026-2027 春季学期选课', '2026-2027-2', 'DRAFT', 0, 100)
ON DUPLICATE KEY UPDATE
    name = VALUES(name),
    wish_points = VALUES(wish_points);

SET @campaign_id = (SELECT id FROM selection_campaign WHERE term = '2026-2027-2' LIMIT 1);

INSERT INTO selection_round (campaign_id, round_no, state)
VALUES
    (@campaign_id, 1, 'NOT_STARTED'),
    (@campaign_id, 2, 'NOT_STARTED'),
    (@campaign_id, 3, 'NOT_STARTED')
ON DUPLICATE KEY UPDATE
    state = state;
