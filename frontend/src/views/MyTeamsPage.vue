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
          <span class="role-pill" :class="`role-pill-${team.role.toLowerCase()}`">
            {{ roleText[team.role] }}
          </span>
        </article>
      </div>
    </section>

    <transition name="toast">
      <p v-if="noticeMessage" class="toast-message">{{ noticeMessage }}</p>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { teamApi } from '@/api';
import type { MyTeam, TeamRole } from '@/types/team';

const router = useRouter();
const teams = ref<MyTeam[]>([]);
const loading = ref(false);
const noticeMessage = ref('');

const roleText: Record<TeamRole, string> = {
  OWNER: '拥有者',
  ADMIN: '管理员',
  MEMBER: '成员',
};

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
}
</style>
