import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router';

const routes: RouteRecordRaw[] = [
  { path: '/', redirect: '/login' },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/LoginPage.vue'),
    meta: { guestOnly: true },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/RegisterPage.vue'),
    meta: { guestOnly: true },
  },
  {
    path: '/tasks',
    name: 'Tasks',
    component: () => import('@/views/TasksPage.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/teams',
    name: 'MyTeams',
    component: () => import('@/views/MyTeamsPage.vue'),
    meta: { requiresAuth: true },
  },
  {
    path: '/teams/:teamId',
    name: 'TeamSpace',
    component: () => import('@/views/TeamSpacePage.vue'),
    meta: { requiresAuth: true },
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

router.beforeEach((to) => {
  const hasToken = Boolean(localStorage.getItem('token'));

  if (to.meta.requiresAuth && !hasToken) {
    return '/login';
  }

  if (to.meta.guestOnly && hasToken) {
    return '/tasks';
  }

  return true;
});

export default router;
