<template>
  <div class="auth-page">
    <div class="auth-card">
      <h1>注册</h1>
      <form class="auth-form" @submit.prevent="handleRegister">
        <label for="register-username">用户名</label>
        <input
          id="register-username"
          v-model.trim="registerForm.username"
          type="text"
          placeholder="4-20 位字母、数字或下划线"
          maxlength="20"
          autocomplete="username"
          :disabled="loading"
          required
        />
        <p class="field-tip">用户名只能包含字母、数字、下划线，长度 4-20 位。</p>

        <label for="register-password">密码</label>
        <input
          id="register-password"
          v-model.trim="registerForm.password"
          type="password"
          placeholder="至少 6 位，需包含字母和数字"
          autocomplete="new-password"
          :disabled="loading"
          required
        />
        <p class="field-tip">密码必须包含字母和数字，且长度不少于 6 位。</p>

        <label for="confirm-password">确认密码</label>
        <input
          id="confirm-password"
          v-model.trim="confirmPassword"
          type="password"
          placeholder="请再次输入密码"
          autocomplete="new-password"
          :disabled="loading"
          required
        />

        <p class="field-tip">支持按 Enter 直接提交，提交期间会禁用输入避免重复注册。</p>
        <p v-if="errorMessage" class="error-message">{{ errorMessage }}</p>

        <button type="submit" :disabled="loading">
          {{ loading ? '注册中，请稍候...' : '注册' }}
        </button>

        <p class="switch-link">
          已有账号？
          <RouterLink to="/login">去登录</RouterLink>
        </p>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
/**
 * 注册页面组件
 * - 用户名规则：字母/数字/下划线，4~20 位
 * - 密码规则：至少 6 位，必须包含字母和数字
 * - 注册成功后自动跳转登录页
 */
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { authApi } from '@/api';

const router = useRouter();
const loading = ref(false);
const confirmPassword = ref('');
const errorMessage = ref('');

const registerForm = reactive({
  username: '',
  password: '',
});

const handleRegister = async () => {
  if (loading.value) {
    return;
  }

  if (!registerForm.username || !registerForm.password) {
    errorMessage.value = '请输入用户名和密码';
    return;
  }

  if (!/^\w{4,20}$/.test(registerForm.username)) {
    errorMessage.value = '用户名必须为 4-20 位字母、数字或下划线';
    return;
  }

  if (!/^(?=.*[A-Za-z])(?=.*\d).{6,}$/.test(registerForm.password)) {
    errorMessage.value = '密码至少 6 位，且必须包含字母和数字';
    return;
  }

  if (registerForm.password !== confirmPassword.value) {
    errorMessage.value = '两次输入的密码不一致';
    return;
  }

  loading.value = true;
  errorMessage.value = '';

  try {
    await authApi.register(registerForm);
    alert('注册成功，请登录');
    await router.push('/login');
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '注册失败';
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
    radial-gradient(circle at top, rgba(16, 185, 129, 0.2), transparent 45%),
    linear-gradient(135deg, #f0fdf4 0%, #f7fffb 100%);
}

.auth-card {
  width: min(100%, 420px);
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
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease,
    opacity 0.2s ease;
}

input:focus {
  outline: none;
  border-color: #16a34a;
  box-shadow: 0 0 0 3px rgba(22, 163, 74, 0.12);
}

input:disabled {
  opacity: 0.72;
  background: #f8fafc;
}

button {
  margin-top: 8px;
  border: none;
  border-radius: 10px;
  padding: 12px 14px;
  background: #16a34a;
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

.field-tip {
  margin: -4px 0 0;
  color: #64748b;
  font-size: 12px;
}

.switch-link {
  margin: 8px 0 0;
  text-align: center;
  color: #6b7280;
}

.switch-link a {
  color: #16a34a;
  text-decoration: none;
}
</style>
