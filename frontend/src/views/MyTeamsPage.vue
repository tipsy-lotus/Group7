<template>
  <div class="teams-page">
    <header class="page-header">
      <div class="hero-copy">
        <p class="eyebrow">团队协作</p>
        <h1>我的团队</h1>
        <p class="hero-subtitle">查看当前账号加入的团队，以及你在团队中的权限角色。</p>
      </div>

      <div class="header-actions">
        <RouterLink class="secondary-btn" to="/tasks">个人任务</RouterLink>
        <button class="secondary-btn" type="button" @click="handleLogout">退出登录</button>
      </div>
    </header>

    <section class="panel">
      <div class="section-title">
        <h2>创建团队</h2>
        <span class="section-note">创建者会自动成为团队拥有者</span>
      </div>

      <form class="team-form" @submit.prevent="createTeam">
        <label class="field-group">
          <span class="field-label">
            团队名称
            <span class="required-mark">*</span>
          </span>
          <input
            v-model.trim="createForm.name"
            type="text"
            maxlength="50"
            placeholder="例如：Group7 Lab2"
            :disabled="creatingTeam"
            required
          />
        </label>
        <p class="form-tip" :class="{ 'form-error': Boolean(nameError) }">
          {{ nameError || '团队名称长度为 2-50 个字符。' }}
        </p>

        <label class="field-group">
          <span class="field-label">团队描述</span>
          <textarea
            v-model.trim="createForm.description"
            maxlength="200"
            placeholder="记录团队用途或项目说明（可选）"
            :disabled="creatingTeam"
          />
        </label>

        <div class="form-actions">
          <button class="primary-btn" type="submit" :disabled="creatingTeam">
            {{ creatingTeam ? '创建中...' : '创建团队' }}
          </button>
        </div>
      </form>
    </section>

    <section class="panel">
      <div class="section-title">
        <h2>团队列表</h2>
        <button class="secondary-btn" type="button" :disabled="loading" @click="loadTeams">
          {{ loading ? '刷新中...' : '刷新' }}
        </button>
      </div>

      <p v-if="loading" class="empty-state">正在加载团队...</p>
      <p v-else-if="teams.length === 0" class="empty-state">当前还没有加入任何团队。</p>

      <div v-else class="team-list">
        <article v-for="team in teams" :key="team.teamId" class="team-card">
          <div>
            <h3>{{ team.teamName }}</h3>
            <p>团队 ID：{{ team.teamId }}</p>
          </div>
          <div class="team-card-actions">
            <span class="role-pill" :class="`role-pill-${team.role.toLowerCase()}`">
              {{ roleText[team.role] }}
            </span>
            <RouterLink class="secondary-btn" :to="`/teams/${team.teamId}`">进入团队</RouterLink>
          </div>
        </article>
      </div>
    </section>

    <transition name="toast">
      <p v-if="noticeMessage" class="toast-message">{{ noticeMessage }}</p>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { teamApi } from '@/api';
import type { CreateTeamData } from '@/types/team';
import type { MyTeam, TeamRole } from '@/types/team';

const router = useRouter();
const teams = ref<MyTeam[]>([]);
const loading = ref(false);
const creatingTeam = ref(false);
const noticeMessage = ref('');

const createForm = reactive<CreateTeamData>({
  name: '',
  description: '',
});

const roleText: Record<TeamRole, string> = {
  OWNER: '拥有者',
  ADMIN: '管理员',
  MEMBER: '成员',
};

const nameError = computed(() => {
  if (!createForm.name) return '';
  if (createForm.name.length < 2) return '团队名称至少需要 2 个字符。';
  if (createForm.name.length > 50) return '团队名称不能超过 50 个字符。';
  return '';
});

const showNotice = (message: string) => {
  noticeMessage.value = message;
  window.setTimeout(() => {
    if (noticeMessage.value === message) {
      noticeMessage.value = '';
    }
  }, 2200);
};

const loadTeams = async () => {
  loading.value = true;

  try {
    teams.value = await teamApi.getMyTeams();
  } catch (error) {
    console.error('加载团队失败', error);
    teams.value = [];
    showNotice('团队加载失败，请稍后重试');
  } finally {
    loading.value = false;
  }
};

const resetCreateForm = () => {
  createForm.name = '';
  createForm.description = '';
};

const createTeam = async () => {
  if (creatingTeam.value) return;

  if (!createForm.name || nameError.value) {
    showNotice(nameError.value || '请填写团队名称');
    return;
  }

  creatingTeam.value = true;

  try {
    await teamApi.createTeam({
      name: createForm.name,
      description: createForm.description || undefined,
    });
    resetCreateForm();
    await loadTeams();
    showNotice('团队创建成功');
  } catch (error) {
    console.error('创建团队失败', error);
  } finally {
    creatingTeam.value = false;
  }
};

const handleLogout = async () => {
  localStorage.removeItem('token');
  localStorage.removeItem('username');
  localStorage.removeItem('userId');
  await router.push('/login');
};

onMounted(() => {
  void loadTeams();
});
</script>

<style scoped>
.teams-page {
  min-height: 100vh;
  padding: 32px 20px 48px;
  background:
    radial-gradient(circle at top right, rgba(14, 165, 233, 0.18), transparent 28%),
    linear-gradient(180deg, #f8fbff 0%, #eef5ff 100%);
}

.page-header,
.panel {
  width: min(100%, 960px);
  margin: 0 auto 20px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 8px 0 4px;
}

.hero-copy {
  display: grid;
  gap: 6px;
}

.eyebrow {
  margin: 0;
  color: #2563eb;
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 0.12em;
}

.hero-subtitle {
  margin: 0;
  color: #64748b;
  font-size: 15px;
}

.header-actions,
.section-title {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.section-title {
  justify-content: space-between;
  margin-bottom: 16px;
}

.section-note,
.field-label,
.form-tip {
  color: #64748b;
  font-size: 13px;
}

h1,
h2,
h3,
p {
  margin: 0;
}

.panel {
  background: rgba(255, 255, 255, 0.88);
  backdrop-filter: blur(10px);
  border: 1px solid rgba(255, 255, 255, 0.8);
  border-radius: 24px;
  padding: 24px;
  box-shadow: 0 18px 50px rgba(15, 23, 42, 0.08);
}

.team-form {
  display: grid;
  gap: 12px;
}

.field-group {
  display: grid;
  gap: 8px;
}

.field-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
}

.required-mark,
.form-error {
  color: #dc2626;
  font-weight: 700;
}

input,
textarea,
button {
  font: inherit;
}

input,
textarea {
  width: 100%;
  border: 1px solid #dbe4f0;
  border-radius: 12px;
  padding: 12px 14px;
  background: #fff;
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease,
    opacity 0.2s ease;
}

input:focus,
textarea:focus {
  outline: none;
  border-color: #60a5fa;
  box-shadow: 0 0 0 3px rgba(96, 165, 250, 0.14);
}

input:disabled,
textarea:disabled {
  opacity: 0.72;
  background: #f8fafc;
}

textarea {
  min-height: 92px;
  resize: vertical;
}

.form-actions {
  display: flex;
  justify-content: flex-end;
}

.team-list {
  display: grid;
  gap: 14px;
}

.team-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 18px;
  border: 1px solid #e5edf7;
  border-radius: 18px;
  background: #fff;
}

.team-card p {
  margin-top: 8px;
  color: #64748b;
  font-size: 14px;
}

.team-card-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.role-pill {
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  padding: 6px 12px;
  font-size: 13px;
  font-weight: 700;
  white-space: nowrap;
}

.role-pill-owner {
  background: #eff6ff;
  color: #1d4ed8;
}

.role-pill-admin {
  background: #fff7ed;
  color: #c2410c;
}

.role-pill-member {
  background: #f0fdf4;
  color: #166534;
}

.secondary-btn {
  border: none;
  border-radius: 12px;
  padding: 10px 16px;
  background: #e5eefc;
  color: #1d4ed8;
  cursor: pointer;
  font: inherit;
  text-decoration: none;
}

.primary-btn {
  border: none;
  border-radius: 12px;
  padding: 10px 16px;
  background: #2563eb;
  color: #fff;
  cursor: pointer;
  font: inherit;
}

.primary-btn:disabled,
.secondary-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.empty-state {
  padding: 16px 0;
  color: #64748b;
  text-align: center;
}

.toast-message {
  position: fixed;
  right: 20px;
  bottom: 20px;
  margin: 0;
  padding: 12px 16px;
  border-radius: 14px;
  background: #111827;
  color: #fff;
  box-shadow: 0 18px 36px rgba(15, 23, 42, 0.2);
}

.toast-enter-active,
.toast-leave-active {
  transition: all 0.2s ease;
}

.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(8px);
}

@media (max-width: 640px) {
  .page-header,
  .team-card {
    align-items: flex-start;
    flex-direction: column;
  }

  .team-card-actions {
    justify-content: flex-start;
  }
}
</style>
