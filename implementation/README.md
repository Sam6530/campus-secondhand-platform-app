# 实现工程说明（implementation）

登记日期：2026-11-26（V3）。记录当前工程、依赖版本、启动方式与本轮自测范围。
本文不代替documents/中的设计、准入和验收，也不表示任务已被人工批准或阶段已通过；
任务与准入见 [阶段计划](../documents/stages/阶段计划.md)、[任务索引](../documents/stages/任务索引.md)、
[阶段准入记录](../documents/stages/阶段准入记录.md)。

## 1 当前目录状态

| 目录/文件 | 真实状态 | 负责 |
|---|---|---|
| `backend/` | V3后端：cn.campus入口、交易与治理数据、V1—V6升级及回归测试 | B |
| `backend/src/main/java/cn/campus/`中C的六个文件 | AdminBootstrap、AdminController、AuthController、CommunityController、SeedData、SessionSupport | C |
| `frontend/` | V3前端：Vue 3、Vite、JavaScript页面及浏览器侧回归 | A |
| `build.ps1` | 构建后端并校验`target/campus-resale-backend.jar`；找不到Maven时明确报错 | B |
| `run-local.ps1`、`start.cmd`、`stop.cmd` | 读取仓库根目录`.env.local`，启动主服务、通知进程与前端`serve.mjs`；需已构建前端`dist` | A/B |
| `Dockerfile`、`compose.yml`、`.env.example`、`.dockerignore` | 容器构建与服务编排配套 | B |

后端运行见[backend/README.md](backend/README.md)，接口约定见[接口与关键设计](../documents/design/接口与关键设计.md)，当前修复与验证见[V3问题修复与复验记录](../documents/testing/V3问题修复与复验记录.md)。

## 2 实际环境登记（本机自测，2026-11-26）

| 项目 | 实际值 |
|---|---|
| 操作系统 | Windows（win32），PowerShell 7 |
| JDK | Zulu OpenJDK 21.0.3 LTS；后端源码`<release>17</release>` |
| 构建工具 | Apache Maven 3.9.9（本机位于`%USERPROFILE%\tools\apache-maven-3.9.9`，不入库） |
| 前端运行环境 | Node.js 18及以上版本，推荐使用Node.js 20或22 LTS |
| 后端依赖 | Spring Boot 3.5.7、Spring Framework 6.2.12、mybatis-spring-boot-starter 3.0.4（MyBatis 3.5.17）、mysql-connector-j 9.4.0、HikariCP（Boot管理版本） |
| 数据库 | MySQL 8.0及以上版本；已在MySQL 8.0.29、8.0.39和8.4.13环境完成验证 |
| 数据库与账号 | 运行库、测试库由环境变量提供；真实凭据不写入仓库 |
| 后端端口 | 18080（`SERVER_PORT`可改） |
| 上传目录 | `implementation/backend/data/uploads`（`UPLOAD_DIR`可改，不入库） |
| 结构升级 | V1 baseline、V2 indexes、V3 idempotency evidence audit、V4 lost update guards、V5 notification outbox、V6 review reason capacity；`schema_migrations`记录版本、说明、SHA-256与应用时间 |
| 前端开发端口 | 5173（`FRONTEND_PORT`可改） |

## 3 构建与运行

```powershell
# 构建：Maven与JDK 17+
powershell -ExecutionPolicy Bypass -File implementation\build.ps1
# 等价于
cd implementation\backend ; mvn -B package

# 运行：数据库地址与凭据只通过环境变量或未入库配置提供
$env:DB_URL      = 'jdbc:mysql://127.0.0.1:3306/campus?useSSL=false&allowPublicKeyRetrieval=true&characterEncoding=utf8&connectionTimeZone=UTC&serverTimezone=UTC'
$env:DB_USERNAME = '<数据库账号>'
$env:DB_PASSWORD = '<数据库口令>'
java -jar implementation\backend\target\campus-resale-backend.jar

# 健康检查与公开列表（无需登录）
curl.exe http://127.0.0.1:18080/api/health
curl.exe http://127.0.0.1:18080/api/items
```

空库首次启动需提供`BOOTSTRAP_ADMIN_USERNAME`与`BOOTSTRAP_ADMIN_PASSWORD`，或在仅限本地的演示环境设置`DEMO_SEED=true`。数据库首次启动自动建表；常规启动不删库、不覆盖账号与图片。配置项与容器说明见 [backend/README.md](backend/README.md) 与 [.env.example](.env.example)。

`run-local.ps1`同时启动前后端，需要仓库根目录`.env.local`、已构建的前端`dist/index.html`与`frontend/serve.mjs`；前端通过同源代理访问后端API。

## 4 自测

### 4.1 测试环境

| 项目 | 实测值 |
|---|---|
| 测试库 | H2内存库，按测试类独立建库；`MarketMySqlIT`、`RootMySqlReviewIT`需`IT_DB_URL` |
| 测试配置 | `src/test/resources`下无独立固定配置文件，连接参数由用例或环境变量提供 |
| 构建工具 | Maven 3.9.9（本机`%USERPROFILE%\tools\apache-maven-3.9.9`，或用`MAVEN_HOME`/PATH） |
| 漏洞提示 | MySQL集成用例会清空目标测试库业务表，`IT_DB_URL`必须指向一次性测试库 |

### 4.2 执行方式

```powershell
$env:MAVEN_HOME = "$env:USERPROFILE\tools\apache-maven-3.9.9"
$env:Path = "$env:MAVEN_HOME\bin;" + $env:Path
cd implementation\backend
mvn -B test

# 或：构建并校验jar
powershell -ExecutionPolicy Bypass -File implementation\build.ps1
```

### 4.3 实测结果（2026-11-26）

- `mvn -B test`：59个测试，0失败、0错误、0跳过，BUILD SUCCESS。
- `mvn -B -DskipTests package`：BUILD SUCCESS，`campus-resale-backend.jar`为26,702,667字节。
- 独立MySQL空库启动：V1—V6升级全部应用；`GET /api/health`返回200且`schema`为V6；`GET /api/items`返回200；`GET /api/me`返回200并下发CSRF令牌；初始管理员登录返回200；重启后升级全部跳过、管理员不重复创建。
- 临时实例验证后已停止并删除数据目录；未连接本机3306实例或既有数据库。

2026-11-25的V1基线自测记录（43个测试、真实MySQL自测库）保留在Git历史中，不再作为V2的测试结论。

## 本地启动补充

复制implementation/.env.local.example为仓库根目录.env.local并填写数据库及初始管理员；容器使用implementation/.env，二者用途不同。先在implementation/frontend运行npm ci及npm run build，再运行implementation/build.ps1，最后双击implementation/start.cmd。前端serve.mjs由Node运行，静态资源来自dist，/api同源代理到后端。单独启动前端时可使用implementation/scripts/start-frontend.cmd。

## 独立通知服务

主服务在交易事务中把通知写入 notification_outbox。独立通知进程默认每隔 2 秒检查待发和失败记录，锁定后重新检查状态，在同一事务中写入收件箱并标记为 SENT。两个进程共享 MySQL。通知进程停机时，交易可以继续，通知会延迟到达。数据库故障仍会影响交易。

### 启动与检查

- Windows 本地启动沿用上面的构建步骤。start.cmd 启动主服务、通知服务和前端，默认访问 http://127.0.0.1:5173 。通知日志见 .run/notification.log，stop.cmd 停止这三个进程。
- 容器启动时，在 implementation 目录按 .env.example 配置 .env，执行 docker compose up -d --build，再用 docker compose ps 查看四个服务。浏览器访问 http://127.0.0.1:18080 ，前端将 /api 请求转给主服务。两种启动方式默认占用同一个 18080 端口，请选用一种。
- 两种方式均使用同一个后端 JAR。主服务设置 NOTIFICATION_MODE=external，通知服务设置 NOTIFICATION_MODE=worker，轮询间隔由 NOTIFICATION_POLL_MS 控制。单独运行 JAR 且未设置模式时，仍在进程内投递。

### 复验通知补发

1. 在测试环境执行 docker compose stop notification，保留前端、主服务和数据库运行。
2. 使用已认证且积分充足的买家下单，由卖家接单并登记交付，再由买家确认收货。检查订单状态和积分结算，打开收件箱时新通知应仍未出现。
3. 执行 docker compose start notification，等待几个轮询周期后刷新收件箱。核对每个事件的收件人及通知条数，再重启通知服务，确认已送达的通知没有重复出现。
4. 可执行 docker compose logs --tail 50 notification 查看日志，在测试库执行下面的查询核对队列状态。

```sql
SELECT status, COUNT(*) AS total FROM notification_outbox GROUP BY status;
```
