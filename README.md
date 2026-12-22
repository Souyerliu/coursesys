# 高校选课平台（coursesys）

面向高校春季学期选课场景的全栈选课平台，采用 **Spring Boot 4 + Spring Security + JWT + MyBatis + Vue 3 + MySQL 8.0**，支持**学生端**与**教务端**双端展示，完整复现“前两轮意愿值加权抽签 + 第三轮高并发实时抢课 + 教务手动时间线推进与模拟 12:00 放号”业务流程。

详细设计参见：[docs/高校选课平台项目设计文档.md](docs/高校选课平台项目设计文档.md)。

---

## 一、环境要求

| 组件 | 要求版本 |
|---|---|
| JDK | Java 17+ |
| Maven | 3.9+（或 IntelliJ IDEA 内置 Maven） |
| MySQL | MySQL 8.0+（InnoDB / utf8mb4） |
| Node.js | Node 20+ / npm 10+（前端） |

---

## 二、目录结构

```text
coursesys/
├── backend/       # Spring Boot 后端（Java 17 + MyBatis + Spring Security + JWT）
├── frontend/      # Vue 3 + Vite + TypeScript 前端（学生端 / 教务端双布局）
├── sql/           # 数据库建表、预置账号、初始活动与演示重置脚本
├── data/          # 全量真实课程 JSON 数据与字段/导入说明
├── scripts/       # 数据一致性审计 SQL 与 2000 并发压测脚本
└── docs/          # 项目设计文档
```

---

## 三、数据库初始化

按以下顺序在 MySQL 8.0+ 中执行 `sql/` 下的脚本（均支持幂等重复执行）：

```sql
source sql/01_schema.sql
source sql/02_seed_accounts.sql
source sql/03_seed_campaign.sql
```

执行完成后，可运行以下 SQL 核对初始化结果：

```sql
USE course_selection;
SHOW TABLES;                                                          -- 12 张表
SELECT role, COUNT(*) AS cnt FROM sys_user GROUP BY role;             -- ADMIN: 2, STUDENT: 2000
SELECT grade_year, COUNT(*) AS cnt FROM student_profile GROUP BY grade_year; -- 2023-2026 各 500
SELECT id, name, state, current_round FROM selection_campaign;        -- DRAFT, 0
SELECT round_no, state FROM selection_round ORDER BY round_no;        -- 1/2/3 均为 NOT_STARTED
```

### 默认预置账号（仅用于开发与演示，生产部署请务必修改）

| 角色 | 账号 | 默认密码 | 说明 |
|---|---|---|---|
| 教务管理员 | `admin` / `admin2` | `Admin@123` | 登录教务端、导入课程、推进轮次 |
| 学生（2,000 人） | `20230001`–`20230500`、`20240001`–`20240500`、`20250001`–`20250500`、`20260001`–`20260500` | `Student@123` | 对应 `scripts/loadtest/students.csv` |

---

## 四、后端启动与配置

后端通过环境变量读取敏感配置（默认值见 `backend/src/main/resources/application.yml`）：

| 环境变量 | 默认值 | 说明 |
|---|---|---|
| `DB_HOST` | `localhost` | MySQL 主机 |
| `DB_PORT` | `3306` | MySQL 端口 |
| `DB_NAME` | `course_selection` | 数据库名 |
| `DB_USERNAME` | `root` | 数据库用户名 |
| `DB_PASSWORD` | `root` | 数据库密码 |
| `JWT_SECRET` | 开发默认密钥 | JWT 签名密钥（生产必须覆盖） |

### PowerShell 启动示例

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的MySQL密码"

cd backend
mvn spring-boot:run
```

服务默认监听 `http://localhost:8080`。

### 运行后端测试

```powershell
cd backend
mvn test
```

---

## 五、全量课程数据导入

课程数据不在 SQL 脚本中预置，需在活动处于 `DRAFT` 状态时由教务端上传 `data/Parsed_2026-2027_Spring_under.json` 导入（接口 `POST /api/admin/import/courses`）。具体指标与命令行导入示例参见 [data/README.md](data/README.md)。

---

## 六、前端启动

```powershell
cd frontend
npm install
npm run dev
```

---

## 七、演示重置与数据一致性核对

- **演示前重置**（清空选课/志愿/名额计数并重置轮次，保留账号与课程数据）：
  ```sql
  source sql/04_reset_selection_demo.sql
  ```
- **压测/抽签后一致性审计**（全部查询正常应返回 0 行）：
  ```sql
  source scripts/sql/consistency_checks.sql
  ```
