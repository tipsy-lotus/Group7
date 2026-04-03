# Lab1 - Task Manager

## 项目简介

本项目为软件工程课程 Lab1 成果，实现了一个**前后端分离**、基于数据库的 Web 应用系统的最小可运行版本，实现**用户注册、用户登录**，以及**个人任务的基础管理**功能。

## 目录结构

```
Group7/
├── backend/                 # Spring Boot 后端
│   ├── src/main/java/com/backend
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
│   │   └── views/           # 页面组件（登录/注册/任务管理）
│   └── package.json
└── docs/
    └── api.md               # 接口文档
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
git clone git@codehub.devcloud.cn-north-4.huaweicloud.com:00831f70a47b4c1d88303ea1896ef7c4/Group7.git
>>>>>>> develop
cd Group7
```

### 2. 启动后端

进入后端目录：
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
本项目使用团队共享的阿里云 RDS 数据库，连接信息已预先配置在` backend/src/main/resources/application.properties `中，无需手动修改。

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

## 使用说明

### 基本用法
1. 打开前端页面 `http://localhost:5173`
2. 注册新账号或登录已有账号
   ![alt text](./docs/images/register.gif)
   ![alt text](./docs/images/login.gif)
3. 进入任务管理页，可进行：
   - 创建任务（填写标题、描述、优先级、截止时间等）

   - 编辑或删除任务
   - 筛选、排序、分页浏览任务列表
   - 点击任务查看详情
    ![alt text](./docs/images/createtask.gif)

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
