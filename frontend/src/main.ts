/**
 * 前端工程入口
 * - 技术栈：Vue 3 + TypeScript + Pinia + Vue Router
 * - 认证方式：JWT（存储在 localStorage）
 * - API 前缀：/api（通过 Vite 代理转发至后端）
 * - 核心模块：用户认证（登录/注册）、任务管理（增删改查/筛选/分页）
 */
import { createApp } from 'vue';
import { createPinia } from 'pinia';

import App from './App.vue';
import router from './router';

const app = createApp(App);

app.use(createPinia());
app.use(router);

app.mount('#app');
