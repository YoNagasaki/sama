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
| JDK | 编译目标为 Java 17，开发环境使用 JDK 18 |
| Node.js / npm | 开发环境使用 Node.js 24.21.0、npm 11.19.0 |
| MySQL | 开发环境使用 5.7.19，初始化脚本也适用于 8.0 |
| Maven | 开发环境使用 3.9.6 |

## 四、快速开始

以下命令均从项目根目录 `sams/` 开始执行。请先启动 MySQL 服务，并确认终端可以使用 `java`、`mvn`、`node` 和 `npm` 命令。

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

看到 `role`、`user`、`student`、`teacher`、`course`、`score` 六张表后，输入 `exit` 退出。也可以使用 Navicat 打开并执行同一份脚本。

### 2. 启动后端

打开 [application.yml](backend/src/main/resources/application.yml)，将 `spring.datasource` 下的 `url`、`username` 和 `password` 改为本机数据库的连接信息。项目默认连接 `localhost:3306/sams`。

```bash
cd backend
mvn spring-boot:run
```

保持后端终端运行，打开 Swagger UI 即可查看接口列表。

- 后端地址：<http://localhost:8080>
- 接口文档：<http://localhost:8080/swagger-ui.html>

### 3. 启动前端

在项目根目录另开一个终端，执行：

```bash
cd frontend
npm install
npm run dev
```

访问 <http://localhost:5173>，点击登录页上的演示账号即可自动填入对应信息。

| 角色 | 演示账号 | 密码 | 建议体验的功能 |
| --- | --- | --- | --- |
| 管理员 | `admin` | `123` | 成绩统计、档案管理、全校成绩查询与导出 |
| 教师 | `1123` | `11` | 我的课程、班级成绩录入、批量批改与导入 |
| 学生 | `160341` | `11` | 我的成绩、个人成绩分布、个人中心 |

**Excel 导入与导出：** 管理员进入「成绩管理」，教师进入「成绩录入」。点击「批量批改 / 导入 Excel」，选择课程和班级，下载模板并只填写「成绩」列。导入 `.xlsx` 文件（不超过 5 MB）后核对预览，点击「批量保存」才会写入数据库。成绩为 0–100 分，最多两位小数，留空不覆盖原成绩。需要导出时，返回成绩列表设置筛选条件，点击「导出 Excel」即可下载所有匹配记录，不限当前页。

## 五、项目结构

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
│   └── tests/                       # Excel 导入与导出测试
├── sql/sams.sql                     # 建库、建表及演示数据脚本
└── 截图/screenshots/                # 系统运行截图
```

## 六、常见问题

1. **后端启动时提示数据库连接失败怎么办？** 确认 MySQL 服务已启动，`sams` 数据库已初始化，并核对 `application.yml` 中的主机、端口、用户名和密码。数据库账号与系统演示账号不同。
2. **启动时提示端口被占用怎么办？** 在 `application.yml` 中修改后端的 `server.port`，或在 [vite.config.js](frontend/vite.config.js) 中修改前端的 `server.port`。如果修改了后端端口，还要同步修改前端 `/api` 代理的 `target`，然后重启服务。
3. **页面可以打开，但接口请求失败怎么办？** 先确认能访问 Swagger UI，再检查前端 `/api` 代理是否指向正在运行的后端。若返回 `401`，请退出后重新登录。
4. **Excel 导入提示某一行有误怎么办？** 根据提示检查该行的学号、姓名、班级和课程是否与当前名单一致。保留学号前导零，确保同一学生只填写一次，成绩列直接填写数字，不使用公式。