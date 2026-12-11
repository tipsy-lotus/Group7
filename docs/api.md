# 接口文档

## 通用说明

| 运行方式 | API 基础地址 |
| --- | --- |
| Docker Compose 默认入口 | `http://localhost:8088/api` |
| 非容器开发，经 Vite 转发 | `http://localhost:5173/api` |
| 非容器开发，直接调试 Spring Boot | `http://localhost:8080/api` |

本文的接口路径已包含 `/api`。例如在 Compose 部署中，`GET /api/tasks` 的完整地址是 `http://localhost:8088/api/tasks`。部署入口见 [Docker Compose 部署指南](deployment.md)。

- **认证**：除注册、登录外，所有接口都需要在请求头中携带 `Authorization: Bearer <token>`
- **统一响应格式**：
  ```json
  {
    "code": 0,
    "message": "string",
    "data": {}
  }
  ```
- **错误码说明**：
  - `400`：请求参数错误
  - `401`：未认证或 Token 无效
  - `403`：无权限
  - `404`：资源不存在
  - `409`：资源冲突
  - `500`：服务器内部错误
- **权限说明**：
  - 所有权限均由后端强制校验，不能只依赖前端按钮控制。
  - 非团队成员不能访问团队数据。
  - 团队成员 `Member` 只能修改分配给自己的任务状态，不能修改其他字段。

## 字段枚举说明
- **任务状态 `status`**：
  - `TODO`：待办
  - `DOING`：进行中
  - `DONE`：已完成
- **优先级 `priority`**：
  - `LOW`：低
  - `MEDIUM`：中
  - `HIGH`：高
- **日期时间格式**：`yyyy-MM-dd HH:mm:ss`
  - 例如：`2026-04-10 23:59:59`

## 角色权限说明
| 操作 | Owner | Admin | Member |
|------|-------|-------|--------|
| 浏览团队中的所有任务 | √ | √ | √ |
| 修改分配给自己的任务状态 | √ | √ | √ |
| 创建任务 | √ | √ | × |
| 修改任务全部字段 | √ | √ | × |
| 删除任务 | √ | √ | × |
| 分配任务给团队成员 | √ | √ | × |
| 添加成员 | √ | × | × |
| 将 Member 设置为 Admin | √ | × | × |
| 将 Admin 设置回 Member | √ | × | × |

## 注意事项
- 所有任务操作均基于当前登录用户，后端负责数据隔离与权限校验。
- 前端需要在请求拦截器中携带 Token，并在收到 `401` 时跳转到登录页。

## 接口列表

### 1. 注册登录

#### 1.1 用户注册
- **请求路径**：`/auth/register`
- **请求方式**：`POST`
- **接口描述**：创建新用户账号
- **请求参数**（Body JSON）：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | string | 是 | 4-20 位，只能包含字母、数字和下划线 |
| password | string | 是 | 不少于 6 位，且必须同时包含字母和数字 |

- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "注册成功",
    "data": null
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 400,
    "message": "用户名格式错误，只能包含字母、数字和下划线，长度 4-20",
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

#### 1.2 用户登录
- **请求路径**：`/auth/login`
- **请求方式**：`POST`
- **接口描述**：用户登录，返回 JWT Token
- **请求参数**（Body JSON）：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| username | string | 是 | 用户名 |
| password | string | 是 | 密码 |

- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "登录成功",
    "data": {
      "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
      "userId": 1,
      "username": "testuser"
    }
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 401,
    "message": "用户名或密码错误",
    "data": null
  }
  ```

### 2. 任务管理（统一接口，支持个人任务和团队任务）
### 统一说明：
- 个人任务：teamId == null
- 团队任务：teamId != null
- 所有任务操作均通过` /tasks `端点完成，后端根据任务的` teamId `字段和当前用户角色自动执行相应权限校验。

### 2.1 查看任务列表
- **请求路径**：`/tasks`
- **请求方式**：`GET`
- **认证**：需要
- **权限要求**：登录用户即可
- **查询参数**（可选）：
  | 参数 | 类型 | 默认值 | 说明 |
  |------|------|--------|------|
  | page | int | 1 | 页码，从1开始 |
  | size | int | 10 | 每页条数 |
  | status | string | 无 | 状态筛选：`TODO`、`DOING`、`DONE` |
  | priority | string | 无 | 优先级筛选：`LOW`、`MEDIUM`、`HIGH` |
  | sort | string | 无 | 排序字段，如 `deadline,asc` 或 `createdAt,desc` |
  | teamId | long | 无 | 可选。如果提供，则返回该团队的所有任务（当前用户必须是团队成员）；如果不提供，则返回“我的任务”（包括个人创建的个人任务 + 分配给自己的团队任务）|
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
            "title": "个人任务",
            "description": "完成产品设计",
            "status": "TODO",
            "priority": "MEDIUM",
            "deadline": "2026-04-10 23:59:59",
            "userId": 1,
            "teamId": null,
            "assigneeId": null,
            "createdAt": "2026-03-27 10:00:00",
            "updatedAt": "2026-03-27 10:00:00"
          }
        ]
      }
    }
    ```
  - 失败示例：
    ```json
    {
      "code": 403,
      "message": "非团队成员无法访问团队任务",
      "data": null
    }
    ```

#### 2.2 查看单个任务详情
- **请求路径**：`/tasks/{id}`
- **请求方式**：`GET`
- **认证**：需要
- **权限要求**：
  - 个人任务：只有创建者可访问
  - 团队任务：团队成员均可访问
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
        "title": "团队任务",
        "description": "完成Lab2后端开发",
        "status": "TODO",
        "priority": "MEDIUM",
        "deadline": "2026-04-10 23:59:59",
        "userId": 2,
        "teamId": 1,
        "assigneeId": 3,
        "createdAt": "2026-03-27 10:00:00",
        "updatedAt": "2026-03-27 10:00:00",
        "predecessors": [
          {
            "taskId": 2,
            "title": "完成接口设计",
            "status": "DONE",
            "teamId": 1
          }
        ],
        "successors": [
          {
            "taskId": 5,
            "title": "完成前端联调",
            "status": "TODO",
            "teamId": 1
          }
        ],
        "blockedByUnfinishedDependencies": false
      }
    }
    ```
  - **失败响应示例**：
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

#### 2.2.1 查看任务操作日志
- **请求路径**：`/tasks/{id}/logs`
- **请求方式**：`GET`
- **认证**：需要
- **接口描述**：查询任务详情页展示用的最近操作记录；日志由后端按操作时间倒序返回。当前接口只从登录态读取当前用户身份，不接收也不信任前端传入的 `userId`、`actorId` 等字段。
- **权限要求**：
  - 个人任务：只有任务所属用户可以查看日志。
  - 团队任务：只有当前仍属于该团队的 `ACTIVE` 成员可以查看日志；团队已解散时，不能通过普通任务详情入口继续查看团队任务日志。
  - 无权限访问、不存在任务、已删除任务、已解散团队等场景均由后端返回错误，前端不能只依赖隐藏按钮实现权限控制。
- **路径参数**：
  | 参数 | 类型 | 必填 | 说明 |
  |------|------|------|------|
  | id | long | 是 | 任务 ID，必须大于 0 |
- **响应字段说明**：
  | 字段 | 类型 | 说明 |
  |------|------|------|
  | id | long | 日志 ID |
  | taskId | long | 任务 ID |
  | actorId | long | 操作人用户 ID，来源于后端登录态记录 |
  | actorName | string | 操作人用户名；历史用户不存在时可能返回 `用户#{actorId}` |
  | operationType | string | 操作类型，例如 `TASK_CREATED`、`BASIC_INFO_UPDATED`、`STATUS_UPDATED`、`ASSIGNEE_UPDATED`、`DEPENDENCY_ADDED`、`DEPENDENCY_REMOVED`、`TASK_DELETED`、`TASK_UNASSIGNED_AFTER_MEMBER_LEFT`、`TASK_UNASSIGNED_AFTER_MEMBER_REMOVED`、`TEAM_DISBANDED_TASK_CHANGED` |
  | objectType | string | 操作对象，例如 `PERSONAL_TASK`、`TEAM_TASK`、`TASK_DEPENDENCY`、`TASK_ASSIGNEE` |
  | operatedAt | datetime | 操作时间，格式 `yyyy-MM-dd HH:mm:ss` |
  | changeSummary | string | 简要变更内容，不应包含密码、Token 等敏感信息 |
  | scopeType | string | 所属范围：`PERSONAL` 或 `TEAM` |
  | teamId | long or null | 团队任务所属团队 ID；个人任务为 `null` |
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "success",
    "data": [
      {
        "id": 1,
        "taskId": 100,
        "actorId": 2,
        "actorName": "alice",
        "operationType": "STATUS_UPDATED",
        "objectType": "TEAM_TASK",
        "operatedAt": "2026-06-08 12:00:00",
        "changeSummary": "状态由 TODO 修改为 DOING",
        "scopeType": "TEAM",
        "teamId": 10
      }
    ]
  }
  ```
- **暂无日志响应**：
  ```json
  {
    "code": 0,
    "message": "success",
    "data": []
  }
  ```
  前端展示时应将空数组显示为“暂无操作记录”。
- **失败响应示例**：
  ```json
  {
    "code": 403,
    "message": "没有权限访问该个人任务",
    "data": null
  }
  ```
  ```json
  {
    "code": 403,
    "message": "当前用户已不是该团队的有效成员",
    "data": null
  }
  ```
  ```json
  {
    "code": 404,
    "message": "任务不存在",
    "data": null
  }
  ```
  ```json
  {
    "code": 409,
    "message": "团队已解散，无法继续操作团队任务",
    "data": null
  }
  ```

#### 2.2.2 查看已删除任务列表
- **请求路径**：`/task-logs/deleted-tasks`
- **请求方式**：`GET`
- **认证**：需要
- **接口描述**：用于发现“当前用户能看到哪些任务被删除过”。前端不需要预先知道已删除任务 ID；先调用该接口展示删除记录列表，用户点击某条记录后，再用 `taskId` 调用 `GET /task-logs/deleted-tasks/{taskId}` 查看该任务完整历史日志。
- **查询参数**（可选）：
  | 参数 | 类型 | 必填 | 说明 |
  |------|------|------|------|
  | teamId | long | 否 | 团队 ID。传入时仅查询该团队的已删除任务记录；不传时返回当前用户可见的个人删除记录和当前仍有效加入团队的删除记录 |
- **使用限制**：
  - 该接口查询的是删除操作记录，即 `operationType = TASK_DELETED` 的日志。
  - 该接口返回的是“被删除任务摘要”，不是每个任务的完整历史日志。
  - 记录按删除时间倒序返回。
- **权限要求**：
  - 个人任务删除记录：当前登录用户只能看到自己产生的个人任务删除记录。
  - 团队任务删除记录：当前登录用户必须仍是对应团队的 `ACTIVE` 成员。
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "success",
    "data": [
      {
        "taskId": 100,
        "taskTitle": "旧任务",
        "actorId": 2,
        "actorName": "alice",
        "deletedAt": "2026-06-08 12:00:00",
        "changeSummary": "删除任务：旧任务",
        "scopeType": "PERSONAL",
        "teamId": null
      }
    ]
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 403,
    "message": "当前用户已不是该团队的有效成员",
    "data": null
  }
  ```
  ```json
  {
    "code": 409,
    "message": "团队已解散，无法查看该团队任务日志",
    "data": null
  }
  ```

#### 2.2.3 查看某个已删除任务的完整历史日志
- **请求路径**：`/task-logs/deleted-tasks/{taskId}`
- **请求方式**：`GET`
- **认证**：需要
- **接口描述**：用于任务已从 `tasks` 表删除后，通过 `task_logs` 中保留的 `taskId`、`taskTitleSnapshot`、`teamId` 等快照信息查看该任务的完整历史记录。该接口通常由 `GET /task-logs/deleted-tasks` 列表页点击进入。
- **使用限制**：
  - 仅用于已删除任务；如果任务仍存在，后端返回 `409`，前端应继续使用 `GET /tasks/{id}/logs`。
  - 如果任务已删除但没有任何历史日志，返回 `404`。
  - 日志按 `createdAt` 倒序返回。
- **权限要求**：
  - 已删除个人任务：仅允许与该任务日志相关的个人用户查看。
  - 已删除团队任务：仅允许该日志所属团队的当前 `ACTIVE` 成员查看；已离开或被移除成员不能查看。
- **路径参数**：
  | 参数 | 类型 | 必填 | 说明 |
  |------|------|------|------|
  | taskId | long | 是 | 已删除任务 ID，来自 `GET /task-logs/deleted-tasks` 返回的 `taskId` |
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "success",
    "data": [
      {
        "id": 20,
        "taskId": 100,
        "actorId": 2,
        "actorName": "alice",
        "operationType": "TASK_DELETED",
        "objectType": "PERSONAL_TASK",
        "operatedAt": "2026-06-08 12:00:00",
        "changeSummary": "删除任务：旧任务",
        "scopeType": "PERSONAL",
        "teamId": null
      }
    ]
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 404,
    "message": "任务日志不存在",
    "data": null
  }
  ```

#### 2.3 创建任务
- **请求路径**：`/tasks`
- **请求方式**：`POST`
- **认证**：需要
- **权限要求**：
  - 个人任务：登录用户即可
  - 团队任务：当前用户必须是该团队的` Admin `或` Owner`
- **请求参数**（Body JSON）：
  | 字段 | 类型 | 必填 | 默认值 | 说明 |
  |------|------|------|--------|------|
  | title | string | 是 | - | 标题，长度1-100 |
  | description | string | 否 | - | 描述 |
  | status | string | 否 | `TODO` | 状态：`TODO`、`DOING`、`DONE` |
  | priority | string | 否 | `MEDIUM` | 优先级：`LOW`、`MEDIUM`、`HIGH` |
  | deadline | datetime | 是 | - | 截止时间 |
  | teamId | long	| 否	| - |	团队 ID。为 null 时表示个人任务；非 null 时表示团队任务（需校验权限）|
  | assigneeId	| long	| 否	| - |	执行者 ID。个人任务必须为 null；团队任务时必须是团队成员 |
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
        "userId": 1,
        "teamId": null,
        "assigneeId": null,
        "createdAt": "2026-03-27 10:05:00",
        "updatedAt": "2026-03-27 10:05:00"
      }
    }
    ```
  - 失败示例：
    ```json
    {
      "code": 403,
      "message": "只有拥有者或管理员才能执行此操作",
      "data": null
    }
    ```
    ```json
    {
      "code": 400,
      "message": "任务只能分配给当前团队成员",
      "data": null
    }
    ```

#### 2.4 修改任务
- **请求路径**：`/tasks/{id}`
- **请求方式**：`PUT`
- **认证**：需要
- **权限要求**：
  - 个人任务：只有创建者可修改所有字段
  - 团队任务：
    - `Admin` / `Owner`：可修改任意字段
    - `Member`：只能修改分配给自己的任务的状态（status），不能修改其他字段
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
    | assigneeId	| long or null |	新分配对象。仅团队任务且 Admin/Owner 可用；可设为 null 表示未分配（无负责人）|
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
        "userId": 2,
        "teamId": 1,
        "assigneeId": 3,
        "createdAt": "2026-03-27 10:00:00",
        "updatedAt": "2026-03-27 11:00:00"
      }
    }
    ```
  - 失败示例：
    ```json
    {
      "code": 403,
      "message": "只有拥有者或管理员才能执行此操作",
      "data": null
    }
    ```

#### 2.5 删除任务

- **Lab3 删除规则说明**：
  - 删除任务时，系统会同时删除该任务相关的依赖关系
  - 不会级联删除依赖该任务的后继任务
  - 删除后继任务本身会保留

- **请求路径**：`/tasks/{id}`
- **请求方式**：`DELETE`
- **认证**：需要
- **权限要求**：
  - 个人任务：只有创建者可删除
  - 团队任务：只有` Admin ` / ` Owner `可删除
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
  - 失败示例：
    ```json
    {
      "code": 403,
      "message": "只有拥有者或管理员才能执行此操作",
      "data": null
    }
    ```

### 3. 团队管理

#### 3.1 创建团队
- **请求路径**：`/teams`
- **请求方式**：`POST`
- **认证**：需要
- **权限要求**：登录用户即可
- **路径参数**：无
- **请求参数**（Body JSON）：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| name | string | 是 | 团队名称，长度 2-50 |
| description | string | 否 | 团队描述 |

- **响应数据**：
  - `id`：团队 ID
  - `name`：团队名称
  - `description`：团队描述
  - `ownerId`：拥有者 ID
  - `createdAt`：创建时间
  - `updatedAt`：更新时间
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "创建团队成功",
    "data": {
      "id": 1,
      "name": "Alpha Team",
      "description": "课程项目团队",
      "ownerId": 1,
      "createdAt": "2026-04-29 10:00:00",
      "updatedAt": "2026-04-29 10:00:00"
    }
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 400,
    "message": "团队名称不合法",
    "data": null
  }
  ```
  ```json
  {
    "code": 409,
    "message": "团队名称已存在",
    "data": null
  }
  ```

#### 3.2 查看我的团队
- **请求路径**：`/teams/my`
- **请求方式**：`GET`
- **认证**：需要
- **权限要求**：登录用户即可
- **路径参数**：无
- **请求参数**：无
- **响应数据**：
  - 返回当前用户当前可访问的团队列表
  - 默认仅包含：
    - 当前成员关系状态为 `ACTIVE`
    - 团队状态为 `ACTIVE`
  - 每项包括：`teamId`、`teamName`、`role`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "success",
    "data": [
      {
        "teamId": 1,
        "teamName": "Alpha Team",
        "role": "OWNER"
      },
      {
        "teamId": 2,
        "teamName": "Beta Team",
        "role": "MEMBER"
      }
    ]
  }
  ```

#### 3.3 查看团队成员列表

- **补充说明**：
  - 该接口仅适用于团队状态为 `ACTIVE` 的团队
  - 当前用户必须是该团队中的 `ACTIVE` 成员，否则视为无权访问或操作

- **请求路径**：`/teams/{teamId}/members`
- **请求方式**：`GET`
- **认证**：需要
- **权限要求**：团队成员均可访问
- **路径参数**：
  - `teamId`：团队 ID
- **请求参数**：无
- **响应数据**：
  - 返回团队成员列表
  - 每项包括：`userId`、`username`、`role`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "success",
    "data": [
      {
        "userId": 1,
        "username": "owner1",
        "role": "OWNER"
      },
      {
        "userId": 2,
        "username": "admin1",
        "role": "ADMIN"
      },
      {
        "userId": 3,
        "username": "member1",
        "role": "MEMBER"
      }
    ]
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 403,
    "message": "无权访问该团队",
    "data": null
  }
  ```
  ```json
  {
    "code": 404,
    "message": "团队不存在",
    "data": null
  }
  ```

#### 3.4 添加团队成员

- **补充说明**：
  - 该接口仅适用于团队状态为 `ACTIVE` 的团队
  - 当前用户必须是该团队中的 `ACTIVE` 成员，否则视为无权访问或操作

- **请求路径**：`/teams/{teamId}/members`
- **请求方式**：`POST`
- **认证**：需要
- **权限要求**：仅 `Owner`
- **路径参数**：
  - `teamId`：团队 ID
- **请求参数**（Body JSON）：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| userId | long | 是 | 要添加的用户 ID |

- **响应数据**：
  - 添加成功时返回 `null`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "添加成员成功",
    "data": null
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 403,
    "message": "无权执行该操作",
    "data": null
  }
  ```
  ```json
  {
    "code": 404,
    "message": "团队不存在",
    "data": null
  }
  ```
  ```json
  {
    "code": 404,
    "message": "用户不存在",
    "data": null
  }
  ```
  ```json
  {
    "code": 409,
    "message": "该用户已是团队成员",
    "data": null
  }
  ```

#### 3.5 修改成员角色

- **补充说明**：
  - 该接口仅适用于团队状态为 `ACTIVE` 的团队
  - 当前用户必须是该团队中的 `ACTIVE` 成员，否则视为无权访问或操作

- **请求路径**：`/teams/{teamId}/members/{userId}/role`
- **请求方式**：`PUT`
- **认证**：需要
- **权限要求**：仅 `Owner`
- **路径参数**：
  - `teamId`：团队 ID
  - `userId`：用户 ID
- **请求参数**（Body JSON）：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| role | string | 是 | 新角色，只允许 `ADMIN` 或 `MEMBER` |

- **响应数据**：
  - 修改成功时返回 `null`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "角色修改成功",
    "data": null
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 400,
    "message": "非法的角色变更",
    "data": null
  }
  ```
  ```json
  {
    "code": 403,
    "message": "无权执行该操作",
    "data": null
  }
  ```

#### 3.6 删除团队成员

- **补充说明**：
  - 该接口仅适用于团队状态为 `ACTIVE` 的团队
  - 当前用户必须是该团队中的 `ACTIVE` 成员，否则视为无权访问或操作

- **请求路径**：`/teams/{teamId}/members/{userId}`
- **请求方式**：`DELETE`
- **认证**：需要
- **权限要求**：仅 `Owner`
- **路径参数**：
  - `teamId`：团队 ID
  - `userId`：要删除的成员用户 ID
- **请求参数**：无
- **规则说明**：
  - 删除成员后，该成员被分配的未完成团队任务会自动变为未分配状态（`assigneeId = null`）
  - 已完成任务保留历史负责人
  - 成员删除后，其历史成员记录会保留，用于支持权限失效判定与历史数据追踪
- **响应数据**：
  - 删除成功时返回 `null`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "成员删除成功",
    "data": null
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 400,
    "message": "不能删除团队Owner",
    "data": null
  }
  ```
  ```json
  {
    "code": 400,
    "message": "不能删除自己",
    "data": null
  }
  ```
  ```json
  {
    "code": 403,
    "message": "无权执行该操作",
    "data": null
  }
  ```
  ```json
  {
    "code": 404,
    "message": "团队不存在",
    "data": null
  }
  ```
  ```json
  {
    "code": 404,
    "message": "用户不是团队成员",
    "data": null
  }
  ```

### 4. 任务依赖管理

> 查看某任务的前置任务和后继任务时，直接调用 `GET /tasks/{id}` 查看任务详情；任务详情响应会包含 `predecessors` 和 `successors`。

#### 4.1 新增任务依赖关系
- **请求路径**：`/tasks/{taskId}/dependencies`
- **请求方式**：`POST`
- **认证**：需要
- **权限要求**：
  - 个人任务：只有任务创建者可操作
  - 团队任务：仅 `Owner` / `Admin`
- **路径参数**：
  - `taskId`：当前任务 ID
- **请求参数**（Body JSON）：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| dependsOnTaskId | long | 是 | 前置任务 ID |

- **响应数据**：
  - 添加成功时返回 `null`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "依赖关系添加成功",
    "data": null
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 400,
    "message": "任务不能依赖自身",
    "data": null
  }
  ```
  ```json
  {
    "code": 400,
    "message": "个人任务只能依赖当前用户自己的其他个人任务",
    "data": null
  }
  ```
  ```json
  {
    "code": 400,
    "message": "团队任务只能依赖同一团队中的其他任务",
    "data": null
  }
  ```
  ```json
  {
    "code": 409,
    "message": "依赖关系已存在",
    "data": null
  }
  ```
  ```json
  {
    "code": 403,
    "message": "无权执行该操作",
    "data": null
  }
  ```
  ```json
  {
  "code": 403,
  "message": "当前用户已不是该团队的有效成员",
  "data": null
  }
  ```
  ```json
  {
  "code": 409,
  "message": "团队已解散，无法继续操作团队任务",
  "data": null
  }
  ```

#### 4.2 删除任务依赖关系
- **请求路径**：`/tasks/{taskId}/dependencies/{dependsOnTaskId}`
- **请求方式**：`DELETE`
- **认证**：需要
- **权限要求**：
  - 个人任务：只有任务创建者可操作
  - 团队任务：仅 `Owner` / `Admin`
- **路径参数**：
  - `taskId`：当前任务 ID
  - `dependsOnTaskId`：前置任务 ID
- **请求参数**：无
- **响应数据**：
  - 删除成功时返回 `null`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "依赖关系删除成功",
    "data": null
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 404,
    "message": "依赖关系不存在",
    "data": null
  }
  ```
  ```json
  {
    "code": 403,
    "message": "无权执行该操作",
    "data": null
  }
  ```
  ```json
  {
  "code": 403,
  "message": "当前用户已不是该团队的有效成员",
  "data": null
  }
  ```
  ```json
  {
  "code": 409,
  "message": "团队已解散，无法继续操作团队任务",
  "data": null
  }
  ```

#### 4.3 Lab3 任务依赖规则说明
- **规则说明**：
  - 个人任务只能依赖当前用户自己的其他个人任务
  - 团队任务只能依赖同一团队中的其他任务
  - 如果某个任务存在未完成的前置任务，则该任务不能被修改为 `DONE`
  - 删除任务时，系统会同时删除该任务相关的依赖关系，但不会级联删除后继任务
- **失败响应示例**：
  ```json
  {
    "code": 400,
    "message": "当前任务存在未完成前置任务，不能标记为DONE",
    "data": null
  }
  ```

### 5. 团队生命周期管理

#### 5.1 成员主动离开团队
- **请求路径**：`/teams/{teamId}/leave`
- **请求方式**：`POST`
- **认证**：需要
- **权限要求**：仅 `Member` / `Admin`
- **路径参数**：
  - `teamId`：团队 ID
- **请求参数**：无
- **响应数据**：
  - 成功时返回 `null`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "已成功离开团队",
    "data": null
  }
  ```
- **规则说明**：
  - 用户离开团队后，不能再访问或操作该团队中的任务
  - 该成员被分配的未完成团队任务会自动变为未分配状态
  - 已完成任务保留历史负责人
  - 成员离开团队后，其历史成员记录会保留，用于支持权限失效判定与历史数据追踪
- **失败响应示例**：
  ```json
  {
    "code": 400,
    "message": "团队拥有者不能直接离开团队",
    "data": null
  }
  ```
  ```json
  {
    "code": 403,
    "message": "无权执行该操作",
    "data": null
  }
  ```
  ```json
  {
    "code": 404,
    "message": "团队不存在",
    "data": null
  }
  ```

#### 5.2 Owner 解散团队
- **请求路径**：`/teams/{teamId}/dissolve`
- **请求方式**：`POST`
- **认证**：需要
- **权限要求**：仅 `Owner`
- **路径参数**：
  - `teamId`：团队 ID
- **请求参数**：无
- **响应数据**：
  - 成功时返回 `null`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "团队已解散",
    "data": null
  }
  ```
- **规则说明**：
  - 团队解散后，团队状态会被标记为 `DISBANDED`
  - 团队成员关系、团队任务和任务依赖关系作为历史数据保留
  - 原团队成员不能继续通过普通团队空间访问或修改该团队任务
- **失败响应示例**：
  ```json
  {
    "code": 403,
    "message": "无权执行该操作",
    "data": null
  }
  ```
  ```json
  {
    "code": 404,
    "message": "团队不存在",
    "data": null
  }
  ```
  ```json
  {
    "code": 409,
    "message": "团队已解散",
    "data": null
  }
  ```

### 6. 补充说明

#### 6.1 角色权限补充说明
- 团队任务依赖关系的新增与删除，仅 `Owner` / `Admin` 可以操作。
- 个人任务依赖关系仅任务创建者本人可以操作。

#### 6.2 任务状态限制补充说明
- 当任务存在未完成前置任务时，后端会拒绝将该任务修改为 `DONE` 状态。
- 该限制同时适用于个人任务和团队任务。

#### 6.3 团队生命周期补充说明
- 成员离开或被移出团队后，不能继续访问或操作该团队任务。
- 团队解散后，团队普通空间不可访问，但相关历史数据会被保留。
