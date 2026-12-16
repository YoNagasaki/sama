# 基于 Spring Boot + Vue 的学生成绩管理系统

《Web应用开发》课程项目　|　第 3 组　|　2026 级计算机科学与技术专升本 03 班

## 一、项目简介

学生成绩管理系统（SAMS）面向管理员、教师和学生，用于管理课程成绩、查询个人成绩单和统计教学数据。管理员负责维护用户、学生、教师和课程信息，可管理全部课程的成绩，并按班级或课程查看平均分、及格率和成绩分布。教师可以查看本人所授课程，按班级录入、查询和批量修改成绩。管理员和教师都可以下载 Excel 模板、导入成绩并在保存前核对，也可以按筛选条件导出全部匹配记录。学生登录后可以查看自己的各科成绩、平均分、及格率和成绩分布图。

## 二、技术栈

- **后端：** Spring Boot 4.1.2、MyBatis-Plus 3.5.18、MySQL、JWT、Spring Security Crypto（BCrypt）、springdoc-openapi 3.2.1（Swagger UI）。
- **前端：** Vue 3、Vite 6、Element Plus、Vue Router、Pinia、Axios、ECharts、ExcelJS。

## 三、环境要求

| 软件 | 版本 |
| --- | --- |
| JDK | Java 17（项目编译目标，本组已验证） |
| Node.js / npm | 本组已验证 Node.js 24 与 npm 11；使用项目锁文件安装依赖 |
| MySQL | 本组使用独立 MySQL 8.4 测试库验证 |
| Maven | 本组已验证 Maven 3.9.2 |

## 四、快速开始

以下命令均从仓库根目录开始执行。请先启动自己的 MySQL 测试库，并确认终端可以使用 `java`、`mvn`、`node` 和 `npm` 命令。其他电脑无需使用本组的 D 盘工具路径。

### 1. 初始化数据库

> **仅首次部署时执行。** [数据库脚本](sql/sams.sql)会自动创建 `sams` 数据库，删除并重建其中的 6 张业务表，再写入演示数据。已有数据时请先备份；正常重启项目无需重复执行。

在项目根目录打开终端，使用有建库、建表权限的 MySQL 账号登录：

```bash
mysql --default-character-set=utf8mb4 -u root -p
```

输入本机 MySQL 密码后，在 `mysql>` 提示符下执行：

```sql
SOURCE sql/sams.sql;
USE sams;
SHOW TABLES;
```

看到 `role`、`user`、`student`、`teacher`、`course`、`score` 六张表后，输入 `exit` 退出。也可以使用 Navicat 打开并执行同一份脚本。现有数据库升级时不要重新运行这个初始化脚本。

**已有数据库升级成绩唯一约束：** 先备份数据库并选择正确的库，运行 [重复成绩检查](sql/check_duplicate_scores.sql)。有结果时停止升级，人工核对并处理，不自动删除成绩；无结果时只运行一次 [升级脚本](sql/upgrade_score_unique.sql)。升级后可再次检查，并尝试在测试库插入同学号、同课程的重复成绩，确认数据库拒绝。不要在生产库中做破坏性验证。

### 2. 启动后端

`application.yml` 从环境变量读取数据库连接和 JWT 密钥。下面是 PowerShell 7 示例；按自己的数据库修改连接地址，不要把真实密码或密钥写入仓库：

```powershell
$env:SAMS_DB_URL = 'jdbc:mysql://127.0.0.1:3306/sams?serverTimezone=Asia/Shanghai'
$env:SAMS_DB_USERNAME = Read-Host '数据库用户名'
$env:SAMS_DB_PASSWORD = Read-Host '数据库密码' -MaskInput
$env:SAMS_JWT_SECRET = Read-Host 'JWT 密钥（至少 32 字节）' -MaskInput
cd backend
mvn spring-boot:run
```

这些变量只对当前终端及其子进程生效。JWT 密钥应使用至少 32 字节的随机值；更换密钥后，旧令牌需要重新登录获取。

旧版本曾提交固定配置值。若这些值用于实际环境，请更换数据库密码和 JWT 密钥；修改当前文件不会清除 Git 历史。

保持后端终端运行，打开 Swagger UI 即可查看接口列表。

- 后端地址：<http://localhost:8080>
- 接口文档：<http://localhost:8080/swagger-ui.html>

### 3. 启动前端

在项目根目录另开一个终端，执行：

```bash
cd frontend
npm ci
npm run dev
```

访问 <http://localhost:5173>，点击登录页上的演示账号即可自动填入对应信息。

| 角色 | 演示账号 | 密码 | 建议体验的功能 |
| --- | --- | --- | --- |
| 管理员 | `admin` | `123` | 成绩统计、档案管理、全校成绩查询与导出 |
| 教师 | `1123` | `11` | 我的课程、班级成绩录入、批量批改与导入 |
| 学生 | `160341` | `11` | 我的成绩、个人成绩分布、个人中心 |

**Excel 导入与导出：** 管理员进入「成绩管理」，教师进入「成绩录入」。点击「批量批改 / 导入 Excel」，选择课程和班级，下载模板并只填写「成绩」列。导入 `.xlsx` 文件（不超过 5 MB）后核对预览，点击「批量保存」才会写入数据库。成绩为 0–100 分，最多两位小数，留空不覆盖原成绩。需要导出时，返回成绩列表设置筛选条件，点击「导出 Excel」即可下载所有匹配记录，不限当前页。

**个人中心与课程列表：** 基本资料、学生档案、教师档案分别校验并保存。新密码输入时会显示弱、中、强提示；合法弱密码仍可提交，最终由后端校验。教师「我的课程」可按课程名称实时搜索，并按名称、学分或开课日期升降序排列；搜索和排序只改变当前页面的卡片，不增加接口请求，也不改变课程总数、总学分和总学时。

## 五、运行测试

前端使用 Node 内置测试工具，包含 Excel 模板、导入预览和导出测试：

```bash
cd frontend
npm ci
npm test
npm run build
```

后端在设置好上述四个环境变量后运行：

```bash
cd backend
mvn verify
```

只有在**独立测试数据库**已初始化且允许测试修改数据时，才启用数据库集成测试。以下示例中的数据库地址、用户名、密码仍需按自己的测试库设置：

```powershell
$env:SAMS_RUN_DB_TESTS = 'true'
cd backend
mvn verify
```

不设置 `SAMS_RUN_DB_TESTS` 时，三组需要真实数据库的集成测试不会执行。测试报告见 [团队回归记录](TESTING.md)。

## 六、项目结构

```text
sams/
├── backend/                         # Spring Boot 后端
│   ├── pom.xml                      # Maven 依赖与构建配置
│   └── src/
│       ├── main/java/com/sams/      # controller、service、mapper、entity、dto、security 等
│       ├── main/resources/          # application.yml 与 MyBatis 映射文件
│       └── test/java/com/sams/      # 成绩批改与教师账号测试
├── frontend/                        # Vue 前端
│   ├── package.json                 # 前端依赖与运行脚本
│   ├── vite.config.js               # 开发端口及 /api 代理配置
│   ├── src/
│   │   ├── api/                     # 接口请求封装
│   │   ├── router/                  # 页面路由与角色权限控制
│   │   ├── stores/                  # Pinia 用户状态
│   │   ├── views/                   # 登录、注册、各角色业务页面与个人中心
│   │   └── utils/                   # Excel 读写、数据格式化等工具
│   └── tests/                       # 前端表单、成绩、课程及 Excel 测试
├── sql/sams.sql                     # 建库、建表及演示数据脚本
├── sql/check_duplicate_scores.sql  # 重复成绩只读检查
├── sql/upgrade_score_unique.sql    # 存量数据库唯一键升级
├── TESTING.md                       # 团队回归记录与已知限制
└── 截图/screenshots/                # 系统运行截图
```

## 七、常见问题

1. **后端连接数据库失败怎么办？** 检查运行后端的终端是否设置 `SAMS_DB_URL`、`SAMS_DB_USERNAME`、`SAMS_DB_PASSWORD`，并确认数据库服务和目标库可用。JWT 初始化失败时检查 `SAMS_JWT_SECRET` 是否至少 32 字节。
2. **启动时提示端口被占用怎么办？** 在 `application.yml` 中修改后端的 `server.port`，或在 [vite.config.js](frontend/vite.config.js) 中修改前端的 `server.port`。如果修改了后端端口，还要同步修改前端 `/api` 代理的 `target`，然后重启服务。
3. **页面可以打开，但接口请求失败怎么办？** 先确认能访问 Swagger UI，再检查前端 `/api` 代理是否指向正在运行的后端。若返回 `401`，请退出后重新登录。
4. **Excel 导入提示某一行有误怎么办？** 根据提示检查该行的学号、姓名、班级和课程是否与当前名单一致。保留学号前导零，确保同一学生只填写一次，成绩列直接填写数字，不使用公式。
5. **后端集成测试被跳过怎么办？** 仅当要测试独立数据库时设置 `SAMS_RUN_DB_TESTS=true`，并确认该库的表结构和测试账号可用；不要让测试指向原有业务库。
6. **成绩唯一约束升级失败怎么办？** 先运行重复成绩检查；若已有同学号、同课程的多条记录，停止升级并请维护者人工核对，不自动删除成绩。
