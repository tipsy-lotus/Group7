# 接口文档

## 通用说明
- **Base URL**：`http://localhost:8080/api`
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

### 2. 个人任务管理

#### 2.1 查看任务列表
- **请求路径**：`/tasks`
- **请求方式**：`GET`
- **认证**：需要
- **权限要求**：登录用户即可
- **路径参数**：无
- **查询参数**（可选）：

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| page | int | 1 | 页码，从 1 开始 |
| size | int | 10 | 每页条数 |
| status | string | 无 | 状态筛选：`TODO`、`DOING`、`DONE` |
| priority | string | 无 | 优先级筛选：`LOW`、`MEDIUM`、`HIGH` |
| sort | string | 无 | 排序字段，如 `deadline,asc` 或 `createdAt,desc` |

- **响应数据**：
  - `total`：总记录数
  - `page`：当前页码
  - `size`：每页条数
  - `totalPages`：总页数
  - `tasks`：任务列表
  - 每个任务字段包括：`id`、`title`、`description`、`status`、`priority`、`deadline`、`assigneeId`、`createdAt`、`updatedAt`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "success",
    "data": {
      "total": 15,
      "page": 1,
      "size": 10,
      "totalPages": 2,
      "tasks": [
        {
          "id": 1,
          "title": "产品设计",
          "description": "完成详细的产品设计",
          "status": "TODO",
          "priority": "MEDIUM",
          "deadline": "2026-04-10 23:59:59",
          "assigneeId": null,
          "createdAt": "2026-03-27 10:00:00",
          "updatedAt": "2026-03-27 10:00:00"
        }
      ]
    }
  }
  ```

#### 2.2 查看单个任务详情
- **请求路径**：`/tasks/{id}`
- **请求方式**：`GET`
- **认证**：需要
- **权限要求**：任务所属用户可访问
- **路径参数**：
  - `id`：任务 ID
- **请求参数**：无
- **响应数据**：
  - 返回单个任务详情
  - 字段包括：`id`、`title`、`description`、`status`、`priority`、`deadline`、`assigneeId`、`createdAt`、`updatedAt`
- **成功响应**：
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
      "assigneeId": null,
      "createdAt": "2026-03-27 10:00:00",
      "updatedAt": "2026-03-27 10:00:00"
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

#### 2.3 创建任务
- **请求路径**：`/tasks`
- **请求方式**：`POST`
- **认证**：需要
- **权限要求**：登录用户即可
- **路径参数**：无
- **请求参数**（Body JSON）：

| 字段 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| title | string | 是 | - | 标题，长度 1-100 |
| description | string | 否 | - | 描述 |
| status | string | 否 | `TODO` | 状态：`TODO`、`DOING`、`DONE` |
| priority | string | 否 | `MEDIUM` | 优先级：`LOW`、`MEDIUM`、`HIGH` |
| deadline | datetime | 是 | - | 截止时间 |
| assigneeId | long | 否 | - | 分配对象 ID，个人任务通常为 `null` |

- **响应数据**：
  - 返回创建成功后的任务信息
- **成功响应**：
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
      "assigneeId": null,
      "createdAt": "2026-03-27 10:05:00",
      "updatedAt": "2026-03-27 10:05:00"
    }
  }
  ```

#### 2.4 修改任务
- **请求路径**：`/tasks/{id}`
- **请求方式**：`PUT`
- **认证**：需要
- **权限要求**：任务所属用户可修改
- **路径参数**：
  - `id`：任务 ID
- **请求参数**（Body JSON，可包含以下任意字段）：

| 字段 | 类型 | 说明 |
|------|------|------|
| title | string | 新标题 |
| description | string | 新描述 |
| status | string | 新状态：`TODO`、`DOING`、`DONE` |
| priority | string | 新优先级：`LOW`、`MEDIUM`、`HIGH` |
| deadline | datetime | 新截止时间 |
| assigneeId | long | 新分配对象，个人任务通常为 `null` |

- **响应数据**：
  - 返回更新后的任务信息
- **成功响应**：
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
      "assigneeId": null,
      "createdAt": "2026-03-27 10:00:00",
      "updatedAt": "2026-03-27 11:00:00"
    }
  }
  ```

#### 2.5 删除任务
- **请求路径**：`/tasks/{id}`
- **请求方式**：`DELETE`
- **认证**：需要
- **权限要求**：任务所属用户可删除
- **路径参数**：
  - `id`：任务 ID
- **请求参数**：无
- **响应数据**：
  - 删除成功时返回 `null`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "删除成功",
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
  - 返回当前用户所在的所有团队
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

### 4. 团队任务管理

#### 4.1 查看团队任务列表
- **请求路径**：`/teams/{teamId}/tasks`
- **请求方式**：`GET`
- **认证**：需要
- **权限要求**：团队成员均可访问
- **路径参数**：
  - `teamId`：团队 ID
- **请求参数**（可选）：

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| page | int | 1 | 页码，从 1 开始 |
| size | int | 10 | 每页条数 |
| status | string | 无 | 状态筛选：`TODO`、`DOING`、`DONE` |
| priority | string | 无 | 优先级筛选：`LOW`、`MEDIUM`、`HIGH` |
| sort | string | 无 | 排序字段，如 `deadline,asc` 或 `createdAt,desc` |

- **响应数据**：
  - 返回指定团队中的任务分页列表
  - `data` 包括：`total`、`page`、`size`、`totalPages`、`tasks`
  - 每个任务字段包括：`id`、`title`、`description`、`status`、`priority`、`deadline`、`assigneeId`、`createdAt`、`updatedAt`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "success",
    "data": {
      "total": 8,
      "page": 1,
      "size": 10,
      "totalPages": 1,
      "tasks": [
        {
          "id": 11,
          "title": "团队任务示例",
          "description": "完成 Lab2 开发",
          "status": "TODO",
          "priority": "HIGH",
          "deadline": "2026-05-20 23:59:59",
          "assigneeId": 3,
          "createdAt": "2026-04-29 12:00:00",
          "updatedAt": "2026-04-29 12:00:00"
        }
      ]
    }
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

#### 4.2 查看团队任务详情
- **请求路径**：`/teams/{teamId}/tasks/{taskId}`
- **请求方式**：`GET`
- **认证**：需要
- **权限要求**：团队成员均可访问
- **路径参数**：
  - `teamId`：团队 ID
  - `taskId`：任务 ID
- **请求参数**：无
- **响应数据**：
  - 返回指定团队任务的详细信息
  - 字段包括：`id`、`title`、`description`、`status`、`priority`、`deadline`、`assigneeId`、`createdAt`、`updatedAt`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "success",
    "data": {
      "id": 11,
      "title": "团队任务示例",
      "description": "完成 Lab2 开发",
      "status": "TODO",
      "priority": "HIGH",
      "deadline": "2026-05-20 23:59:59",
      "assigneeId": 3,
      "createdAt": "2026-04-29 12:00:00",
      "updatedAt": "2026-04-29 12:00:00"
    }
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 403,
    "message": "无权访问该团队任务",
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
    "message": "任务不存在",
    "data": null
  }
  ```

#### 4.3 创建团队任务
- **请求路径**：`/teams/{teamId}/tasks`
- **请求方式**：`POST`
- **认证**：需要
- **权限要求**：仅 `Owner` / `Admin`
- **路径参数**：
  - `teamId`：团队 ID
- **请求参数**（Body JSON）：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| title | string | 是 | 任务标题，长度不超过 100 |
| description | string | 否 | 任务描述 |
| priority | string | 否 | 优先级：`LOW`、`MEDIUM`、`HIGH`，默认 `MEDIUM` |
| deadline | datetime | 是 | 截止时间 |
| assigneeId | long | 否 | 分配给的团队成员 ID，可为空 |

- **响应数据**：
  - 返回新建成功的团队任务信息
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "创建成功",
    "data": {
      "id": 11,
      "title": "团队任务示例",
      "description": "完成 Lab2 开发",
      "status": "TODO",
      "priority": "HIGH",
      "deadline": "2026-05-20 23:59:59",
      "assigneeId": 3,
      "createdAt": "2026-04-29 12:00:00",
      "updatedAt": "2026-04-29 12:00:00"
    }
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 400,
    "message": "只能将任务分配给团队成员",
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

#### 4.4 修改团队任务
- **请求路径**：`/teams/{teamId}/tasks/{taskId}`
- **请求方式**：`PUT`
- **认证**：需要
- **权限要求**：
  - `Owner` / `Admin`：可修改全部字段
  - `Member`：只能修改分配给自己的任务状态
- **路径参数**：
  - `teamId`：团队 ID
  - `taskId`：任务 ID
- **请求参数**（Body JSON，可包含以下任意字段）：

| 字段 | 类型 | 说明 |
|------|------|------|
| title | string | 新标题 |
| description | string | 新描述 |
| status | string | 新状态：`TODO`、`DOING`、`DONE` |
| priority | string | 新优先级：`LOW`、`MEDIUM`、`HIGH` |
| deadline | datetime | 新截止时间 |
| assigneeId | long | 新分配对象 |

- **响应数据**：
  - 返回更新后的团队任务信息
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "更新成功",
    "data": {
      "id": 11,
      "title": "更新后的团队任务",
      "description": "新的任务描述",
      "status": "DOING",
      "priority": "HIGH",
      "deadline": "2026-05-22 20:00:00",
      "assigneeId": 3,
      "createdAt": "2026-04-29 12:00:00",
      "updatedAt": "2026-04-29 15:00:00"
    }
  }
  ```
- **失败响应示例**：
  ```json
  {
    "code": 403,
    "message": "成员只能修改分配给自己的任务状态",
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

#### 4.5 删除团队任务
- **请求路径**：`/teams/{teamId}/tasks/{taskId}`
- **请求方式**：`DELETE`
- **认证**：需要
- **权限要求**：仅 `Owner` / `Admin`
- **路径参数**：
  - `teamId`：团队 ID
  - `taskId`：任务 ID
- **请求参数**：无
- **响应数据**：
  - 删除成功时返回 `null`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "删除成功",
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

#### 4.6 分配团队任务
- **请求路径**：`/teams/{teamId}/tasks/{taskId}/assignee`
- **请求方式**：`PUT`
- **认证**：需要
- **权限要求**：仅 `Owner` / `Admin`
- **路径参数**：
  - `teamId`：团队 ID
  - `taskId`：任务 ID
- **请求参数**（Body JSON）：

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| assigneeId | long | 是 | 分配给的团队成员 ID |

- **响应数据**：
  - 返回更新后的任务信息，重点体现在 `assigneeId`
- **成功响应**：
  ```json
  {
    "code": 0,
    "message": "分配成功",
    "data": {
      "id": 11,
      "title": "团队任务示例",
      "description": "完成 Lab2 开发",
      "status": "TODO",
      "priority": "HIGH",
      "deadline": "2026-05-20 23:59:59",
      "assigneeId": 4,
      "createdAt": "2026-04-29 12:00:00",
      "updatedAt": "2026-04-29 16:00:00"
    }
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
    "code": 400,
    "message": "只能将任务分配给团队成员",
    "data": null
  }
  ```
