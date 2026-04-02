# Group7 Lab1 - Task Manager

## 项目简介

本项目是软件工程课程 Lab1，目标是完成一个前后端分离、基于数据库的 Web 应用系统最小可运行版本。本项目当前聚焦于“用户注册登录 + 个人任务管理”两个核心场景。

从更大的课程背景来看，该系统面向后续“协作式任务管理系统”的方向设计。Lab1 版本先实现个人任务管理的基础能力，包括用户认证、任务增删改查、任务状态维护以及登录态管理，为后续团队协作、任务分配、依赖关系等扩展功能打下基础。

项目采用 `Vue 3 + TypeScript + Vite` 构建前端，采用 `Spring Boot + JPA + MySQL` 构建后端，并通过 `JWT` 实现接口鉴权与登录状态维护。

## 项目背景

根据文档要求，Lab1 需要完成一个轻量级任务管理系统的最小可运行版本。系统本质上是一个面向任务组织与执行过程的信息管理系统。

本次实验重点在于完成以下基础能力：

- 前后端分离架构
- 基于数据库的数据持久化
- 用户注册与登录
- 登录后个人任务管理
- 基本的权限隔离与异常处理

## 功能特性

- 用户注册与登录
- 基于 JWT 的身份认证
- 登录状态持久化
- 未登录用户拦截访问任务页面
- 任务列表分页展示
- 按状态筛选任务
- 按优先级筛选任务
- 按创建时间或截止时间排序
- 创建任务
- 编辑任务
- 删除任务
- 查看任务详情
- 快速更新任务状态
- 截止时间提醒与逾期提示

## 功能要求对应说明

### 1. 注册登录功能

本项目中的注册登录要求，实现如下：

- 用户名只允许包含字母、数字、下划线，长度为 `4-20`
- 密码长度不少于 `6` 位，且必须同时包含字母和数字
- 账号信息存入数据库
- 用户密码不以明文形式保存
- 用户可使用用户名和密码登录系统
- 登录成功后进入任务管理界面
- 未登录用户不能访问需要身份认证的任务功能
- 对用户名重复、密码错误、未授权访问等异常情况进行提示
- 登录状态通过 Token 维护，并在页面刷新后保持有效

### 2. 个人任务功能

本项目中的个人任务要求，实现如下：

- 登录后的用户可以管理自己的个人任务
- 支持创建任务、查看任务列表、查看任务详情、修改任务、删除任务
- 用户只能查看和操作自己的任务
- 任务数据能够正确保存到数据库中

### 3. 任务字段设计

每个任务至少包含以下字段：

| 字段名 | 类型 | 说明 |
| --- | --- | --- |
| `title` | string | 任务标题 |
| `description` | string | 任务描述，可为空 |
| `status` | enum | 任务状态，支持 `TODO`、`DOING`、`DONE` |
| `priority` | enum | 优先级，支持 `LOW`、`MEDIUM`、`HIGH` |
| `deadline` | datetime | 截止时间 |
| `createdAt` | datetime | 创建时间 |
| `updatedAt` | datetime | 更新时间 |

## 技术栈

### 前端

- Vue 3
- TypeScript
- Vite
- Vue Router
- Pinia
- Axios
- Vitest
- Playwright

### 后端

- Spring Boot
- Spring MVC
- Spring Data JPA
- MySQL
- Lombok
- JWT
- Maven

## 开放设计说明

本项目在以下方面进行了自主设计：

- 登录态采用 `JWT Token` 方案维护，而不是传统服务端 Session
- 前端通过路由守卫和 Axios 拦截器统一处理登录校验与异常响应
- 后端接口采用统一响应结构：`code`、`message`、`data`
- 任务列表支持分页、筛选和排序，以便数据量增加时仍可管理
- 异常情况通过 HTTP 状态码与消息提示协同反馈给用户
- 任务状态与优先级使用枚举字段，保证前后端取值一致

以上设计均服务于 Lab1 的最小可运行版本目标，同时兼顾后续系统扩展性。

## 权限与安全设计

为满足实验要求中的认证与数据隔离需求，系统当前采用了以下设计：

- 用户密码经过加密后再存入数据库，不以明文保存
- 注册与登录接口无需认证
- 所有任务相关接口都要求携带合法 Token
- 后端根据当前登录用户身份隔离任务数据
- 用户只能访问、修改和删除自己的任务
- Token 失效或未授权时，前端会清理本地登录信息并跳转回登录页

## 项目结构

```text
Group7/
|-- backend/                 # Spring Boot 后端
|   |-- src/main/java/com/backend
|   |   |-- controller/      # 控制器层
|   |   |-- service/         # 业务逻辑层
|   |   |-- repository/      # 数据访问层
|   |   |-- entity/          # 实体类
|   |   |-- dto/             # 请求/响应数据结构
|   |   |-- config/          # JWT 与 Web 配置
|   |   |-- exception/       # 全局异常处理
|   |   `-- util/            # 工具类
|   `-- src/main/resources/
|       `-- application.properties
|-- frontend/                # Vue 前端
|   |-- src/
|   |   |-- api/             # 接口封装
|   |   |-- router/          # 路由配置
|   |   |-- types/           # TypeScript 类型定义
|   |   |-- utils/           # HTTP 请求封装
|   |   `-- views/           # 页面视图
|   `-- package.json
`-- docs/
    `-- api.md               # 接口文档
```

## 已实现的核心页面

- 登录页
- 注册页
- 任务管理页

任务管理页支持以下交互：

- 任务统计概览
- 条件筛选与排序
- 新建任务表单
- 编辑任务弹窗
- 任务详情弹窗
- 分页浏览

## 当前实现范围与扩展方向

需要说明的是，课程背景中的完整目标是“协作式任务管理系统”，而当前 Lab1 实现范围为“个人任务管理最小可运行版本”。

当前已实现：

- 用户注册与登录
- 个人任务增删改查
- 登录态维护
- 用户级任务隔离
- 数据库存储

暂未实现但可作为后续扩展：

- 多人协作与任务分配
- 团队空间或项目空间
- 任务依赖关系
- 操作日志与历史记录
- 评论、提醒与通知

## 后端接口概览

后端统一接口前缀为：

```text
http://localhost:8080/api
```

当前主要接口包括：

### 认证接口

- `POST /auth/register`：用户注册
- `POST /auth/login`：用户登录

### 任务接口

- `GET /tasks`：分页获取任务列表
- `GET /tasks/{id}`：获取单个任务详情
- `POST /tasks`：创建任务
- `PUT /tasks/{id}`：更新任务
- `DELETE /tasks/{id}`：删除任务

更详细的请求参数和返回格式请参考：

- [`docs/api.md`](./docs/api.md)

## 运行环境要求

建议使用以下环境：

- Node.js `20.19+` 或 `22.12+`
- npm `10+`
- JDK `17`
- Maven `3.9+`
- MySQL `8.x`

## 快速开始

### 1. 克隆项目

```bash
git clone <your-repository-url>
cd Group7
```

### 2. 启动后端

进入后端目录：

```bash
cd backend
```

使用 Maven 启动项目：

```bash
./mvnw spring-boot:run
```

Windows 下也可以使用：

```bash
mvnw.cmd spring-boot:run
```

后端默认运行在：

```text
http://localhost:8080
```

### 3. 启动前端

新开一个终端，进入前端目录：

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

前端默认运行在：

```text
http://localhost:5173
```

## 数据库配置

后端数据库连接配置位于：

- `backend/src/main/resources/application.properties`

如需在本地或服务器环境运行，请根据实际情况修改：

- `spring.datasource.url`
- `spring.datasource.username`
- `spring.datasource.password`

同时请确保目标数据库已创建，并且应用拥有相应的读写权限。

## 鉴权说明

- 注册和登录接口无需携带 Token
- 任务相关接口需要在请求头中携带：

```http
Authorization: Bearer <token>
```

前端已通过 Axios 拦截器自动注入 Token，并在登录过期时自动跳转回登录页。

## 测试与质量保障

### 前端

在 `frontend` 目录下可使用以下命令：

```bash
npm run build
npm run test:unit
npm run test:e2e
npm run lint
```

### 后端

在 `backend` 目录下可运行：

```bash
./mvnw test
```
