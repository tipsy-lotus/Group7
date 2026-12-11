# 不使用 Docker 的本地开发

本指南用于在宿主机上分别启动 MySQL、Spring Boot 和 Vite，适合开发调试。使用容器运行整套应用时，参照 [Docker Compose 部署指南](deployment.md)。直接运行 Maven 时，在终端设置数据库和 JWT 环境变量。根目录的 `.env` 由 Compose 读取。

## 环境

- Java 17，Maven Wrapper 或 Maven 3.9+
- Node.js 24 和 npm，与前端构建镜像一致
- MySQL 8.x，预先创建 `task_manager` 数据库及拥有该库权限的应用用户

手动启动的后端连接 `DB_URL` 指定的数据库，默认主机为 `localhost:3306`。宿主机开发环境需先创建数据库并授予应用账号访问权限，JPA 通过 `ddl-auto=update` 维护业务表。Compose 的 MySQL 使用自己的命名卷和内部网络，两种模式的数据由各自的数据库保存。

## 后端

在启动后端的同一个 PowerShell 窗口中配置环境变量：

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/task_manager?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf-8'
$env:DB_USERNAME = 'task_manager'
$env:DB_PASSWORD = '<替换为你的数据库密码>'
$env:JWT_SECRET = '<替换为独立生成的至少32字节随机密钥>'
```

`DB_PASSWORD` 和 `JWT_SECRET` 没有内置默认值，启动前必须设置。不要把真实值提交到仓库。可用下面的命令直接为当前终端生成随机 JWT 密钥：

```powershell
$jwtBytes = New-Object byte[] 32
$jwtRng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$jwtRng.GetBytes($jwtBytes)
$jwtRng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($jwtBytes)
```

设置好环境变量后，在同一个终端启动后端：

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

在 macOS 或 Linux 上，可以用当前 shell 的 `export` 设置上述变量，再进入 `backend/` 执行 `./mvnw spring-boot:run`。

后端默认监听 `http://localhost:8080`。更换 JWT 密钥会使旧登录令牌失效。

## 前端

在另一个终端进入 `frontend`，执行：

```powershell
npm ci
npm run dev
```

浏览器默认访问 [http://localhost:5173](http://localhost:5173)。前端发送同源的 `/api` 请求，由 Vite 转发到 `http://localhost:8080` 并保留 `/api` 前缀。通过 Compose 部署时，浏览器访问默认入口 [http://localhost:8088](http://localhost:8088)，由 Nginx 转发 API。

## 迁移说明

此仓库迁移原项目的提交历史、功能分支和 `v1.0` 标签，保留原提交作者、提交者、时间、说明及父提交关系。历史中的数据库凭据、JWT 密钥和运行日志已清理，因此相关提交 SHA 发生变化，原签名不再适用。业务源码、测试、依赖锁文件和文档保留。

迁移时，`main` 以原 `feature/tests-validation` 分支为基础整理配置。`master` 和 `archive/local-master` 保留原项目的历史。当前 `main` 已集成 Docker Compose 编排和前后端容器化，后续开发从最新 `main` 创建任务分支。

迁移时将数据库配置及 JWT 密钥改为环境变量。Compose 通过这些变量连接容器化的 MySQL，非容器开发则由开发者指定本地连接。
