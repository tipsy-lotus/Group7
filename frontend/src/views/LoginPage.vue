<template>
  <div class="auth-page">
    <div class="auth-card">
      <h1>登录</h1>
      <form class="auth-form" @submit.prevent="handleLogin">
        <label for="username">用户名</label>
        <input
          id="username"
          v-model.trim="loginForm.username"
          type="text"
          placeholder="请输入用户名"
          required
        />

        <label for="password">密码</label>
        <input
          id="password"
          v-model.trim="loginForm.password"
          type="password"
          placeholder="请输入密码"
          required
        />

        <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>

        <button type="submit" :disabled="loading">
          {{ loading ? '登录中...' : '登录' }}
        </button>

        <p class="switch-link">
          还没有账号？
          <RouterLink to="/register">立即注册</RouterLink>
        </p>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { authApi } from '@/api';
import type { LoginData } from '@/types/user';

const router = useRouter();
const loading = ref(false);
const errorMessage = ref('');

const loginForm = reactive({
  username: '',
  password: '',
});

const handleLogin = async () => {
  if (!loginForm.username || !loginForm.password) {
    errorMessage.value = '请输入用户名和密码';
    return;
  }

  loading.value = true;
  errorMessage.value = '';

  try {
    const loginData: LoginData = await authApi.login({
      username: loginForm.username,
      password: loginForm.password,
    });

    localStorage.setItem('token', loginData.token);
    localStorage.setItem('username', loginData.username);
    localStorage.setItem('userId', String(loginData.userId));

    await router.push('/tasks');
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '登录失败';
  } finally {
    loading.value = false;
  }
};
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 24px;
  background:
    radial-gradient(circle at top, rgba(74, 144, 226, 0.2), transparent 45%),
    linear-gradient(135deg, #eef4ff 0%, #f8fbff 100%);
}

.auth-card {
  width: min(100%, 400px);
  background: #fff;
  border-radius: 20px;
  padding: 32px;
  box-shadow: 0 20px 60px rgba(31, 41, 55, 0.12);
}

h1 {
  margin: 0 0 24px;
  text-align: center;
  color: #1f2937;
}

.auth-form {
  display: grid;
  gap: 12px;
}

label {
  color: #4b5563;
  font-size: 14px;
}

input {
  width: 100%;
  border: 1px solid #d1d5db;
  border-radius: 10px;
  padding: 12px 14px;
  font-size: 15px;
}

button {
  margin-top: 8px;
  border: none;
  border-radius: 10px;
  padding: 12px 14px;
  background: #2563eb;
  color: #fff;
  cursor: pointer;
  font-size: 15px;
}

button:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.error-message {
  margin: 0;
  color: #dc2626;
  font-size: 14px;
}

.switch-link {
  margin: 8px 0 0;
  text-align: center;
  color: #6b7280;
}

.switch-link a {
  color: #2563eb;
  text-decoration: none;
}
</style>
