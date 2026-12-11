# Group7 前端

前端用 Vue 3、TypeScript、Vite 和 Vue Router 实现登录、个人任务、团队空间等页面。`src/api/` 封装业务 API，`src/utils/http.ts` 统一配置相对 `/api` 路径和 JWT 请求头。

## Docker Compose

在仓库根目录按[项目 README](../README.md#安装与启动)准备 `.env`，随后运行：

```bash
docker compose up -d --build --wait --wait-timeout 300
```

默认从 [http://localhost:8088](http://localhost:8088) 访问。前端镜像先用 Node.js 24 执行 `npm ci` 和 `npm run build`，再交由 Nginx 提供 `dist/` 的构建产物。Nginx 将 `/api` 请求代理到 `backend:8080`，并为 Vue Router 页面提供刷新回退。`/healthz` 和前端入口可按[部署指南](../docs/deployment.md#启动检查与停止)检查。

## 本地开发

安装 Node.js 24（与前端镜像一致）及 npm。先按[本地开发指南](../docs/local-setup.md)准备后端。从 `frontend/` 目录运行：

```bash
npm ci
npm run dev
```

默认访问 [http://localhost:5173](http://localhost:5173)。Vite 将同源的 `/api` 请求转发到 `http://localhost:8080`。连接 Compose 部署的应用时，请使用 Compose 提供的 `8088` 入口。

## 构建与测试

```bash
npm run build
npm run test:unit -- --run
npx playwright install
npm run test:e2e
```

`npm run build` 包含 TypeScript 类型检查和生产构建。Playwright 在本地默认启动 Vite 开发服务，在 CI 中使用构建预览，因此 CI 运行端到端测试前要先构建。部署健康检查和 API 转发检查见[部署指南](../docs/deployment.md#启动检查与停止)。
