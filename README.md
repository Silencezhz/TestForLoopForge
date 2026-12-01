# 用户登录系统（TestForLoopForge）

后台管理系统统一登录入口的**绿地最小可运行实现**：Spring Boot 3.3（Java 17）后端 + React 18（Vite + TypeScript）前端。

- 账号密码登录（BCrypt，cost=10）
- JWT（HS256）无状态会话，默认 2 小时可配置
- 退出即失效（`jti` 落库黑名单）
- 未登录/无效令牌统一 401
- 同账号 5 次失败 / 15 分钟锁定，返回 429
- 登录日志（时间、账号、IP、User-Agent、结果/原因）

## 目录结构

```
backend/    Spring Boot 3 后端（JWT + Spring Security + Flyway + JPA）
frontend/   React 18 + Vite + TypeScript 前端
```

## 环境要求

- JDK 17+
- Maven 3.9+（后端已内置 Maven Wrapper，可直接 `./mvnw`）
- Node.js 18+ / npm

## 后端

### 构建与测试

```bash
cd backend
./mvnw verify          # 单元测试（Surefire）+ 集成测试（Failsafe）
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

测试使用 H2 内存库（`MODE=MySQL`）+ Flyway 同一套迁移脚本，无需本地 MySQL/Docker。

### 运行所需环境变量

| 变量 | 必填 | 默认 | 说明 |
| --- | --- | --- | --- |
| `AUTH_JWT_SECRET` | **是** | 无 | JWT HS256 密钥，≥32 字节；缺失/过短启动失败 |
| `AUTH_JWT_TTL_SECONDS` | 否 | `7200` | 令牌有效期（秒） |
| `AUTH_MAX_FAILURES` | 否 | `5` | 锁定阈值 |
| `AUTH_LOCK_MINUTES` | 否 | `15` | 锁定/统计窗口（分钟） |
| `AUTH_BCRYPT_COST` | 否 | `10` | BCrypt 强度（不得低于 10） |
| `DB_URL` / `DB_USERNAME` / `DB_PASSWORD` | 生产 | MySQL 默认连接串 | 运行库数据源 |
| `APP_CORS_ALLOWED_ORIGINS` | 否 | `http://localhost:5173` | 跨域白名单 |
| `APP_TRUST_FORWARDED_HEADERS` | 否 | `false` | 是否信任 `X-Forwarded-For` |
| `APP_BOOTSTRAP_ADMIN_USERNAME` / `APP_BOOTSTRAP_ADMIN_PASSWORD` | 仅 dev/test | `admin` / dev 回退 `Admin@123456` | 开发种子账号 |

> 密钥必须来自环境变量，代码与配置中不内置生产密钥；仅 `application-test.yml` 含一个测试专用密钥。

### 开发账号（仅 dev/test Profile）

| 用户名 | 密码 | 说明 |
| --- | --- | --- |
| `admin` | `Admin@123456` | 仅本地开发种子；生产不写入、不使用默认口令 |

`dev` Profile 未设置 `APP_BOOTSTRAP_ADMIN_PASSWORD` 时回退到 `Admin@123456` 并打印告警；生产 Profile 不创建默认账号。

## 前端

```bash
cd frontend
npm install
npm run dev          # Vite 开发服务器（代理 /api -> http://localhost:8080）
npm test             # Vitest + React Testing Library
npm run build        # 生产构建（输出 dist/）
```

前端登录态：`记住我` 勾选存 `localStorage`，否则 `sessionStorage`；所有请求经统一 Axios 拦截器附加 `Authorization: Bearer <token>`，收到非登录接口的 401 时清理登录态并跳转 `/login`。

## 接口一览

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，成功 200 返回 `{token, expiresIn, user}` |
| POST | `/api/auth/logout` | 退出，成功 204 |
| GET | `/api/auth/me` | 当前用户信息，成功 200 |

错误码：`AUTH_BAD_REQUEST`(400)、`AUTH_INVALID_CREDENTIALS`(401)、`AUTH_UNAUTHORIZED`(401)、`AUTH_TOO_MANY_ATTEMPTS`(429)、`AUTH_INTERNAL_ERROR`(500)。

## 数据表

`sys_user`、`login_log`、`auth_token_blacklist`、`login_lock`，由 `backend/src/main/resources/db/migration/V1__init_auth_tables.sql` 管理（MySQL 8 / H2 2.x 双库兼容）。

## 安全说明

- 密码仅以 BCrypt 哈希存储，不落明文、不回显、不写日志。
- 账号不存在时执行等成本哑哈希，降低时间侧信道枚举。
- 登录失败统一文案，不泄露账号存在性；不存在账号同样计数锁定。
- 生产必须 HTTPS；认证响应 `Cache-Control: no-store`。
