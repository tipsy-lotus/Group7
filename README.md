# 协作式任务管理系统

## 项目简介

本项目搭建了一个**基于 Docker Compose 的协作式任务管理平台**，面向个人与团队的日常工作协同场景。系统采用前后端分离的多服务架构，由**前端、后端和数据库**等多个独立服务组成，通过 **Docker Compose**实现服务的统一编排与一键部署。

系统**以任务为核心**组织团队协作，不仅支持任务的创建、分配与状态跟踪，还围绕多人协作提供成员权限管理、任务依赖关系和操作记录等能力。团队成员可以清晰了解任务的创建者、负责人、当前进度及关联关系，并根据各自的权限查看和修改任务，实现从任务分配到完成的全过程管理。

项目旨在构建一个轻量、易部署、支持多人协作的工作管理平台，同时通过容器化部署实现各服务之间的独立运行、协同通信与统一管理。

## 运行环境

| 环境 | 所需软件 |
| --- | --- |
| Windows | Git、Docker Desktop（已启动，使用 Linux 容器）、PowerShell 5.1 或 7 |
| macOS | Git、Docker Desktop、终端。可使用 PowerShell 7 运行仓库脚本 |
| Linux 或云服务器 | Git、Docker Engine、Docker Compose 插件。可使用 PowerShell 7 运行仓库脚本 |

使用支持 `--wait` 和 `--wait-timeout` 的 Docker Compose，建议 2.24 或更新版本。首次构建需要访问容器镜像仓库、Maven、npm 和 Ubuntu 软件源。容器部署所用的 Node.js、Java 和 MySQL 由镜像提供。单独调试源码时参照[本地开发指南](docs/local-setup.md)。

按系统安装 Docker。Docker Desktop 已包含 Compose，使用 Linux Docker Engine 时可按官方说明安装 Compose 插件。[Docker Desktop 安装](https://docs.docker.com/get-docker/desktop/) · [Compose 安装](https://docs.docker.com/compose/install/)

## 安装与启动

### 1. 检查 Docker 并获取源码

```powershell
docker version
docker compose version
git clone --branch main https://github.com/tipsy-lotus/Group7.git
cd Group7
```

`docker version` 应能显示客户端和引擎信息。

### 2. 首次生成配置

在 PowerShell 中运行以下命令。已有 `.env` 时保留现有文件，直接进入下一步。

```powershell
.\scripts\init-env.ps1
```

脚本根据 `.env.example` 生成 `.env`，分别生成 MySQL 应用密码、root 密码和 JWT 密钥。`.env` 包含本机凭据，已由 Git 忽略。使用 Bash 或 zsh 的读者可按[部署指南](docs/deployment.md#首次配置)生成配置。

### 3. 一键部署

```powershell
docker compose up -d --build --wait --wait-timeout 300
```

命令成功后，在浏览器打开 [http://localhost:8088](http://localhost:8088)。可以用 `docker compose ps` 查看三个服务的状态。如入口端口被占用，在 `.env` 中修改 `APP_PORT`，再运行启动命令并访问新端口。

首次启动使用空数据卷时，MySQL 自动创建默认数据库 `task_manager` 和应用用户，Spring Boot 连接后通过 JPA 创建业务表。账号和任务写入部署主机上的 `mysql_data` 命名卷。其他电脑独立启动一套应用时会创建自己的数据库。用户访问同一台主机上的网站时才共用这套应用数据。

## 架构与源码

```text
浏览器 http://localhost:8088
  → frontend（Nginx + Vue 3，容器端口 80）
    → /api 经 edge 网络转发至 backend:8080（Spring Boot）
      → JDBC 经 data 内部网络连接 db:3306（MySQL）
        → mysql_data 命名卷
```

Compose 按 `db → backend → frontend` 等待依赖健康后启动。默认只发布前端入口。前端与后端通过 `edge` 网络通信，后端和数据库通过内部 `data` 网络通信。

| 路径 | 内容 |
| --- | --- |
| `frontend/` | Vue 页面、路由、TypeScript 类型及请求封装，另含 Nginx 配置和前端 Dockerfile |
| `backend/` | Spring Boot REST API、认证、业务逻辑、JPA 实体和单元测试，另含后端 Dockerfile |
| `compose.yaml`、`.env.example` | 服务编排和环境变量模板 |
| `scripts/` | 环境初始化、配置检查和部署冒烟检查脚本 |
| `docs/` | 部署、非容器开发、接口说明和演示动图 |

[部署与排障指南](docs/deployment.md) · [本地开发指南](docs/local-setup.md) · [前端开发指南](frontend/README.md) · [API 文档](docs/api.md)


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

