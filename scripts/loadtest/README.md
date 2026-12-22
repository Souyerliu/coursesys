# 2000 并发抢课压测（C1 场景）

本目录提供设计文档 11.3 节 C1 场景的 JMeter 压测计划：

> 2000 个不同学生同时抢容量 20 的热门教学班，预期恰好 20 个成功、1980 个 `CLASS_FULL`，无 5xx。

## 文件

| 文件 | 用途 |
|---|---|
| `grab_2000.jmx` | JMeter 5.6.x 压测计划 |
| `students.csv` | 2000 个预置学生账号（`username,password`） |
| `summarize_jtl.mjs` | 从 JTL 中筛选 `grab-*` 样本并汇总指标（Node.js 18+） |
| `README.md` | 本说明 |

## 前置条件

1. MySQL 已启动，已执行 `sql/01_schema.sql`、`sql/02_seed_accounts.sql`、`sql/03_seed_campaign.sql`。
2. 已执行课程导入并核对数据；建议压测前执行 `sql/04_reset_selection_demo.sql` 准备干净的选课数据。
3. 管理员已将活动推进到第 3 轮 `GRABBING`，且三个轮次状态正常。
4. 准备一个容量为 20 的热门教学班，取得其 `classId`。例如：

   ```sql
   SELECT id, jxbmc, capacity
   FROM teaching_class
   WHERE capacity = 20
   LIMIT 20;
   ```

5. JMeter 以 UTF-8 读取本目录文件，请确认 `students.csv` 编码为 UTF-8。

## 压测脚本做了什么

1. **准备阶段（`setUp Thread Group`，不计入正式压测时间）**
   - 清空 `tokenFile`。
   - 用单线程顺序登录 2000 个学生，提取 `$.data.token` 写入 `tokenFile`。
   - 校验 Token 文件的行数必须等于 `loginCount`，否则停止测试。
2. **正式压测（`Thread Group`）**
   - 启动 2000 个线程，通过 `Token CSV` 读取准备阶段生成的 Token。
   - 使用 `Synchronizing Timer` 让全部线程在发起抢课请求前同步。
   - 只发送 `POST /api/student/classes/{targetClassId}/grab`，不包含登录请求。
3. **结果标记**
   - 成功请求标记为 `grab-SUCCESS`。
   - 业务失败标记为 `grab-CLASS_FULL`、`grab-TIME_CONFLICT`、`grab-COURSE_DUPLICATE`、`grab-ALREADY_ENROLLED`。
   - 5xx 标记为 `grab-5xx`。
   - 预期业务失败（409）在 JMeter 中按业务响应处理，不计为 5xx；统计时请按 Label 分组查看。

## 运行

在 `scripts/loadtest` 目录下执行（默认 `studentCsv=students.csv`、`tokenFile=tokens.csv`）：

```powershell
jmeter -n -t grab_2000.jmx -l result-run1.jtl -e -o report-run1 `
  -JtargetClassId=热门教学班ID `
  -Jthreads=2000 `
  -JrampUp=5
```

生成报告并汇总正式抢课指标（只统计 `grab-*` 样本，不把预登录算进去）：

```powershell
node summarize_jtl.mjs result-run1.jtl | Tee-Object summary-run1.txt
```

常用参数：

| 参数 | 默认值 | 说明 |
|---|---|---|
| `targetClassId` | `0` | **必填**，目标热门教学班 ID |
| `host` / `port` / `protocol` | `localhost` / `8080` / `http` | 后端地址 |
| `threads` | `2000` | 正式抢课线程数 |
| `loginCount` | `2000` | 准备阶段预登录学生数量，应与 `threads` 一致 |
| `rampUp` | `5` | 线程爬升时间（秒）；最终由同步屏障统一放行 |
| `syncTimeoutMs` | `180000` | 同步屏障等待超时（毫秒） |
| `studentCsv` | `students.csv` | 学生账号文件 |
| `tokenFile` | `tokens.csv` | 准备阶段生成的 Token 文件，每轮会被重写 |

如果 JMeter 内存不足，可增大堆内存，例如在 Windows 上设置 `HEAP=-Xms2g -Xmx2g` 后再运行。

## 建议的重复方式

设计文档要求重复 5 次，每次重新准备相同数据和状态。每轮至少包含：

1. 执行 `sql/04_reset_selection_demo.sql`；
2. 重新把活动推进到第 3 轮 `GRABBING`，恢复目标教学班容量 20；
3. 运行 `grab_2000.jmx`，并把结果写入新的 `result-runN.jtl` / `report-runN`；
4. 记录成功数、业务失败数、5xx 数、TPS、P95/P99、平均响应时间；
5. 如需要做数据库一致性验收，再执行 `scripts/sql/consistency_checks.sql`（本次未执行真实数据库验证）。

## 结果判读

- 通过标准：`grab-SUCCESS = 20`，`grab-CLASS_FULL = 1980`，无 `grab-5xx`。
- 如果出现其他业务 Label，说明测试数据或活动状态不符合前置条件，应先恢复数据而不是直接判定服务端超卖。
- JMeter HTML 报告可查看总请求数、TPS、平均响应时间、P95/P99；按 Label 分组可查看成功和业务失败数量。
- `summarize_jtl.mjs` 会忽略准备阶段的登录样本，只统计 `grab-*`，并输出成功数、业务失败数、5xx、平均值、P50/P95/P99、吞吐量和各 Label 数量。P95/P99 采用 nearest-rank 方式计算；吞吐量按第一条抢课请求开始到最后一条抢课请求结束的时间窗口计算。
- 注意：同一个 JTL 也会保存准备阶段的登录样本；不要直接把 JMeter 的整体汇总当作 2000 次抢课指标，请使用 `summarize_jtl.mjs` 或按 `grab-*` Label 查看。
- 真实数据库最终计数（`enrolled_count`、一致性 SQL）需在可运行 MySQL 的环境中补充验证。

> 当前仓库尚未附带压测结果数据。请在真实 MySQL 环境执行后再填写压测报告；不要在未执行的情况下填写推测的 TPS/P95/P99 或成功数。
