# 三服务部署约定与启动说明

## 当前交付范围

A 维护根目录 `compose.yaml`、`.env.example`、`scripts/` 下的配置辅助脚本及本文。配置定义了 `db → backend → frontend` 的健康依赖、网络隔离、持久化卷、重启策略和日志轮转。

**当前尚不能执行完整三服务部署。** B/C 的 Dockerfile、健康接口和前端代理还未实现。下文将“现在可做的配置准备”和“接入后可执行的启动验收”分开列出；配置解析通过不代表镜像可构建、接口可用或业务验证通过。

## 服务与网络约定

| 项目 | 固定约定 | 负责人 |
|---|---|---|
| 服务名 | `frontend`、`backend`、`db`；容器间通过服务名解析，不硬编码容器 IP | A |
| 对外入口 | `http://127.0.0.1:8088`；只发布前端 80 端口 | A |
| 前端 | Nginx 在容器内监听 `0.0.0.0:80`；托管 Vue 正式构建产物 | C |
| 后端 | Spring Boot 在容器内监听 `0.0.0.0:8080`；保留 `/api` 前缀 | B |
| 数据库 | MySQL 在容器内监听 3306；后端使用 `db:3306`，数据库/用户名默认 `task_manager` | D、B |
| 网络 `edge` | 前端与后端加入；默认实体名 `group7_edge` | A |
| 网络 `data` | 后端与数据库加入，`internal: true`；前端不加入；默认实体名 `group7_data` | A |
| 数据卷 | `mysql_data` 挂载到 `/var/lib/mysql`，默认实体名 `group7_mysql_data` | A、D |

后端和数据库均不发布宿主机端口，避免与本机 8080/3306 冲突。浏览器请求 `/api/...`，由 Nginx 转发到 `http://backend:8080/api/...`；浏览器自身不能使用 `backend`、`db` 这些容器 DNS 名称。

没有指定 `container_name`。Compose 按项目名管理资源，可用不同项目名和入口端口启动独立测试环境。更改项目名会使用另一套数据卷，旧卷仍在，但新环境看不到旧数据。

## 文件与模块接入约定

```text
Group7/
├── compose.yaml                 A：三服务编排
├── .env.example                 A：可提交的配置模板
├── .env                         本机生成，Git 忽略，不提交
├── scripts/
│   ├── init-env.ps1              A：生成本地随机凭据，不覆盖已有配置
│   └── check-deployment.ps1      A：检查配置，或进一步检查启动前提
├── backend/
│   ├── Dockerfile               B：待新增；构建上下文为 backend/
│   └── .dockerignore            B：待新增；排除 target、日志和本机配置
├── frontend/
│   ├── Dockerfile               C：待新增；构建上下文为 frontend/
│   ├── .dockerignore            C：待新增；排除 node_modules、dist 等
│   └── nginx/default.conf       C：建议位置，由 Dockerfile 复制到镜像
└── docs/
    ├── deployment.md            A：本文
    └── local-setup.md            非容器开发说明
```

| 待接入产物 | 必须满足的接口 | 验收方式 |
|---|---|---|
| B：后端镜像 | Java 17；读取现有 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`；运行镜像含 `curl`；不绑定 127.0.0.1 | `docker compose build backend`；容器内探测健康接口 |
| B：健康接口 | 建议 Spring Boot Actuator `GET /actuator/health`，无需 JWT；数据库不可连接时返回非 2xx；不暴露数据库连接详情 | 正常返回 HTTP 200；数据库不可用时返回 503 或其他失败状态 |
| C：前端镜像 | Nginx 监听 80，运行镜像含 `wget`；配置静态 `GET /healthz` 返回 200 | `docker compose build frontend`；健康状态 healthy |
| C：API 和页面 | Axios 使用相对 `/api`；代理保留 `/api` 前缀，目标 `backend:8080`；SPA 路由刷新回退 `index.html` | 从统一入口注册、登录；刷新任务页无 404 |
| D：数据库 | 默认使用 `mysql:8.4`，后续确认具体版本；官方镜像首次创建库和普通用户；当前由后端 JPA `update` 建表 | 空卷启动后可注册并创建任务；重建容器后数据保留 |

Compose 直接把当前后端需要的配置传入环境变量；数据库密码在数据库服务中映射为 `MYSQL_PASSWORD`，在后端中映射为 `DB_PASSWORD`。数据库初始化暂不挂载额外 SQL，避免与 JPA 双重建表。D 后续如要增加建表或演示数据脚本，先与 B 确定唯一的初始化责任，再与 A 调整挂载和文档。

## 环境变量约定

| 变量 | 模板默认值 | 说明 |
|---|---|---|
| `COMPOSE_PROJECT_NAME` | `group7` | 决定容器、网络和卷的项目命名；使用期间保持稳定 |
| `APP_BIND_ADDRESS` | `127.0.0.1` | 默认仅本机访问；局域网演示可改为 `0.0.0.0`，再通过本机 LAN IP 访问，并配置防火墙 |
| `APP_PORT` | `8088` | 唯一宿主机入口端口；冲突时修改此值 |
| `MYSQL_IMAGE` | `mysql:8.4` | 数据库镜像版本；勿直接对已有数据卷切换不兼容版本 |
| `DB_NAME` | `task_manager` | 使用字母、数字、下划线；后端和 MySQL 共用 |
| `DB_USERNAME` | `task_manager` | 应用普通用户，不能填 `root` |
| `DB_PASSWORD` | 空，必须设置 | 应用数据库密码；脚本生成 32 字节随机值的 64 位十六进制表示 |
| `MYSQL_ROOT_PASSWORD` | 空，必须设置 | 仅传给数据库容器；与应用密码分别生成 |
| `JWT_SECRET` | 空，必须设置 | 至少 32 个 UTF-8 字节；脚本生成 64 位十六进制字符串 |

`DB_URL` 由 Compose 根据数据库服务名和 `DB_NAME` 生成，不在模板中开放旧 RDS 地址。容器端口 80/8080/3306 固定，宿主机入口端口可变。

Compose 的必填检查拒绝空密码和空密钥，但不会判断手填密码强度或 JWT 字节长度。优先使用生成脚本。终端同名环境变量的优先级高于 `.env`；若此前手动运行过后端，请检查终端是否残留 `DB_PASSWORD`、`JWT_SECRET` 等值，避免连接了错误配置。[Compose 变量说明](https://docs.docker.com/compose/how-tos/environment-variables/variable-interpolation/)

## 现在可以完成的配置准备

在仓库根目录执行，PowerShell 5.1/7 均可：

```powershell
.\scripts\init-env.ps1
```

脚本从模板创建 `.env`，分别生成数据库普通用户密码、root 密码及 JWT 密钥，不打印值，不覆盖已有 `.env`。如已生成，直接编辑非敏感参数即可。不要把 `.env`、展开后的完整配置或密码截图提交到仓库。

已安装 Docker CLI 和 Compose 时运行：

```powershell
.\scripts\check-deployment.ps1
# 或仅检查配置，不打印包含密码的展开结果：
docker compose --env-file .env config --quiet
```

模板中的密码是空值，直接用 `.env.example` 验证会按预期报必填变量错误。配置检查不需要运行 Docker Engine，也不需要 B/C 的 Dockerfile；真正构建时才会读取 Dockerfile。

## B/C 接入后的启动与验收

前提：安装 Docker Engine 或 Docker Desktop（Linux containers 模式），Compose 2.24+；网络能获取 MySQL 镜像、前后端构建基础镜像及 Maven/npm 依赖。首次部署有下载和构建时间，不能与已有镜像的启动耗时混算。

确认 B/C 已完成上面的接入表，再执行：

```powershell
.\scripts\check-deployment.ps1 -ReadyToStart
docker compose --env-file .env up -d --build --wait --wait-timeout 300
docker compose ps
```

`-ReadyToStart` 额外检查 Dockerfile 是否存在和 Linux 引擎是否可用；它不会证明镜像内工具、接口和代理已经正确实现，最终以构建、健康检查及业务验收为准。

默认访问 `http://127.0.0.1:8088`，完成“注册→登录→创建个人任务→创建团队及团队任务”。随后验证持久化：

```powershell
# 先在页面创建一条容易识别的任务，再执行：
docker compose down
docker compose up -d --wait --wait-timeout 300
```

再次登录应能看到原任务。普通 `down` 保留命名卷；`down -v` 会删除本项目卷及其中的数据，只能在明确需要销毁测试数据时使用。此处验收不执行删卷操作。

MySQL 的初始化环境变量只作用于空数据目录。已有卷时，仅修改 `.env` 不会同步修改库内用户密码；应通过数据库管理流程修改凭据并同步后端配置。不要为解决密码问题直接删除已有数据卷。[MySQL 官方镜像说明](https://hub.docker.com/_/mysql/)

## 健康检查和重启行为

启动顺序为数据库健康后启动后端、后端健康后启动前端。数据库探测使用普通用户经 TCP 执行 `SELECT 1`，覆盖库与用户初始化；后端探测覆盖应用和数据库就绪；前端探测只覆盖 Nginx，因此页面业务链路仍需另测。[Compose 启动依赖](https://docs.docker.com/compose/how-tos/startup-order/)

各服务使用 `unless-stopped`：进程退出时可由 Docker 重启，人工停止后保持停止。**单纯变为 unhealthy 不会自动触发该策略重启**。`depends_on` 的健康条件用于启动编排，不代表运行中持续级联管理；依赖项的 `restart: true` 用于明确的 Compose 重启/更新操作。[Compose 服务配置](https://docs.docker.com/reference/compose-file/services/)

数据库冷启动预留 60 秒初始宽限和 12 次重试；后端同样给出宽限；前端启动更快。Docker 标准输出日志轮转为每文件 10 MB、3 个文件，使用 `docker compose logs` 查看。应用自己写入容器文件系统的日志不受此轮转设置控制，B 后续应优先采用控制台日志。

## 常用操作和故障定位

```powershell
docker compose ps --all
docker compose logs --tail 100 db backend frontend
docker compose logs -f backend
docker compose restart backend
docker compose stop
docker compose down
```

| 现象 | 优先检查 |
|---|---|
| 提示 `Set ... in .env` | 是否生成 `.env`，必填变量是否为空，终端是否有同名覆盖值 |
| 找不到 Dockerfile | B/C 产物尚未接入，按接入表补齐 |
| Docker Engine 不可达 | Docker Desktop 是否启动，是否为 Linux containers 模式 |
| db unhealthy | 数据库初始化日志；旧卷密码是否与当前配置一致；普通用户名不能是 root |
| backend unhealthy | 镜像中有无 curl，Actuator 是否存在且无需 JWT，数据库是否可连接 |
| frontend unhealthy 或 API 502 | 镜像中有无 wget，`/healthz` 是否返回 200，Nginx 代理服务名和端口是否正确 |
| 页面能打开但接口仍请求 localhost:8080 | C 尚未把 Axios 地址改为相对 `/api`，修改后重新构建 |
| 冷启动超过等待时间 | 查看各服务状态和日志，确认是初始化较慢还是配置错误，再决定是否加长等待 |
| 看起来数据丢失 | 是否更换了项目名、误加 `-v`，或切换到另一套卷；先检查 `docker volume ls` |

停用服务不会自动清除 `.env`。保留原凭据与数据卷的对应关系，才能继续使用已有数据库。

## 本轮验证记录

2026-12-09，使用 Docker 官方 Compose v5.8.1 Windows 独立程序（已核对发布的 SHA-256）完成以下检查；该验证工具保存在仓库之外，不作为项目依赖提交：

- `config` 成功解析三服务配置，健康依赖、内部网络、唯一对外端口及数据卷命名符合约定。
- 分别清空三个必填凭据，均在部署前失败；空凭据模板同样按预期拒绝。
- 修改项目名、入口端口、绑定地址和库名后，展开配置及数据卷名称一致更新。
- 包含美元符、井号和引号的测试密码在服务环境变量映射中保留；容器健康探测变量未被提前展开。
- 初始化脚本生成互不相同的随机值；二次运行拒绝覆盖，原文件哈希不变；`.env` 已被 Git 忽略。
- 两个 PowerShell 脚本通过语法解析；启动前检查明确报告本机缺少 Docker CLI。

本轮只验收 A 的配置与接入约定。当前机器没有可用的 Docker 引擎，B/C 接入文件也尚未完成，因此**未执行镜像构建、三服务启动、真实健康探测或持久化业务验收**；这些检查将在 B/C/D 接入后按上文执行。
