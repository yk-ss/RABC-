# KeTi 后台管理系统

基于 Spring Boot + Vue 3 的 RBAC 权限管理系统，支持 JWT 认证与 AI 助手。

## 1. 前端 / 后端目录划分

### 后端（Java / Spring Boot）
- `src/`：后端源码
  - `src/main/java/com/example/keti/`：业务代码
  - `src/main/resources/`：配置与SQL等资源
  - `src/test/`：测试代码
- `pom.xml`：后端 Maven 依赖与构建配置
- `mvnw`、`mvnw.cmd`、`.mvn/`：Maven Wrapper
- `target/`：后端编译产物（可删除，运行时会重新生成）

### 前端（Vue 3 / Vite）
- `web/`：前端工程根目录
  - `web/src/`：前端源码
  - `web/package.json`：前端依赖与脚本
  - `web/package-lock.json`：前端依赖锁定
  - `web/node_modules/`：前端依赖安装目录（可删除，重新安装可恢复）

### IDE / 本地环境文件（不参与业务逻辑）
- `.idea/`：IntelliJ 工程配置（可按需保留）
- `.vscode/`：VSCode/Cursor 配置（可按需保留）
- `keti.iml`：IDE 模块文件（可按需保留）
- `effective-settings`、`HELP.md`：辅助文件（可按需保留）

## 2. 技术栈

### 后端
- Spring Boot 3.3.4
- Java 17
- Spring Security 6 + JWT
- Spring Data JPA + MySQL
- Redis
- OpenAI 兼容 API（DeepSeek）

### 前端
- Vue 3.5 + TypeScript
- Vite 6
- Vue Router 4
- Pinia 3
- Axios

## 3. 当前主要功能

- 用户 / 角色 / 菜单 / 系统 / 项目等后台管理
- JWT 登录认证与权限访问控制
- AI 助手会话管理
  - 历史会话
  - 消息发送/删除
  - 头像自定义（localStorage）
  - AI 打字中动效
  - 消息复制

## 4. 聊天页本次增强（已完成）

1. AI 头像由文本 `DS` 升级为 DeepSeek 风格 SVG 图标。
2. 用户头像支持上传并本地缓存（`localStorage`）。
3. 聊天页新增“更换头像”入口。
4. AI 回复支持“打字中”动效。
5. 每条消息支持复制。
6. 头像位置调整：
   - AI 头像位于 AI 消息框左上方；
   - 用户头像位于用户消息框右上方。
7. 用户发送后消息立即显示在对话区（乐观更新），无需等待 AI 返回后再一起展示。

## 5. 项目结构（精简视图）

```text
keti/
├── src/                     # 后端代码（Spring Boot）
│   ├── main/java/com/example/keti/
│   ├── main/resources/
│   └── test/
├── web/                     # 前端代码（Vue3 + Vite）
│   ├── src/
│   ├── package.json
│   └── package-lock.json
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

## 6. 可安全清理建议（不影响功能）

> 下列目录/文件删除后不影响系统功能，后续可自动再生成或仅影响本地IDE体验。

- `target/`（后端构建产物）
- `web/node_modules/`（前端依赖安装目录）
- 根目录 `node_modules/`（当前仓库并非前端根项目，该目录通常是误装，可清理）
- `.idea/`、`.vscode/`、`keti.iml`（仅IDE工程设置）

## 7. 快速开始

### 环境要求
- JDK 17+
- Node.js 18+
- MySQL 8.0+
- Redis 6.0+

### 后端启动

```bash
# 开发启动
./mvnw spring-boot:run

# 打包运行
./mvnw clean package
java -jar target/keti-0.0.1-SNAPSHOT.jar
```

后端默认地址：`http://localhost:8080`

### 前端启动

```bash
cd web
npm install
npm run dev
```

前端默认地址：`http://localhost:5173`

## 8. 数据库配置

修改 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/keti?useSSL=false&serverTimezone=Asia/Shanghai
    username: your_username
    password: your_password
```

## 9. 常见问题

1. AI 聊天返回 400：检查 `app.ai.api-key` 是否有效。
2. Redis 连接失败：确认 Redis 服务已启动。
3. 前端依赖缺失：进入 `web/` 执行 `npm install`。
"# RABC-" 
