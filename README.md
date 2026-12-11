# Group7 云计算课程项目——协作式任务管理系统

## 项目简介

本项目搭建了一个**基于 Docker Compose 的协作式任务管理平台**，面向个人与团队的日常工作协同场景。系统采用前后端分离的多服务架构，由**前端、后端和数据库**等多个独立服务组成，通过 **Docker Compose**实现服务的统一编排与一键部署。

系统**以任务为核心**组织团队协作，不仅支持任务的创建、分配与状态跟踪，还围绕多人协作提供成员权限管理、任务依赖关系和操作记录等能力。团队成员可以清晰了解任务的创建者、负责人、当前进度及关联关系，并根据各自的权限查看和修改任务，实现从任务分配到完成的全过程管理。

项目旨在构建一个轻量、易部署、支持多人协作的工作管理平台，同时通过容器化部署实现各服务之间的独立运行、协同通信与统一管理。

## 运行环境

| 环境 | 所需软件 |
| --- | --- |
| Windows | Git、Docker Desktop（**已启动**，使用 Linux 容器）、PowerShell 5.1 或 7 |
| macOS | Git、Docker Desktop、终端。可使用 PowerShell 7 运行仓库脚本 |
| Linux 或云服务器 | Git、Docker Engine、Docker Compose 插件。可使用 PowerShell 7 运行仓库脚本 |

使用支持 `--wait` 和 `--wait-timeout` 的 Docker Compose，建议 2.24 或更新版本。首次构建需要访问容器镜像仓库、Maven、npm 和 Ubuntu 软件源。容器部署所用的 Node.js、Java 和 MySQL 由镜像提供。单独调试源码时参照[本地开发指南](docs/local-setup.md)。

按系统安装 Docker。Docker Desktop 已包含 Compose，使用 Linux Docker Engine 时可按官方说明安装 Compose 插件。[Docker Desktop 安装](https://docs.docker.com/get-docker/desktop/) · [Compose 安装](https://docs.docker.com/compose/install/)

## 安装与启动

### 1. 检查 Docker 并获取源码

Windows 和 macOS 用户先打开 Docker Desktop，等待 Docker 引擎启动。Linux 用户先启动 Docker Engine。

```powershell
docker version
docker compose version
git clone --branch main https://github.com/tipsy-lotus/Group7.git
cd Group7
```

`docker version` 同时显示 `Client` 和 `Server` 信息时，说明 Docker 引擎已就绪。

### 2. 首次生成配置

在仓库根目录操作。已有 `.env` 时保留现有文件，直接进入下一步。

#### Windows（PowerShell）

```powershell
.\scripts\init-env.ps1
```

脚本根据 `.env.example` 生成 `.env`，分别生成 MySQL 应用密码、root 密码和 JWT 密钥。

#### Linux / macOS（Bash 或 zsh）

复制配置模板，然后生成三组独立的随机值。

```bash
cp -n .env.example .env
openssl rand -hex 32
openssl rand -hex 32
openssl rand -hex 32
```

用编辑器打开 `.env`，将这三组值分别填入 `DB_PASSWORD`、`MYSQL_ROOT_PASSWORD` 和 `JWT_SECRET`。如果装有 PowerShell 7，也可以运行 `pwsh -File scripts/init-env.ps1` 自动生成配置。`.env` 包含本机凭据，请保留在部署机器上。

### 3. 一键部署

在仓库根目录运行以下命令：

```powershell
docker compose up -d --build --wait --wait-timeout 300
```

命令成功后，在浏览器打开 [http://localhost:8088](http://localhost:8088)。可以用 `docker compose ps` 查看三个服务的状态。如入口端口被占用，在 `.env` 中修改 `APP_PORT`，再运行启动命令并访问新端口。

首次启动使用空数据卷时，MySQL 自动创建默认数据库 `task_manager` 和应用用户，Spring Boot 连接后通过 JPA 创建业务表。账号和任务写入部署主机上的 `mysql_data` 命名卷。

## 架构与源码

```text
浏览器 http://localhost:8088
  → frontend（Nginx + Vue 3，容器端口 80）
    → /api 经 edge 网络转发至 backend:8080（Spring Boot）
      → JDBC 经 data 内部网络连接 db:3306（MySQL）
        → mysql_data 命名卷
```

Compose 按 `db → backend → frontend` 等待依赖健康后启动。默认只发布前端入口。前端与后端通过 `edge` 网络通信，后端和数据库通过内部 `data` 网络通信。

### 主要目录与文件

```text
Group7/
├── compose.yaml                     # 前端、后端与数据库的服务编排
├── .env.example                     # 部署环境变量模板
├── backend/                         # Spring Boot 后端
│   ├── Dockerfile                   # 构建并运行 Java 应用
│   ├── .dockerignore                # 将构建上下文限定为 Maven 配置和源码
│   ├── pom.xml                      # Maven 依赖与构建配置
│   ├── src/main/java/com/backend/
│   │   ├── common/                  # 统一响应封装（Result）
│   │   ├── controller/              # REST API 控制器
│   │   ├── service/                 # 任务、团队和认证的业务逻辑
│   │   ├── repository/              # 数据访问层
│   │   ├── entity/                  # JPA 实体类
│   │   ├── dto/                     # 请求和响应数据传输对象
│   │   ├── config/                  # JWT 拦截、CORS 和密码编码配置
│   │   ├── exception/               # 业务异常和全局异常处理
│   │   └── util/                    # JWT 和权限检查工具
│   ├── src/main/resources/
│   │   └── application.properties  # 数据库、JPA、日志与健康检查配置
│   └── src/test/                    # 后端测试
├── frontend/                        # Vue 3 与 TypeScript 前端
│   ├── Dockerfile                   # 构建 Vue 页面并由 Nginx 提供服务
│   ├── .dockerignore                # 排除本机依赖、构建产物和环境配置
│   ├── nginx/
│   │   └── default.conf             # 静态页面、路由回退和 API 代理配置
│   ├── src/
│   │   ├── api/                     # 认证、任务和团队接口封装
│   │   ├── router/                  # 页面路由和登录状态检查
│   │   ├── types/                   # TypeScript 类型定义
│   │   ├── utils/
│   │   │   └── http.ts              # Axios 实例、JWT 请求头和错误处理
│   │   └── views/
│   │       ├── LoginPage.vue        # 登录页
│   │       ├── RegisterPage.vue     # 注册页
│   │       ├── TasksPage.vue        # 个人任务和团队任务管理页
│   │       ├── MyTeamsPage.vue      # 我的团队列表页
│   │       └── TeamSpacePage.vue    # 团队空间、成员管理和团队任务
│   ├── package.json                 # npm 依赖和开发命令
│   └── package-lock.json            # 锁定依赖版本，供 npm ci 安装
├── scripts/
│   ├── init-env.ps1                 # 首次生成本机 .env
│   ├── check-deployment.ps1         # 检查 Compose 配置和启动条件
│   └── smoke-deployment.ps1         # 验证网页入口、页面回退和 API 转发
└── docs/
    ├── local-setup.md               # 不使用 Docker 的本地开发
    ├── api.md                       # REST API 接口文档
    └── images/                      # 业务操作演示动图
```

[本地开发指南](docs/local-setup.md) · [API 文档](docs/api.md)


## 使用说明

1. 打开页面 `http://localhost:8088`
2. 注册新账号或登录已有账号
   ![alt text](./docs/images/register.gif)
   ![alt text](./docs/images/login.gif)
3. 进入任务管理页，可进行：
   - 创建任务（填写标题、描述、优先级、截止时间等）
   - 编辑或删除任务
   - 筛选、排序、分页浏览任务列表（按状态、优先级筛选，按创建/截止时间排序）
   - 点击任务查看详情及查看/设置依赖关系
   - 添加任务依赖（为个人任务设置前置任务，系统自动检测循环依赖和权限）
   - 删除任务时自动清理所有相关的依赖关系
    ![alt text](./docs/images/createtask.gif)

4. 进入团队管理，可进行：
   - 创建团队（创建者自动成为 Owner）
    ![alt text](./docs/images/createTeam.gif)
   - 查看团队成员列表及其角色
   - 添加成员到团队（按用户名精确搜索）
   - 修改成员角色（Owner/Admin/Member 之间切换，Owner 角色不可修改）
   - 删除成员（仅 Owner 可操作，被删除成员的未完成任务自动设为未分配）
   - 主动离开团队（Member/Admin 成员可离开，Owner 需先解散团队）
   - 解散团队（仅 Owner 可操作，团队解散后所有成员无法再访问）
    ![alt text](./docs/images/addMember_setRole.gif)

5. 在团队中管理任务：
   - 创建团队任务（填写标题、描述、优先级、执行者、截止时间等）
    ![alt text](./docs/images/creatTeamtask.gif)
   - 分配/重新分配任务给团队成员（支持将任务设为未分配状态）
   - 设置团队任务依赖（同一团队内的任务间建立依赖关系，跨团队任务不能依赖）
   - 删除团队任务时自动清理所有前置和后继的依赖关系

