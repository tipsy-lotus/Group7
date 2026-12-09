# Group7 云计算与虚拟化技术课程项目

## 项目简介

**选题 12：基于 Docker Compose 构建多服务微服务应用的容器编排平台。**

本项目以已有的 Group7 任务管理系统为业务基础，将 Vue 前端、Spring Boot 后端和 MySQL 数据库组织为三个独立服务，目标是通过 Docker Compose 统一完成构建、启动、停止和状态检查，并验证服务通信、启动依赖及数据持久化。

原项目提供用户认证、个人任务、团队协作和权限控制等业务功能。本次课程项目重点是容器化改造、服务编排与部署验证；当前后端仍为一个 Spring Boot 应用，采用“前端＋后端＋数据库”的多服务部署结构。

## 当前进度

| 模块 | 状态 | 内容 |
|---|---|---|
| 业务系统 | 已有代码基础 | 前后端源码、接口文档、业务测试及原功能演示素材 |
| Compose 编排 | 配置已完成 | 三服务定义、网络、健康依赖、重启策略、数据卷和日志轮转 |
| 环境配置与文档 | 已完成 | 配置模板、随机凭据生成脚本、部署检查脚本和模块接入约定 |
| 后端容器化 | 待接入 | Dockerfile、构建排除规则、健康接口及镜像内探测工具 |
| 前端容器化 | 待接入 | Dockerfile、Nginx 托管与代理、相对 API 地址及健康探测 |
| 部署与数据验证 | 待执行 | 空库初始化、三服务启动、业务链路、容器重建及持久化验收 |

**当前已通过 Compose 配置解析和配置脚本检查，尚未完成镜像构建及三服务实际运行验证。** 完整启动需要先接入前后端容器化产物，并准备可用的 Docker 引擎。详细接入条件见 [部署约定与启动说明](docs/deployment.md)。

## 目标部署架构

```text
浏览器 http://127.0.0.1:8088
          │
          ▼
frontend：Nginx + Vue 静态页面，容器端口 80
          │ /api 请求代理，edge 网络
          ▼
backend：Spring Boot，容器端口 8080
          │ JDBC 连接 db:3306，data 内部网络
          ▼
db：MySQL，容器端口 3306
          │
          ▼
mysql_data：持久化数据卷
```

| 服务 | 技术与职责 | 端口约定 |
|---|---|---|
| `frontend` | Vue 3、TypeScript、Vite；计划使用 Nginx 托管页面并代理 API | 容器 80，默认映射本机 `127.0.0.1:8088` |
| `backend` | Spring Boot、Java 17、JPA、JWT；处理业务接口与数据访问 | 容器 8080，不发布宿主机端口 |
| `db` | MySQL；保存用户、团队、任务和日志等业务数据 | 容器 3306，不发布宿主机端口 |

编排配置按 `db → backend → frontend` 等待依赖健康后启动服务。前后端加入 `edge` 网络，后端和数据库加入 `data` 内部网络，数据库文件挂载到命名卷。上述结构和探测接口需与前后端镜像共同完成运行验收。

## 仓库结构

```text
Group7/
├── compose.yaml                 三服务编排配置
├── .env.example                 可提交的环境变量模板
├── backend/                     Spring Boot 业务源码、测试和 Maven 配置
├── frontend/                    Vue 页面、请求封装和前端构建配置
├── scripts/
│   ├── init-env.ps1              生成本机 .env，不覆盖已有配置
│   └── check-deployment.ps1      检查 Compose 配置和启动前提
└── docs/
    ├── deployment.md            服务约定、接入要求、启动与排障说明
    ├── local-setup.md           非容器方式的本地运行配置
    ├── api.md                   业务接口文档
    └── images/                  原业务功能演示素材
```

前后端 `Dockerfile`、`.dockerignore` 及前端 Nginx 配置尚待新增，位置与接口要求已在部署文档中约定。

## 开始使用

### 1. 获取代码

```bash
git clone https://github.com/tipsy-lotus/Group7.git
cd Group7
```

团队开发以 `main` 为集成分支，各任务在独立分支完成，检查后再合并。

### 2. 准备 Compose 配置

在仓库根目录使用 PowerShell 执行：

```powershell
.\scripts\init-env.ps1
```

脚本根据 `.env.example` 生成本机 `.env`，分别创建数据库普通用户密码、root 密码和 JWT 密钥。已有 `.env` 时会拒绝覆盖；如需修改端口或项目名，手动编辑该文件。

`.env` 已被 Git 忽略，组员应分别生成自己的配置，不提交真实密码或密钥。模板中的凭据为空，不能直接作为可运行配置使用。

安装 Docker CLI 和 Compose 后，可以先检查配置：

```powershell
.\scripts\check-deployment.ps1
```

该步骤检查配置解析和必填变量，不代表镜像已能构建或服务已通过运行验收。

### 3. 接入完成后启动三服务

**以下命令适用于前后端 Dockerfile、健康接口和 Nginx 代理接入之后。** 环境需具备 Docker Engine 或使用 Linux 容器模式的 Docker Desktop，以及 Compose 2.24+；首次构建还需要下载镜像和 Maven/npm 依赖。

```powershell
.\scripts\check-deployment.ps1 -ReadyToStart
docker compose --env-file .env up -d --build --wait --wait-timeout 300
docker compose ps
```

默认访问 `http://127.0.0.1:8088`。如端口冲突，可在 `.env` 中修改 `APP_PORT`。配置定义、数据库初始化约定、健康检查要求和排障步骤均见 [部署说明](docs/deployment.md)。

### 4. 当前的非容器开发方式

在容器化接入完成前，可按 [本地运行配置](docs/local-setup.md) 准备 Java、Node.js 和 MySQL，设置数据库及 JWT 环境变量，再分别启动后端和前端。

此方式前端默认地址为 `http://localhost:5173`，后端为 `http://localhost:8080`。根目录 `.env` 供 Compose 读取，直接运行 Maven 时不会自动加载它。

## 业务验证场景

现有业务代码作为容器部署后的验证载体：

- **用户认证**：注册、登录、JWT 鉴权与登录状态维护。
- **个人任务**：任务增删改查、筛选排序、任务依赖和循环依赖检查。
- **团队协作**：团队创建、成员管理、角色权限及团队任务分配。
- **生命周期与审计**：成员退出、团队解散、任务日志及权限隔离。

接口定义见 [API 文档](docs/api.md)。原业务演示素材保存在 [docs/images](docs/images)，不作为本次容器化部署已通过验收的证据。

## 部署验收目标

完成容器化后，按以下流程记录实际结果：

1. 从空数据卷启动，确认三个服务达到健康状态。
2. 从统一入口完成注册、登录、创建个人任务和团队任务。
3. 执行普通停止与重建，再次登录确认数据仍在。
4. 检查服务日志，记录启动失败和服务恢复的定位过程。
5. 在另一台电脑或独立环境按文档复现，记录首次构建与已有镜像启动的耗时。

常用管理命令：

```powershell
docker compose ps --all
docker compose logs --tail 100 db backend frontend
docker compose stop
docker compose down
```

普通 `down` 保留命名卷；`down -v` 会删除卷内数据，不用于日常停止或持久化验证。已有数据库卷时，仅修改 `.env` 不会同步改变库内用户密码，处理方式见部署文档。

## 团队协作与课程交付

| 模块 | 工作范围 |
|---|---|
| A：编排与集成 | 服务和变量约定、Compose 配置、部署说明及模块集成 |
| B：后端容器化 | 后端镜像、健康接口、运行配置及接口验证 |
| C：前端容器化 | 前端镜像、Nginx 代理、页面访问验证及展示材料 |
| D：数据库与数据管理 | 初始化方案、演示数据、持久化及备份恢复 |
| E：测试与文档 | 独立部署复现、实验记录、结果分析及论文整合 |

课程成果包括源码、运行环境与安装使用说明、至少 6 页课程论文、约 15 页展示 PPT，以及实际部署演示。报告中说明原业务系统的复用范围、本次容器化改造、设计依据和实测结果，各成员保留本人提交与验证记录。

仓库保留了原项目的提交作者、时间、说明和分支关系。迁移时清理了历史凭据和运行日志，因此相关提交 SHA 已变化，具体说明见 [本地运行配置中的迁移说明](docs/local-setup.md#迁移说明)。
