# Docker Compose 部署与排障

`main` 包含三服务编排、前后端镜像构建配置和冒烟脚本。系统依赖、快速启动和业务操作入口见[项目 README](../README.md)。以下命令在包含 `compose.yaml` 的仓库根目录执行。

## 服务与网络

| 服务 | 构建或镜像 | 启动与通信 |
| --- | --- | --- |
| `db` | 默认使用 `mysql:8.4` | 在 `data` 内部网络监听 3306。健康检查使用应用账号，经 TCP 连接默认数据库并执行 `SELECT 1` |
| `backend` | `backend/Dockerfile` 使用 Maven 和 Java 17 构建，运行镜像包含 `curl` | 在 MySQL 健康后启动，在 8080 提供 API。Actuator 的 `/actuator/health` 包含数据库连接检查 |
| `frontend` | `frontend/Dockerfile` 用 Node.js 24 打包 Vue，由 Nginx Alpine 镜像提供静态文件 | 在后端健康后启动。默认将宿主机 `127.0.0.1:8088` 映射到容器 80，`/healthz` 用于 Nginx 探测 |

Nginx 通过 `edge` 网络把 `/api/...` 转发到 `backend:8080`，保留路径和查询参数。Vue Router 的页面路径由 Nginx 回退到 `index.html`。后端通过 `data` 网络连接 `db:3306`。后端和数据库的端口留在容器网络中。

## 首次配置

PowerShell 用户在根目录执行 `.\scripts\init-env.ps1`。脚本创建 `.env` 并生成三组独立的随机凭据。已有 `.env` 时沿用现有配置。

Linux 或 macOS 使用 PowerShell 7 时可以运行 `pwsh -File scripts/init-env.ps1`。使用 Bash 或 zsh 时，可在根目录复制模板，再用编辑器填写 `.env`：

```bash
cp -n .env.example .env
openssl rand -hex 32
```

运行随机值命令三次，分别填写 `DB_PASSWORD`、`MYSQL_ROOT_PASSWORD`、`JWT_SECRET`。`.env` 和凭据保留在部署主机上。

| 配置项 | 默认值或约束 |
| --- | --- |
| `COMPOSE_PROJECT_NAME` | `group7`，决定容器、网络和卷的命名。首次部署后保持稳定，以便复用原数据卷 |
| `APP_BIND_ADDRESS`、`APP_PORT` | `127.0.0.1` 和 `8088` |
| `MYSQL_IMAGE` | `mysql:8.4` |
| `DB_NAME`、`DB_USERNAME` | 两项均为 `task_manager`。应用使用普通 MySQL 用户 |
| `DB_PASSWORD`、`MYSQL_ROOT_PASSWORD` | 必填。应用密码同时映射为 MySQL 容器的 `MYSQL_PASSWORD` 和后端的 `DB_PASSWORD` |
| `JWT_SECRET` | 必填，至少 32 个 UTF-8 字节。修改后已有登录令牌失效 |

Compose 生成后端的 `DB_URL`，地址为 `db:3306`，库名取自 `DB_NAME`。同名终端环境变量优先于 `.env`。检查配置时使用 `docker compose config --quiet`，避免输出展开后的凭据。

## 启动、检查与停止

```powershell
.\scripts\check-deployment.ps1 -ReadyToStart
docker compose up -d --build --wait --wait-timeout 300
docker compose ps
.\scripts\smoke-deployment.ps1
```

一键启动命令负责构建镜像、启动三个服务并等待健康检查。启动前脚本检查配置、构建文件和 Linux 引擎。冒烟脚本通过统一入口检查 `/healthz`、首页、直接打开 `/tasks` 的页面回退，以及未登录请求 `/api/tasks` 时由 Spring Boot 返回的 JSON 401。修改入口端口后，用 `-BaseUrl http://127.0.0.1:新端口` 调整脚本的目标地址。Linux 或 macOS 可通过 `pwsh -File scripts/smoke-deployment.ps1` 运行。

从浏览器继续验证注册、登录、创建个人任务和团队任务。验证持久化时，记录一条任务，再执行：

```powershell
docker compose down
docker compose up -d --wait --wait-timeout 300
```

再次登录，原任务应仍可查询。日常运维可以使用 `docker compose stop` 暂停服务，或用 `docker compose down` 删除容器和网络并保留数据卷。`docker compose down -v` 会删除数据库卷和数据。

### 数据位置与访问

MySQL 在空卷首次启动时创建库和应用用户，后端通过 JPA 的 `ddl-auto=update` 建立或更新业务表。数据库目录 `/var/lib/mysql` 挂载到 `mysql_data` 命名卷，默认卷名为 `group7_mysql_data`。

同一部署的用户共用该数据卷，用户能访问的内容由账号和团队权限决定。在不同机器分别部署时，各自维护独立的数据卷。更换 Compose 项目名会使用另一套卷。已有卷内的账号密码应通过 MySQL 管理命令变更，并同步更新后端配置。

局域网展示时可以在 `.env` 中把 `APP_BIND_ADDRESS` 改为 `0.0.0.0`，重跑启动命令，再按宿主机防火墙配置开放前端端口。同一局域网内的浏览器访问 `http://部署主机的局域网IP:8088`。如部署到 Linux 云服务器，可沿用同一套 Compose 配置。需要公网访问时，可在前端入口上游配置域名、HTTPS 和反向代理，并按所在环境配置入站规则。

## 排障

```powershell
docker compose ps --all
docker compose logs --tail 100 db backend frontend
docker compose logs -f backend
```

| 现象 | 检查 |
| --- | --- |
| 提示缺少 `DB_PASSWORD`、`MYSQL_ROOT_PASSWORD` 或 `JWT_SECRET` | 确认根目录有 `.env`，检查三个字段是否有值以及终端是否设置了同名变量 |
| 显示找不到 `docker` 或无法连接引擎 | 打开 Docker Desktop 并使用 Linux 容器，或启动服务器上的 Docker Engine。安装后可重开终端再查 `docker version` |
| 找不到 Dockerfile | 确认使用已集成前后端容器化的最新 `main`，并在项目根目录运行 |
| 基础镜像拉取超时，或镜像源返回 404 | 检查网络、代理及镜像加速源能否访问相应的官方镜像。冷构建还需下载 Maven、npm 和 Ubuntu 软件包 |
| `db` 为 `unhealthy` | 查看初始化日志，确认应用账号、数据库名称和旧卷中的密码一致 |
| `backend` 为 `unhealthy` | 查看后端日志，确认数据库健康、环境变量正确且 Actuator 可运行 |
| 页面请求 API 返回 `502` | 检查后端是否健康、Nginx 和后端是否连接到 `edge`、代理目标是否为 `backend:8080` |
| 页面入口端口冲突 | 修改 `.env` 中的 `APP_PORT` 并重新启动，浏览器和冒烟脚本改用新端口 |
| 重启后看不到旧任务 | 确认项目名、数据卷和连接库与前一次部署一致 |

`depends_on` 的健康条件控制启动次序。`unless-stopped` 在进程退出时让 Docker 重启容器。服务单纯变为 `unhealthy` 时，应查看日志和依赖状态。Compose 配置的标准输出日志轮转为每文件 10 MB、最多 3 个，后端自行写入的日志文件由应用处理。
