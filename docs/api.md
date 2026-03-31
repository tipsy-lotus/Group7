# 接口文档

## 通用说明
- **Base URL**：`http://localhost:8080/api`
- **认证**：除注册、登录外，所有接口需在请求头中携带 `Authorization: Bearer <token>`
- **统一响应格式**：
  ```json
  {
    "code": 0,        // 0=成功，非0=错误码
    "message": "string",
    "data": {}        // 成功时返回的数据
  }
  ```
- **错误码**：
  - 400：请求参数错误
  - 401：未认证或 Token 无效
  - 403：无权限（如操作他人任务）
  - 404：资源不存在
  - 409：冲突（如用户名已存在）
  - 500：服务器内部错误


## 接口列表

### 1. 注册登录
### 1.1 用户注册
- **请求路径**：`/auth/register`
- **请求方式**：`POST`
- **接口描述**：创建新用户
- **请求参数**（Body JSON）：
  | 字段 | 类型 | 必填 | 说明 |
  |------|------|------|------|
  | username | string | 是 | 4-20位字母/数字/下划线 |
  | password | string | 是 | 长度≥6，同时包含字母和数字 |
- **响应数据**：
  - 成功：
    ```json
    {
      "code": 0,
      "message": "注册成功",
      "data": null
    }
    ```
  - 失败示例：
    ```json
    {
      "code": 400,
      "message": "用户名格式错误，只能包含字母、数字、下划线，长度4-20",
      "data": null
    }
    ```
    ```json
    {
      "code": 409,
      "message": "用户名已存在",
      "data": null
    }
    ```

### 1.2 用户登录
- **请求路径**：`/auth/login`
- **请求方式**：`POST`
- **接口描述**：用户登录，返回 JWT Token
- **请求参数**（Body JSON）：
  | 字段 | 类型 | 必填 | 说明 |
  |------|------|------|------|
  | username | string | 是 | 用户名 |
  | password | string | 是 | 密码 |
- **响应数据**：
  - 成功：
    ```json
    {
      "code": 0,
      "message": "登录成功",
      "data": {
        "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
        "id": 1,
        "username": "testuser"
      }
    }
    ```
  - 失败：
    ```json
    {
      "code": 401,
      "message": "用户名或密码错误",
      "data": null
    }
    ```

### 2. 任务管理
### 2.1 查看任务列表
- **请求路径**：`/tasks`
- **请求方式**：`GET`
- **认证**：需要
- **查询参数**（可选）：
  | 参数 | 类型 | 默认值 | 说明 |
  |------|------|--------|------|
  | page | int | 1 | 页码，从1开始 |
  | size | int | 10 | 每页条数 |
  | status | string | 无 | 状态筛选：`TODO`、`DOING`、`DONE` |
  | priority | string | 无 | 优先级筛选：`LOW`、`MEDIUM`、`HIGH` |
  | sort | string | 无 | 排序字段，如 `deadline,asc` 或 `createdAt,desc` |
- **响应数据**：
  - 成功：
    ```json
    {
      "code": 0,
      "message": "success",
      "data": {
        "total": 15,
        "page": 1,
        "size": 10,
        "tasks": [
          {
            "id": 1,
            "title": "产品设计",
            "description": "完成详细的产品设计",
            "status": "TODO",
            "priority": "MEDIUM",
            "deadline": "2026-04-10 23:59:59",
            "createdAt": "2026-03-27 10:00:00",
            "updatedAt": "2026-03-27 10:00:00"
          }
        ]
      }
    }
    ```

### 2.2 查看单个任务详情
- **请求路径**：`/tasks/{id}`
- **请求方式**：`GET`
- **认证**：需要
- **请求参数**：
  - **Path**：`id`（任务ID）
- **响应数据**：
  - 成功：
    ```json
    {
      "code": 0,
      "message": "success",
      "data": {
        "id": 1,
        "title": "产品设计",
        "description": "完成详细的产品设计",
        "status": "TODO",
        "priority": "MEDIUM",
        "deadline": "2026-04-10 23:59:59",
        "createdAt": "2026-03-27 10:00:00",
        "updatedAt": "2026-03-27 10:00:00"
      }
    }
    ```
  - 失败示例：
    ```json
    {
      "code": 404,
      "message": "任务不存在",
      "data": null
    }
    ```
    ```json
    {
      "code": 403,
      "message": "无权访问该任务",
      "data": null
    }
    ```

### 2.3 创建任务
- **请求路径**：`/tasks`
- **请求方式**：`POST`
- **认证**：需要
- **请求参数**（Body JSON）：
  | 字段 | 类型 | 必填 | 默认值 | 说明 |
  |------|------|------|--------|------|
  | title | string | 是 | - | 标题，长度1-100 |
  | description | string | 否 | - | 描述 |
  | status | string | 否 | `TODO` | 状态：`TODO`、`DOING`、`DONE` |
  | priority | string | 否 | `MEDIUM` | 优先级：`LOW`、`MEDIUM`、`HIGH` |
  | deadline | datetime | 否 | - | 截止时间，ISO 8601格式 |
- **响应数据**：
  - 成功：
    ```json
    {
      "code": 0,
      "message": "创建成功",
      "data": {
        "id": 2,
        "title": "新任务",
        "description": "...",
        "status": "TODO",
        "priority": "MEDIUM",
        "deadline": "2026-04-10 23:59:59",
        "createdAt": "2026-03-27 10:05:00",
        "updatedAt": "2026-03-27 10:05:00"
      }
    }
    ```

### 2.4 修改任务
- **请求路径**：`/tasks/{id}`
- **请求方式**：`PUT`
- **认证**：需要
- **请求参数**：
  - **Path**：`id`（任务ID）
  - **Body JSON**：可包含以下任意字段
    | 字段 | 类型 | 说明 |
    |------|------|------|
    | title | string | 新标题 |
    | description | string | 新描述 |
    | status | string | 新状态（`TODO`、`DOING`、`DONE`） |
    | priority | string | 新优先级（`LOW`、`MEDIUM`、`HIGH`） |
    | deadline | datetime | 新截止时间 |
- **响应数据**：
  - 成功：
    ```json
    {
      "code": 0,
      "message": "更新成功",
      "data": {
        "id": 1,
        "title": "更新后的标题",
        "description": "新描述",
        "status": "DOING",
        "priority": "HIGH",
        "deadline": "2026-04-15 23:59:59",
        "createdAt": "2026-03-27 10:00:00",
        "updatedAt": "2026-03-27 11:00:00"
      }
    }
    ```
  - 失败：同获取单个任务详情中的 404、403。

### 2.5 删除任务
- **请求路径**：`/tasks/{id}`
- **请求方式**：`DELETE`
- **认证**：需要
- **请求参数**：
  - **Path**：`id`（任务ID）
- **响应数据**：
  - 成功：
    ```json
    {
      "code": 0,
      "message": "删除成功",
      "data": null
    }
    ```
  - 失败：同查看单个任务详情中的 404、403。


## 字段枚举说明
- **任务状态（status）**：
  - `TODO`：待办
  - `DOING`：进行中
  - `DONE`：已完成
- **优先级（priority）**：
  - `LOW`：低
  - `MEDIUM`：中
  - `HIGH`：高
- **日期时间格式**："yyyy-MM-dd HH:mm:ss"，例如 `2026-04-10 23:59:59`。

## 注意事项
- 所有任务操作均基于当前登录用户，后端自动实现数据隔离。
- 前端需在请求拦截器中添加 Token，并在收到 401 时跳转登录页。
