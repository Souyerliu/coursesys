# 课程数据说明与导入指南

## 一、数据来源与规模

本目录包含 2026–2027 春季学期真实排课数据文件：`Parsed_2026-2027_Spring_under.json`，数据来源：[ECNU-minus/course-plus: Course planning service for ECNU forked from SJTU](https://github.com/ECNU-minus/course-plus)。

| 指标 | 预期数值 | 说明 |
|---|---:|---|
| 原始记录数（`rawRecords`） | 4,079 | JSON 数组总条数 |
| 独立课程数（`coursesUpserted`） | 1,885 | 按 `kch` 去重写入 `course` |
| 独立教学班数（`classesUpserted`） | 3,142 | 按 `jxbmc` 去重写入 `teaching_class` |
| 独立时间片数（`meetingsUpserted`） | 3,983 | 按 `(jxbmc, xqj, zcd, cdjc)` 去重写入 `class_meeting` |
| 跳过重复时间片行（`duplicateRowsSkipped`） | 96 | 源数据中重复的时间片记录 |
| 无固定时间教学班（`noTimeClasses`） | 381 | `xqj = 0`（源 JSON 中为 `"0"`），不参与时间冲突判断 |
| 教学班总容量 | 140,514 | `SUM(teaching_class.capacity)` |

---

## 二、源字段与数据库映射摘要

25 个源字段全部入库，不丢字段，每条教学班与时间片同时保留 `raw_json` 便于溯源：

- **课程表 `course`**：`kch`（主键）、`kcmc`、`kkxy`、`xf`、`rwzxs`、`xn`、`kcxzmc`（默认值）、`kzmc`
- **教学班表 `teaching_class`**：`jxbmc`（唯一键）、`kch`、`zjs`、`jszc`、`jsxx`、`xq` → `campus_code`、`sksj` → `schedule_text`、`jxdd` → `location_text`、`nj`、`jxbzc`、`xkbz`、`kcxzmc`（优先使用）、`kzmc`、`limit` → `capacity`、`row_id` → `source_row_id`、`raw_json`
- **时间片表 `class_meeting`**：`xqj` → `weekday`（0–7）、`zcd` → `week_mask`（1–17 周位图）、`cdjc` → `period_mask`（1–14 节位图）、`qsjsz` → `week_text`、`skjc` → `period_text`、`sksj` → `time_text`、`jxdd` → `location`、`row_id` → `source_row_id`、`raw_json`

> 冲突判断仅依据 `class_meeting` 中的 `weekday`、`week_mask`、`period_mask`，不解析展示文本 `sksj`。

---

## 三、导入步骤与约束

1. **前置条件**：当前选课活动必须处于 `DRAFT` 状态（尚未开始第 1 轮）；否则接口返回 `409 ROUND_STATE_CONFLICT`。
2. **幂等性**：重复上传同一份 JSON 文件不会产生重复课程、教学班或时间片。
3. **审计记录**：每次成功导入会自动写入一条 `IMPORT_COURSES` 教务操作审计日志。

### 通过命令行导入（示例）

```powershell
# 1. 教务登录获取 Token
$resp = Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login `
  -ContentType "application/json" `
  -Body '{"username":"admin","password":"Admin@123"}'
$token = $resp.data.token

# 2. 上传全量课程 JSON
curl.exe -s -X POST "http://localhost:8080/api/admin/import/courses" `
  -H "Authorization: Bearer $token" `
  -F "file=@data/Parsed_2026-2027_Spring_under.json"
```

### 导入后数据库核对

```sql
USE course_selection;
SELECT COUNT(*) AS course_cnt FROM course;                                          -- 1885
SELECT COUNT(*) AS class_cnt, SUM(capacity) AS total_cap FROM teaching_class;       -- 3142, 140514
SELECT COUNT(*) AS meeting_cnt FROM class_meeting;                                  -- 3983
SELECT COUNT(DISTINCT class_id) AS no_time_cnt FROM class_meeting WHERE weekday = 0; -- 381
```
