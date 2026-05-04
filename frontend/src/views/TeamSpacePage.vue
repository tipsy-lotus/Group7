<template>
  <div class="team-space-page">
    <header class="page-header">
      <div class="hero-copy">
        <p class="eyebrow">团队空间</p>
        <h1>{{ currentTeamName }}</h1>
        <p class="hero-subtitle">查看团队成员、角色和当前团队下的任务。</p>
      </div>

      <div class="header-actions">
        <RouterLink class="secondary-btn" to="/teams">我的团队</RouterLink>
        <RouterLink class="secondary-btn" to="/tasks">个人任务</RouterLink>
      </div>
    </header>

    <section class="stats-grid">
      <article class="stat-card">
        <span class="stat-label">我的角色</span>
        <strong class="stat-value stat-value-text">{{ currentRoleText }}</strong>
        <span class="stat-note">后续操作会根据角色控制入口</span>
      </article>
      <article class="stat-card">
        <span class="stat-label">团队成员</span>
        <strong class="stat-value">{{ members.length }}</strong>
        <span class="stat-note">当前团队可协作用户数</span>
      </article>
      <article class="stat-card">
        <span class="stat-label">团队任务</span>
        <strong class="stat-value">{{ totalTasks }}</strong>
        <span class="stat-note">团队空间内的全部任务</span>
      </article>
    </section>

    <section class="panel">
      <div class="section-title">
        <h2>成员列表</h2>
        <button class="secondary-btn" type="button" :disabled="loadingMembers" @click="loadMembers">
          {{ loadingMembers ? '刷新中...' : '刷新成员' }}
        </button>
      </div>

      <p v-if="loadingMembers" class="empty-state">正在加载成员...</p>
      <p v-else-if="members.length === 0" class="empty-state">暂无成员数据。</p>

      <div v-else class="member-list">
        <article v-for="member in members" :key="member.userId" class="member-card">
          <div>
            <h3>{{ member.username }}</h3>
            <p>用户 ID：{{ member.userId }}</p>
          </div>
          <span class="role-pill" :class="`role-pill-${member.role.toLowerCase()}`">
            {{ roleText[member.role] }}
          </span>
        </article>
      </div>
    </section>

    <section class="panel">
      <div class="section-title">
        <h2>团队任务</h2>
        <button class="secondary-btn" type="button" :disabled="loadingTasks" @click="loadTasks">
          {{ loadingTasks ? '刷新中...' : '刷新任务' }}
        </button>
      </div>

      <p v-if="loadingTasks" class="empty-state">正在加载团队任务...</p>
      <p v-else-if="tasks.length === 0" class="empty-state">当前团队还没有任务。</p>

      <div v-else class="task-list">
        <article v-for="task in tasks" :key="task.id" class="task-card">
          <div class="task-card-top">
            <div>
              <h3>{{ task.title }}</h3>
              <p v-if="task.description">{{ task.description }}</p>
            </div>
            <span class="status-pill" :class="`status-pill-${task.status.toLowerCase()}`">
              {{ statusText[task.status] }}
            </span>
          </div>

          <div class="meta-row">
            <span :class="['badge', `priority-${task.priority.toLowerCase()}`]">
              {{ priorityText[task.priority] }}
            </span>
            <span>执行者：{{ getAssigneeName(task.assigneeId) }}</span>
            <span v-if="task.deadline">截止：{{ formatDisplayDate(task.deadline) }}</span>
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
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { taskApi, teamApi } from '@/api';
import type { Task } from '@/types/task';
import type { MyTeam, TeamMember, TeamRole } from '@/types/team';

const route = useRoute();
const router = useRouter();
const teamId = Number(route.params.teamId);
const teams = ref<MyTeam[]>([]);
const members = ref<TeamMember[]>([]);
const tasks = ref<Task[]>([]);
const totalTasks = ref(0);
const loadingMembers = ref(false);
const loadingTasks = ref(false);
const noticeMessage = ref('');

const roleText: Record<TeamRole, string> = {
  OWNER: '拥有者',
  ADMIN: '管理员',
  MEMBER: '成员',
};

const statusText: Record<Task['status'], string> = {
  TODO: '待办',
  DOING: '进行中',
  DONE: '已完成',
};

const priorityText: Record<Task['priority'], string> = {
  LOW: '低优先级',
  MEDIUM: '中优先级',
  HIGH: '高优先级',
};

const currentTeam = computed(() => teams.value.find((team) => team.teamId === teamId));
const currentTeamName = computed(() => currentTeam.value?.teamName || `团队 ${teamId}`);
const currentRoleText = computed(() => {
  if (!currentTeam.value) return '加载中';
  return roleText[currentTeam.value.role];
});

const showNotice = (message: string) => {
  noticeMessage.value = message;
  window.setTimeout(() => {
    if (noticeMessage.value === message) {
      noticeMessage.value = '';
    }
  }, 2200);
};

const formatDisplayDate = (value?: string) => {
  if (!value) return '';
  return value.replace('T', ' ');
};

const getAssigneeName = (assigneeId?: number | null) => {
  if (!assigneeId) return '未分配';
  return members.value.find((member) => member.userId === assigneeId)?.username || `用户 ${assigneeId}`;
};

const loadTeamProfile = async () => {
  try {
    teams.value = await teamApi.getMyTeams();
  } catch (error) {
    console.error('加载团队信息失败', error);
    showNotice('团队信息加载失败');
  }
};

const loadMembers = async () => {
  loadingMembers.value = true;

  try {
    members.value = await teamApi.getTeamMembers(teamId);
  } catch (error) {
    console.error('加载团队成员失败', error);
    members.value = [];
    showNotice('成员加载失败');
  } finally {
    loadingMembers.value = false;
  }
};

const loadTasks = async () => {
  loadingTasks.value = true;

  try {
    const data = await taskApi.getTasks({ page: 1, size: 50, teamId });
    tasks.value = data.tasks;
    totalTasks.value = data.total;
  } catch (error) {
    console.error('加载团队任务失败', error);
    tasks.value = [];
    totalTasks.value = 0;
    showNotice('任务加载失败');
  } finally {
    loadingTasks.value = false;
  }
};

onMounted(async () => {
  if (!Number.isInteger(teamId) || teamId <= 0) {
    await router.push('/teams');
    return;
  }

  await Promise.all([loadTeamProfile(), loadMembers(), loadTasks()]);
});
</script>

<style scoped>
.team-space-page {
  min-height: 100vh;
  padding: 32px 20px 48px;
  background:
    radial-gradient(circle at top right, rgba(14, 165, 233, 0.18), transparent 28%),
    linear-gradient(180deg, #f8fbff 0%, #eef5ff 100%);
}

.page-header,
.panel,
.stats-grid {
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

.hero-subtitle,
.stat-note,
.stat-label,
.meta-row,
.member-card p,
.task-card p {
  color: #64748b;
}

.hero-subtitle {
  margin: 0;
  font-size: 15px;
}

.header-actions,
.section-title,
.task-card-top,
.meta-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.section-title,
.task-card-top {
  justify-content: space-between;
}

.section-title {
  margin-bottom: 16px;
}

h1,
h2,
h3,
p {
  margin: 0;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.stat-card,
.panel {
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid rgba(255, 255, 255, 0.8);
  box-shadow: 0 18px 50px rgba(15, 23, 42, 0.08);
}

.stat-card {
  display: grid;
  gap: 8px;
  padding: 20px;
  border-radius: 22px;
}

.stat-value {
  font-size: 34px;
  line-height: 1;
  color: #0f172a;
}

.stat-value-text {
  font-size: 26px;
}

.panel {
  backdrop-filter: blur(10px);
  border-radius: 24px;
  padding: 24px;
}

.member-list,
.task-list {
  display: grid;
  gap: 14px;
}

.member-card,
.task-card {
  border: 1px solid #e5edf7;
  border-radius: 18px;
  padding: 18px;
  background: #fff;
}

.member-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
}

.member-card p,
.task-card p {
  margin-top: 8px;
  font-size: 14px;
}

.role-pill,
.status-pill,
.badge {
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 700;
  white-space: nowrap;
}

.role-pill,
.status-pill {
  padding: 6px 12px;
}

.badge {
  padding: 4px 10px;
}

.role-pill-owner,
.status-pill-doing {
  background: #eff6ff;
  color: #1d4ed8;
}

.role-pill-admin,
.priority-high {
  background: #fff7ed;
  color: #c2410c;
}

.role-pill-member,
.status-pill-done,
.priority-low {
  background: #f0fdf4;
  color: #166534;
}

.status-pill-todo {
  background: #e2e8f0;
  color: #475569;
}

.priority-medium {
  background: #fef3c7;
  color: #92400e;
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
  .member-card,
  .task-card-top {
    align-items: flex-start;
    flex-direction: column;
  }

  .stats-grid {
    grid-template-columns: 1fr;
  }
}
</style>
