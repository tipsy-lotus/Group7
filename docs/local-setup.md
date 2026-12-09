# 本地运行配置

本仓库以原 Group7 项目为基础开展 Docker Compose 课程项目。本文介绍不使用容器的本地启动方式；Compose 配置及 B/C 接入要求见 [部署说明](deployment.md)。根目录 `.env` 供 Compose 读取，直接运行 Maven 时不会自动加载该文件，仍需按本文设置终端环境变量。

## 环境

- Java 17，Maven Wrapper 或 Maven 3.9+
- Node.js 20.19+（20.x）或 22.12+，npm
- MySQL 8.x，预先创建 `task_manager` 数据库及拥有该库权限的应用用户

数据库表由现有 JPA `ddl-auto=update` 配置维护。只在独立开发数据库上运行，不要直接连接生产数据库。

## 后端

在启动后端的同一个 PowerShell 窗口中配置环境变量：

```powershell
$env:DB_URL = 'jdbc:mysql://localhost:3306/task_manager?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf-8'
$env:DB_USERNAME = 'task_manager'
$env:DB_PASSWORD = '<替换为你的数据库密码>'
$env:JWT_SECRET = '<替换为独立生成的至少32字节随机密钥>'
cd backend
.\mvnw.cmd spring-boot:run
```

`DB_PASSWORD` 和 `JWT_SECRET` 没有内置默认值，启动前必须设置。不要把真实值提交到仓库。可用下面的命令直接为当前终端生成随机 JWT 密钥：

```powershell
$jwtBytes = New-Object byte[] 32
$jwtRng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$jwtRng.GetBytes($jwtBytes)
$jwtRng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($jwtBytes)
```

后端默认监听 `http://localhost:8080`。更换 JWT 密钥会使旧登录令牌失效。

## 前端

在另一个终端进入 `frontend`，执行：

```powershell
npm ci
npm run dev
```

前端默认使用 `http://localhost:5173`，当前 API 地址为 `http://localhost:8080/api`。后续容器化阶段再调整为统一代理入口。

## 迁移说明

此仓库迁移原项目的提交历史、功能分支和 `v1.0` 标签，保留原提交作者、提交者、时间、说明及父提交关系。历史中的数据库凭据、JWT 密钥和运行日志已清理，因此相关提交 SHA 发生变化，原签名不再适用。业务源码、测试、依赖锁文件和文档保留。

`main` 在原 `feature/tests-validation` 分支历史上增加一次迁移配置整理提交。`master` 对应原远程 master 的最新位置，`archive/local-master` 保留原本地 master 的较早位置。后续开发以 `main` 为起点建立功能分支。

迁移整理将数据库配置及 JWT 密钥改为环境变量，更新仓库地址和运行说明，排除日志和本机编辑器配置，没有改造现有业务逻辑。构建、接口及 Compose 部署验证由后续开发任务完成。
