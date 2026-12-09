# Lab3 - Task Manager

## Docker Compose 课程项目

本仓库正在将原任务管理系统改造为前端、后端和数据库三服务部署。A 的编排、环境变量样例及启动流程已提供，详见 [部署约定与启动说明](docs/deployment.md)。

**当前阶段：** B/C 的 Dockerfile、后端健康接口和前端代理适配尚待接入，因此当前提交可验证 Compose 配置，尚不能完成三服务构建启动。使用现有本地启动方式时，请参考 [本地运行配置](docs/local-setup.md)。

## 项目简介

本项目为软件工程课程 Lab3 成果，实现了一个**前后端分离**、基于数据库的 Web 应用系统的可运行版本。不仅实现了**用户注册、用户登录**和**个人任务管理**（Lab1），还扩展了**团队管理、团队任务管理**以及**基于角色的权限控制体系**（Lab2），进一步完善了**任务依赖管理、团队成员生命周期、团队解散以及权限隔离**等高级特性（Lab3）。

## 目录结构

```
Group7/
├── backend/                 # Spring Boot 后端
│   ├── src/main/java/com/backend
│   │   ├── common/          # 统一响应封装（Result）
│   │   ├── controller/      # REST API 控制器
│   │   ├── service/         # 业务逻辑层
│   │   ├── repository/      # 数据访问层
│   │   ├── entity/          # JPA 实体类
│   │   ├── dto/             # 请求/响应数据传输对象
│   │   ├── config/          # JWT、CORS、Web 配置
│   │   ├── exception/       # 全局异常处理
│   │   └── util/            # 工具类（JwtUtil）
│   └── src/main/resources/
│       └── application.properties
├── frontend/                # Vue 3 前端
│   ├── src/
│   │   ├── api/             # 接口封装
│   │   ├── router/          # 路由配置
│   │   ├── types/           # TypeScript 类型定义
│   │   ├── utils/           # HTTP 请求封装（拦截器）
│   │   └── views/           # 页面组件
│   │       ├── LoginPage.vue        # 登录页
│   │       ├── RegisterPage.vue     # 注册页
│   │       ├── TasksPage.vue        # 任务管理页（个人 + 团队任务）
│   │       ├── MyTeamsPage.vue      # 我的团队列表页
│   │       └── TeamSpacePage.vue    # 团队空间页（成员管理 + 团队任务）
│   └── package.json
└── docs/
    ├── api.md               # 接口文档
    └── images/              # 功能演示图
```

## 技术栈

项目采用` Vue 3 + TypeScript + Vite `构建前端，采用` Spring Boot + JPA + MySQL `构建后端，并通过` JWT `实现接口鉴权与登录状态维护。

## 快速开始

### 环境要求
- JDK 17+
- Maven 3.9+
- Node.js 20.19+
- npm 10+
- MySQL 8.x

### 1. 克隆项目
```bash
git clone https://github.com/tipsy-lotus/Group7.git
cd Group7
```

### 2. 启动后端

先按 [运行配置](docs/local-setup.md) 设置 DB_URL、DB_USERNAME、DB_PASSWORD 和 JWT_SECRET，再进入后端目录：
```bash
cd backend
```
启动项目：

```bash
./mvnw spring-boot:run      # Linux/macOS
# 或
mvnw.cmd spring-boot:run    # Windows
```
后端默认运行在 `http://localhost:8080`

### 3. 启动前端
新建终端进入前端目录：

```bash
cd frontend
```

安装依赖：

```bash
npm install
```

启动开发服务器：

```bash
npm run dev
```

前端默认运行在 `http://localhost:5173`

### 4. 数据库配置
请自行准备 MySQL 数据库 task_manager，并按下方配置运行环境。数据库密码和 JWT 密钥不随源码提交。详见 [运行配置](docs/local-setup.md)。

## 功能说明
### 1. 注册登录功能

本项目中的注册登录功能实现如下：

- 用户名只允许包含字母、数字、下划线，长度为 `4-20`
- 密码长度不少于 `6` 位，且必须同时包含字母和数字
- 用户密码不以明文形式保存进数据库
- 未登录用户不能访问需要身份认证的任务功能
- 对用户名重复、密码错误、未授权访问等异常情况进行提示
- 登录状态通过 Token 维护，并在页面刷新后保持有效

### 2. 个人任务管理

本项目中的个人任务管理功能实现如下：

- 登录后的用户可以管理自己的个人任务，只能查看和操作自己的任务
- 支持创建任务、查看任务列表、查看任务详情、修改任务、删除任务
- 支持分页展示任务列表、筛选特定状态/优先级任务、根据创建/截止时间升/降序排序
- 任务数据能够正确保存到数据库中
- 用户可为任务添加/删除前置任务，系统自动检测循环依赖，删除任务时自动清理相关依赖关系

### 3. 团队管理

本项目中的团队管理功能实现如下：

- 登录用户可创建团队（团队名称 2-50 字符，可选描述） 
- 创建者自动成为团队的 Owner（拥有者） 
- 可查看自己加入的所有团队列表、团队成员列表 
- Owner 可通过用户名添加成员到团队、可修改成员角色、可删除成员
- Member/Admin 成员可主动离开团队，不可访问已离开的团队
- Owner 可删除其他成员，被删除成员自动失去团队访问权限
- 成员离开或被删除时，其未完成任务自动设为未分配状态，已完成任务保留原负责人信息
- 权限变更立即生效，不需重新登录
- Owner 可解散团队，解散后团队标记为已解散状态，所有成员无法访问，历史数据保留用于审计

### 4. 团队任务管理 

本项目中的团队任务管理功能实现如下：

- Admin/Owner 可在团队中创建任务并分配给团队成员  
- Admin/Owner 可修改任务所有字段、删除任务、重新分配任务 
- 所有团队成员可浏览团队中的所有任务
- Member 只能修改分配给自己的任务的状态，不能修改其他字段 
- 非团队成员无法访问团队数据 
- 团队任务与个人任务在任务管理页统一展示，通过标签区分
- 团队成员可为同一团队内的任务添加/删除依赖关系
- 不同成员可独立为同一任务添加前置任务，系统自动检测循环依赖
- 跨团队任务不能建立依赖关系，每个任务只能依赖个人任务或同一团队的任务
- 删除团队任务时自动清理所有相关的前置和后继依赖关系

## 使用说明

### 基本用法
1. 打开前端页面 `http://localhost:5173`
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


### 接口设计
- 详细接口定义请参考 [接口文档](./docs/api.md)
- 接口示例（调用任务列表）：
```http
GET /api/tasks?page=1&size=10&status=TODO&sort=deadline,asc
Authorization: Bearer <token>
```
响应示例：
```json
{
  "code": 0,
  "message": "success",
  "data": {
    "total": 15,
    "page": 1,
    "size": 10,
    "tasks": [ ... ]
  }
}
```
