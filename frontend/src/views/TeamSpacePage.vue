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

    <section class="panel permission-panel">
      <div class="section-title">
        <h2>当前权限</h2>
        <span class="section-note">{{ teamTaskAccessText }}</span>
      </div>
      <div class="rule-list">
        <span v-for="rule in roleCapabilities" :key="rule" class="rule-item">{{ rule }}</span>
      </div>
    </section>

    <section class="panel lifecycle-panel">
      <div class="section-title">
        <h2>团队生命周期</h2>
        <span class="section-note">{{ lifecycleHintText }}</span>
      </div>

      <div v-if="currentTeam?.role === 'OWNER'" class="lifecycle-grid">
        <p class="form-tip">后端不允许 Owner 直接离开团队；Owner 可以解散团队，历史任务和依赖记录会保留，但团队空间将不可继续访问。</p>
        <button class="danger-btn" type="button" @click="dissolveCurrentTeam">
          解散团队
        </button>
      </div>

      <div v-else class="lifecycle-grid">
        <p class="form-tip">成员或管理员离开后，后端会将其负责的未完成团队任务改为未分配。</p>
        <button class="secondary-btn" type="button" @click="leaveCurrentTeam">
          退出团队
        </button>
      </div>
    </section>

    <section class="panel">
      <div class="section-title">
        <h2>成员列表</h2>
        <div class="section-actions">
          <span v-if="canManageMembers" class="section-note">{{ memberManageHintText }}</span>
          <button class="secondary-btn" type="button" :disabled="loadingMembers" @click="loadMembers">
            {{ loadingMembers ? '刷新中...' : '刷新成员' }}
          </button>
        </div>
      </div>

      <form v-if="canManageMembers" class="member-form" @submit.prevent="addMember">
        <label class="field-group">
          <span class="field-label">
            新成员用户名
            <span class="required-mark">*</span>
          </span>
          <input
            v-model.trim="memberForm.username"
            type="text"
            pattern="[A-Za-z0-9_]{4,20}"
            maxlength="20"
            placeholder="请输入完整用户名"
            :disabled="addingMember || !canSubmitMemberChanges"
            required
          />
        </label>

        <button class="primary-btn" type="submit" :disabled="addingMember || !canSubmitMemberChanges">
          {{ addingMember ? '添加中...' : '添加成员' }}
        </button>
      </form>
      <p v-if="canManageMembers" class="form-tip member-rule-tip">
        {{ memberRuleTipText }}
      </p>

      <p v-if="loadingMembers" class="empty-state">正在加载成员...</p>
      <p v-else-if="members.length === 0" class="empty-state">暂无成员数据。</p>

      <div v-else class="member-list">
        <article v-for="member in members" :key="member.userId" class="member-card">
          <div>
            <h3>{{ member.username }}</h3>
            <p>用户 ID：{{ member.userId }}</p>
          </div>
          <div class="member-actions">
            <span class="role-pill" :class="`role-pill-${member.role.toLowerCase()}`">
              {{ roleText[member.role] }}
            </span>
            <button
              v-if="canPromoteMember(member)"
              class="secondary-btn"
              type="button"
              :disabled="isMemberBusy(member.userId) || !canSubmitMemberChanges"
              @click="updateMemberRole(member, 'ADMIN')"
            >
              设为管理员
            </button>
            <button
              v-if="canDemoteAdmin(member)"
              class="secondary-btn"
              type="button"
              :disabled="isMemberBusy(member.userId) || !canSubmitMemberChanges"
              @click="updateMemberRole(member, 'MEMBER')"
            >
              设为成员
            </button>
            <button
              v-if="canRemoveMember(member)"
              class="danger-btn"
              type="button"
              :disabled="isMemberBusy(member.userId) || !canSubmitMemberChanges"
              @click="removeMember(member)"
            >
              {{ isDeletingMember(member.userId) ? '移除中...' : '移除' }}
            </button>
          </div>
        </article>
      </div>
    </section>

    <section v-if="canManageTeamTasks" class="panel">
      <div class="section-title">
        <h2>创建团队任务</h2>
        <span class="section-note">仅拥有者和管理员可以创建并分配团队任务</span>
      </div>

      <form class="task-form" @submit.prevent="createTeamTask">
        <label class="field-group">
          <span class="field-label">
            任务标题
            <span class="required-mark">*</span>
          </span>
          <input
            v-model.trim="createForm.title"
            type="text"
            maxlength="100"
            placeholder="请输入团队任务标题"
            :disabled="creatingTask"
            required
          />
        </label>

        <label class="field-group">
          <span class="field-label">任务描述</span>
          <textarea
            v-model.trim="createForm.description"
            placeholder="任务说明（可选）"
            :disabled="creatingTask"
          />
        </label>

        <div class="form-grid">
          <label class="field-group">
            <span class="field-label">优先级</span>
            <select v-model="createForm.priority" :disabled="creatingTask">
              <option value="LOW">低</option>
              <option value="MEDIUM">中</option>
              <option value="HIGH">高</option>
            </select>
          </label>

          <label class="field-group">
            <span class="field-label">状态</span>
            <select v-model="createForm.status" :disabled="creatingTask">
              <option value="TODO">待办</option>
              <option value="DOING">进行中</option>
              <option value="DONE">已完成</option>
            </select>
          </label>

          <label class="field-group">
            <span class="field-label">
              执行者
            </span>
            <select v-model.number="createForm.assigneeId" :disabled="creatingTask">
              <option :value="null">未分配</option>
              <option v-for="member in members" :key="member.userId" :value="member.userId">
                {{ member.username }}
              </option>
            </select>
          </label>

          <label class="field-group">
            <span class="field-label">
              截止时间
              <span class="required-mark">*</span>
            </span>
            <input
              v-model="createForm.deadline"
              type="datetime-local"
              :min="minDeadlineValue"
              :disabled="creatingTask"
              required
              @focus="refreshDeadlineFloor"
            />
          </label>
        </div>

        <div class="dependency-box">
          <div class="dependency-heading">
            <strong>前置任务依赖</strong>
            <span>可一次选择多个前置任务；存在未完成前置任务时，后端会阻止该任务改为已完成。</span>
          </div>
          <p v-if="dependencyCandidates.length === 0" class="form-tip">暂无可选前置任务。</p>
          <label v-for="task in dependencyCandidates" :key="task.id" class="dependency-option">
            <input v-model="createDependencyIds" type="checkbox" :value="task.id" :disabled="creatingTask" />
            <span>{{ task.title }}</span>
            <small>{{ getAssigneeName(task.assigneeId) }} · {{ statusText[task.status] }}</small>
          </label>
        </div>

        <p class="form-tip" :class="{ 'form-error': Boolean(createFormError) }">
          {{ createFormError || '团队任务需要标题和有效截止时间；执行者可以先设为未分配。' }}
        </p>

        <div class="form-actions">
          <button class="primary-btn" type="submit" :disabled="creatingTask">
            {{ creatingTask ? '创建中...' : '创建团队任务' }}
          </button>
        </div>
      </form>
    </section>

    <section v-else class="panel permission-callout">
      <div>
        <h2>团队任务管理受限</h2>
        <p>当前角色不能创建、编辑、删除或重新分配团队任务；如果任务分配给你，你仍可以更新任务状态。</p>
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
        <article
          v-for="task in tasks"
          :key="task.id"
          class="task-card"
          :class="{
            'task-card-assigned': isAssignedToCurrentUser(task),
            'task-card-unassigned': !task.assigneeId,
          }"
        >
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
            <span class="relation-pill" :class="getTaskRelationClass(task)">
              {{ getTaskRelationText(task) }}
            </span>
            <span v-if="task.deadline">截止：{{ formatDisplayDate(task.deadline) }}</span>
          </div>

          <div class="task-rule-row">
            <span>{{ getTaskRuleText(task) }}</span>
          </div>
          <div class="dependency-summary">
            <span :class="{ 'dependency-warning': task.blockedByUnfinishedDependencies }">
              前置：{{ getDependencySummary(task.predecessors, '无前置任务') }}
            </span>
            <span>后继：{{ getDependencySummary(task.successors, '无后继任务') }}</span>
          </div>
          <div class="task-rule-row dependency-policy-row">
            删除策略：删除该任务时，后端会同时清理它参与的依赖关系，依赖它的后继任务保留。
          </div>

          <div class="task-actions">
            <select
              v-if="canUpdateStatus(task)"
              :value="task.status"
              class="status-select"
              :disabled="isTaskStatusUpdating(task.id)"
              @change="updateTaskStatus(task, ($event.target as HTMLSelectElement).value)"
            >
              <option value="TODO">待办</option>
              <option value="DOING">进行中</option>
              <option value="DONE" :disabled="Boolean(task.blockedByUnfinishedDependencies)">已完成</option>
            </select>
            <span v-if="isTaskStatusUpdating(task.id)" class="task-limit-note">状态更新中...</span>
            <span v-if="canUpdateStatus(task) && !canManageTeamTasks" class="task-limit-note">
              仅可更新状态
            </span>
            <span v-else-if="!canUpdateStatus(task)" class="task-limit-note">
              未分配给你，不能操作
            </span>
            <button
              v-if="canManageTeamTasks"
              class="secondary-btn"
              type="button"
              :disabled="updatingTask || isTaskDeleting(task.id)"
              @click="openEditDialog(task)"
            >
              编辑
            </button>
            <button
              v-if="canManageTeamTasks"
              class="danger-btn"
              type="button"
              :disabled="isTaskDeleting(task.id)"
              @click="deleteTeamTask(task.id)"
            >
              {{ isTaskDeleting(task.id) ? '删除中...' : '删除' }}
            </button>
          </div>
        </article>
      </div>
    </section>

    <div v-if="editingTaskId !== null" class="modal-mask" @click.self="closeEditDialog">
      <div class="modal-card">
        <div class="modal-header">
          <h3>编辑团队任务</h3>
          <button class="icon-btn" type="button" @click="closeEditDialog">×</button>
        </div>

        <form class="task-form" @submit.prevent="submitEditTask">
          <label class="field-group">
            <span class="field-label">
              任务标题
              <span class="required-mark">*</span>
            </span>
            <input v-model.trim="editForm.title" type="text" maxlength="100" required />
          </label>

          <label class="field-group">
            <span class="field-label">任务描述</span>
            <textarea v-model.trim="editForm.description" />
          </label>

          <div class="form-grid">
            <label class="field-group">
              <span class="field-label">优先级</span>
              <select v-model="editForm.priority">
                <option value="LOW">低</option>
                <option value="MEDIUM">中</option>
                <option value="HIGH">高</option>
              </select>
            </label>

            <label class="field-group">
              <span class="field-label">状态</span>
              <select v-model="editForm.status">
                <option value="TODO">待办</option>
                <option value="DOING">进行中</option>
                <option value="DONE" :disabled="editingTaskBlocked">已完成</option>
              </select>
            </label>

            <label class="field-group">
              <span class="field-label">执行者</span>
              <select v-model.number="editForm.assigneeId">
                <option :value="null">未分配</option>
                <option v-for="member in members" :key="member.userId" :value="member.userId">
                  {{ member.username }}
                </option>
              </select>
            </label>

            <label class="field-group">
              <span class="field-label">截止时间</span>
              <input
                v-model="editForm.deadline"
                type="datetime-local"
                :min="minDeadlineValue"
                @focus="refreshDeadlineFloor"
              />
            </label>
          </div>

          <div class="dependency-box">
            <div class="dependency-heading">
              <strong>前置任务依赖</strong>
              <span>删除任务时应清理相关依赖关系，后继任务保留。</span>
            </div>
            <p v-if="editDependencyCandidates.length === 0" class="form-tip">暂无可选前置任务。</p>
            <label v-for="task in editDependencyCandidates" :key="task.id" class="dependency-option">
              <input v-model="editDependencyIds" type="checkbox" :value="task.id" :disabled="updatingTask" />
              <span>{{ task.title }}</span>
              <small>{{ getAssigneeName(task.assigneeId) }} · {{ statusText[task.status] }}</small>
            </label>
          </div>

          <p class="form-tip" :class="{ 'form-error': Boolean(editFormError) }">
            {{ editFormError || '保存后团队任务信息会同步更新。' }}
          </p>

          <div class="modal-actions">
            <button class="secondary-btn" type="button" @click="closeEditDialog">取消</button>
            <button class="primary-btn" type="submit" :disabled="updatingTask">
              {{ updatingTask ? '保存中...' : '保存修改' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <transition name="toast">
      <p v-if="noticeMessage" class="toast-message">{{ noticeMessage }}</p>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { taskApi, teamApi } from '@/api';
import type { CreateTaskData, Task } from '@/types/task';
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
const addingMember = ref(false);
const creatingTask = ref(false);
const updatingTask = ref(false);
const updatingMemberId = ref<number | null>(null);
const deletingMemberId = ref<number | null>(null);
const updatingTaskStatusId = ref<number | null>(null);
const deletingTaskId = ref<number | null>(null);
const editingTaskId = ref<number | null>(null);
const noticeMessage = ref('');
const deadlineFloor = ref(getCurrentDatetimeLocal());
const currentUserId = Number(localStorage.getItem('userId') || 0);
const createDependencyIds = ref<number[]>([]);
const editDependencyIds = ref<number[]>([]);
const originalEditDependencyIds = ref<number[]>([]);
const editingTaskBlocked = ref(false);

const memberForm = reactive({
  username: '',
});

const createForm = reactive<CreateTaskData>({
  title: '',
  description: '',
  status: 'TODO',
  priority: 'MEDIUM',
  deadline: '',
  teamId,
  assigneeId: null,
});

const editForm = reactive<CreateTaskData>({
  title: '',
  description: '',
  status: 'TODO',
  priority: 'MEDIUM',
  deadline: '',
  teamId,
  assigneeId: null,
});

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
const currentUserMember = computed(() => members.value.find((member) => member.userId === currentUserId));
const currentRoleText = computed(() => {
  if (!currentTeam.value) return '加载中';
  return roleText[currentTeam.value.role];
});
const canManageTeamTasks = computed(() => {
  const role = currentTeam.value?.role;
  return role === 'OWNER' || role === 'ADMIN';
});
const canManageMembers = computed(() => currentTeam.value?.role === 'OWNER' || currentTeam.value?.role === 'ADMIN');
const canSubmitMemberChanges = computed(() => currentTeam.value?.role === 'OWNER');
const dependencyCandidates = computed(() => tasks.value.filter((task) => task.teamId === teamId));
const editDependencyCandidates = computed(() =>
  tasks.value.filter((task) => task.teamId === teamId && task.id !== editingTaskId.value),
);
const teamTaskAccessText = computed(() => {
  const role = currentTeam.value?.role;
  if (role === 'OWNER') return 'Owner 可以管理成员、角色和全部团队任务';
  if (role === 'ADMIN') return 'Admin 按需求应能管理成员和任务；当前后端成员管理仍限制 Owner';
  if (role === 'MEMBER') return 'Member 只能查看团队任务，并修改分配给自己的任务状态';
  return '正在读取团队角色';
});
const roleCapabilities = computed(() => {
  const role = currentTeam.value?.role;
  if (role === 'OWNER') {
    return ['添加成员', '调整成员角色', '移除成员', '解散团队', '创建团队任务', '编辑/删除团队任务'];
  }
  if (role === 'ADMIN') {
    return ['查看成员', '成员管理入口', '退出团队入口', '创建团队任务', '编辑团队任务', '删除团队任务', '分配执行者'];
  }
  if (role === 'MEMBER') {
    return ['查看成员', '退出团队入口', '查看团队任务', '修改自己负责任务的状态'];
  }
  return ['加载权限中'];
});
const memberManageHintText = computed(() => {
  if (currentTeam.value?.role === 'OWNER') return 'Owner 可以按用户名添加成员、调整角色或移除成员';
  return '按需求 Admin 也应管理成员；当前后端接口仍限制 Owner 提交';
});
const memberRuleTipText = computed(() => {
  if (canSubmitMemberChanges.value) {
    return '后端会校验 Owner 权限；Owner 不能移除自己或团队拥有者。';
  }
  return '当前后端成员管理接口仍会对 Admin 返回无权限，前端先展示管理入口并禁用提交。';
});
const lifecycleHintText = computed(() => {
  if (currentTeam.value?.role === 'OWNER') {
    return 'Owner 不能直接退出；当前后端提供解散团队能力';
  }
  return '成员或管理员离开后，其未完成任务会回到未分配状态';
});
const minDeadlineValue = computed(() => deadlineFloor.value);
const createFormError = computed(() => {
  if (!createForm.title) return '';
  if (createForm.title.length > 100) return '任务标题不能超过 100 个字符。';
  if (!createForm.deadline) return '请选择截止时间。';
  if (!isFutureTime(createForm.deadline)) return '截止时间不能早于当前时间。';
  return '';
});
const editFormError = computed(() => {
  if (!editForm.title) return '';
  if (editForm.title.length > 100) return '任务标题不能超过 100 个字符。';
  if (editForm.deadline && !isFutureTime(editForm.deadline)) return '截止时间不能早于当前时间。';
  return '';
});

function getCurrentDatetimeLocal() {
  const now = new Date();
  const offset = now.getTimezoneOffset();
  const localDate = new Date(now.getTime() - offset * 60 * 1000);
  return localDate.toISOString().slice(0, 16);
}

const showNotice = (message: string) => {
  noticeMessage.value = message;
  window.setTimeout(() => {
    if (noticeMessage.value === message) {
      noticeMessage.value = '';
    }
  }, 2200);
};

const getApiErrorMessage = (error: unknown, fallback: string) => {
  if (typeof error === 'object' && error !== null && 'response' in error) {
    const response = (error as { response?: { data?: { message?: unknown } } }).response;
    if (typeof response?.data?.message === 'string' && response.data.message.trim()) {
      return response.data.message;
    }
  }

  if (error instanceof Error && error.message.trim()) {
    return error.message;
  }

  return fallback;
};

const refreshDeadlineFloor = () => {
  deadlineFloor.value = getCurrentDatetimeLocal();
};

const isFutureTime = (value?: string) => {
  if (!value) return false;
  return new Date(value).getTime() >= new Date(deadlineFloor.value).getTime();
};

const toApiDatetime = (value?: string) => {
  if (!value) return undefined;
  return `${value.replace('T', ' ')}:00`;
};

const toInputDatetime = (value?: string) => {
  if (!value) return '';
  return value.replace(' ', 'T').slice(0, 16);
};

const formatDisplayDate = (value?: string) => {
  if (!value) return '';
  return value.replace('T', ' ');
};

const getAssigneeName = (assigneeId?: number | null) => {
  if (!assigneeId) return '未分配';
  return members.value.find((member) => member.userId === assigneeId)?.username || `用户 ${assigneeId}`;
};

const canUpdateStatus = (task: Task) => canManageTeamTasks.value || task.assigneeId === currentUserId;
const isAssignedToCurrentUser = (task: Task) => task.assigneeId === currentUserId;
const isTaskStatusUpdating = (taskId: number) => updatingTaskStatusId.value === taskId;
const isTaskDeleting = (taskId: number) => deletingTaskId.value === taskId;
const getTaskRelationText = (task: Task) => {
  if (isAssignedToCurrentUser(task)) return '分配给我';
  if (!task.assigneeId) return '未分配';
  return '他人负责';
};
const getTaskRelationClass = (task: Task) => {
  if (isAssignedToCurrentUser(task)) return 'relation-pill-mine';
  if (!task.assigneeId) return 'relation-pill-empty';
  return 'relation-pill-other';
};
const getTaskRuleText = (task: Task) => {
  if (task.blockedByUnfinishedDependencies) {
    return '该任务存在未完成前置任务，后端会阻止它被标记为已完成。';
  }

  if (canManageTeamTasks.value) {
    return '你可以编辑任务信息、调整执行者、修改状态或删除该任务。';
  }

  if (isAssignedToCurrentUser(task)) {
    return '你是该任务执行者，后端仅允许你修改任务状态。';
  }

  return '你可以查看该任务，但后端不会允许你修改它。';
};
const getDependencySummary = (dependencies: Task['predecessors'] | Task['successors'], emptyText: string) => {
  if (!dependencies || dependencies.length === 0) return emptyText;
  return dependencies.map((item) => `${item.title}（${statusText[item.status]}）`).join('、');
};
const isUpdatingMember = (userId: number) => updatingMemberId.value === userId;
const isDeletingMember = (userId: number) => deletingMemberId.value === userId;
const isMemberBusy = (userId: number) => isUpdatingMember(userId) || isDeletingMember(userId);
const canPromoteMember = (member: TeamMember) => canManageMembers.value && member.role === 'MEMBER';
const canDemoteAdmin = (member: TeamMember) => canManageMembers.value && member.role === 'ADMIN';
const canRemoveMember = (member: TeamMember) =>
  canManageMembers.value && member.role !== 'OWNER' && member.userId !== currentUserId;

const leaveCurrentTeam = async () => {
  if (currentTeam.value?.role === 'OWNER') {
    showNotice('Owner 不能直接退出团队，请使用解散团队入口。');
    return;
  }

  if (!window.confirm('确定退出该团队吗？你负责的未完成团队任务会变为未分配。')) {
    return;
  }

  try {
    await teamApi.leaveTeam(teamId);
    showNotice('已退出团队，未完成任务已交回未分配状态');
    await router.push('/teams');
  } catch (error) {
    console.error('退出团队失败', error);
    showNotice(getApiErrorMessage(error, '退出团队失败'));
  }
};

const dissolveCurrentTeam = async () => {
  if (!window.confirm('确定解散该团队吗？团队历史数据会保留，但成员将不能继续访问该团队空间。')) {
    return;
  }

  try {
    await teamApi.dissolveTeam(teamId);
    showNotice('团队已解散');
    await router.push('/teams');
  } catch (error) {
    console.error('解散团队失败', error);
    showNotice(getApiErrorMessage(error, '解散团队失败'));
  }
};


const loadTeamProfile = async () => {
  try {
    teams.value = await teamApi.getMyTeams();
  } catch (error) {
    console.error('加载团队信息失败', error);
    showNotice(getApiErrorMessage(error, '团队信息加载失败'));
  }
};

const loadMembers = async () => {
  loadingMembers.value = true;

  try {
    members.value = await teamApi.getTeamMembers(teamId);
  } catch (error) {
    console.error('加载团队成员失败', error);
    members.value = [];
    showNotice(getApiErrorMessage(error, '成员加载失败'));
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
    showNotice(getApiErrorMessage(error, '任务加载失败'));
  } finally {
    loadingTasks.value = false;
  }
};

const addMember = async () => {
  if (addingMember.value) return;

  const username = memberForm.username.trim();

  if (!/^[A-Za-z0-9_]{4,20}$/.test(username)) {
    showNotice('请输入 4-20 位用户名，仅支持字母、数字和下划线');
    return;
  }

  addingMember.value = true;

  try {
    await teamApi.addTeamMember(teamId, { username });
    memberForm.username = '';
    await loadMembers();
    showNotice('成员添加成功');
  } catch (error) {
    console.error('添加团队成员失败', error);
    showNotice(getApiErrorMessage(error, '添加团队成员失败'));
  } finally {
    addingMember.value = false;
  }
};

const removeMember = async (member: TeamMember) => {
  if (updatingMemberId.value !== null || deletingMemberId.value !== null) return;

  if (!window.confirm(`确定要将 ${member.username} 移出团队吗？`)) {
    return;
  }

  deletingMemberId.value = member.userId;

  try {
    await teamApi.removeTeamMember(teamId, member.userId);
    await Promise.all([loadMembers(), loadTasks()]);
    showNotice('成员已移出团队');
  } catch (error) {
    console.error('移除团队成员失败', error);
    showNotice(getApiErrorMessage(error, '移除团队成员失败'));
  } finally {
    deletingMemberId.value = null;
  }
};

const updateMemberRole = async (member: TeamMember, role: Extract<TeamRole, 'ADMIN' | 'MEMBER'>) => {
  if (updatingMemberId.value !== null) return;

  updatingMemberId.value = member.userId;

  try {
    await teamApi.updateTeamMemberRole(teamId, member.userId, { role });
    await loadMembers();
    showNotice('成员角色已更新');
  } catch (error) {
    console.error('更新成员角色失败', error);
    showNotice(getApiErrorMessage(error, '更新成员角色失败'));
  } finally {
    updatingMemberId.value = null;
  }
};

const syncTaskDependencies = async (taskId: number, currentIds: number[], nextIds: number[]) => {
  const current = new Set(currentIds);
  const next = new Set(nextIds);
  const toAdd = [...next].filter((id) => !current.has(id));
  const toRemove = [...current].filter((id) => !next.has(id));

  await Promise.all([
    ...toAdd.map((dependsOnTaskId) => taskApi.addTaskDependency(taskId, dependsOnTaskId)),
    ...toRemove.map((dependsOnTaskId) => taskApi.deleteTaskDependency(taskId, dependsOnTaskId)),
  ]);
};

const resetCreateForm = () => {
  createForm.title = '';
  createForm.description = '';
  createForm.status = 'TODO';
  createForm.priority = 'MEDIUM';
  createForm.deadline = '';
  createForm.teamId = teamId;
  createForm.assigneeId = null;
  createDependencyIds.value = [];
};

const createTeamTask = async () => {
  if (creatingTask.value) return;

  refreshDeadlineFloor();

  if (createFormError.value) {
    showNotice(createFormError.value);
    return;
  }

  creatingTask.value = true;

  try {
    const selectedDependencyCount = createDependencyIds.value.length;
    const createdTask = await taskApi.createTask({
      title: createForm.title,
      description: createForm.description || undefined,
      status: createForm.status,
      priority: createForm.priority,
      deadline: toApiDatetime(createForm.deadline),
      teamId,
      assigneeId: createForm.assigneeId,
    });
    await syncTaskDependencies(createdTask.id, [], createDependencyIds.value);
    resetCreateForm();
    await loadTasks();
    showNotice(
      selectedDependencyCount > 0
        ? '团队任务创建成功，前置依赖已保存'
        : '团队任务创建成功',
    );
  } catch (error) {
    console.error('创建团队任务失败', error);
    showNotice(getApiErrorMessage(error, '创建团队任务失败'));
  } finally {
    creatingTask.value = false;
  }
};

const updateTaskStatus = async (task: Task, status: string) => {
  if (task.status === status || updatingTaskStatusId.value !== null) return;

  updatingTaskStatusId.value = task.id;

  try {
    const updatedTask = await taskApi.updateTask(task.id, { status: status as Task['status'] });
    Object.assign(task, updatedTask);
    showNotice('任务状态已更新');
  } catch (error) {
    console.error('更新任务状态失败', error);
    showNotice(getApiErrorMessage(error, '更新任务状态失败'));
    await loadTasks();
  } finally {
    updatingTaskStatusId.value = null;
  }
};

const openEditDialog = async (task: Task) => {
  refreshDeadlineFloor();
  let editableTask = task;

  try {
    editableTask = await taskApi.getTaskById(task.id);
  } catch (error) {
    console.error('加载任务依赖详情失败', error);
    showNotice(getApiErrorMessage(error, '任务详情加载失败，已使用列表数据'));
  }

  editingTaskId.value = task.id;
  editForm.title = editableTask.title;
  editForm.description = editableTask.description || '';
  editForm.status = editableTask.status;
  editForm.priority = editableTask.priority;
  editForm.deadline = toInputDatetime(editableTask.deadline);
  editForm.teamId = teamId;
  editForm.assigneeId = editableTask.assigneeId || null;
  editingTaskBlocked.value = Boolean(editableTask.blockedByUnfinishedDependencies);
  originalEditDependencyIds.value = editableTask.predecessors?.map((item) => item.taskId) || [];
  editDependencyIds.value = [...originalEditDependencyIds.value];
};

const closeEditDialog = () => {
  editingTaskId.value = null;
  editingTaskBlocked.value = false;
  originalEditDependencyIds.value = [];
  editDependencyIds.value = [];
};

const submitEditTask = async () => {
  if (editingTaskId.value === null || updatingTask.value) return;

  refreshDeadlineFloor();

  if (editFormError.value) {
    showNotice(editFormError.value);
    return;
  }

  updatingTask.value = true;

  try {
    const taskId = editingTaskId.value;
    await taskApi.updateTask(taskId, {
      title: editForm.title,
      description: editForm.description || undefined,
      status: editForm.status,
      priority: editForm.priority,
      deadline: toApiDatetime(editForm.deadline),
      assigneeId: editForm.assigneeId,
    });
    await syncTaskDependencies(taskId, originalEditDependencyIds.value, editDependencyIds.value);
    closeEditDialog();
    await loadTasks();
    showNotice(
      editDependencyIds.value.length > 0
        ? '团队任务和前置依赖已更新'
        : '团队任务已更新',
    );
  } catch (error) {
    console.error('更新团队任务失败', error);
    showNotice(getApiErrorMessage(error, '更新团队任务失败'));
  } finally {
    updatingTask.value = false;
  }
};

const deleteTeamTask = async (taskId: number) => {
  if (deletingTaskId.value !== null) return;

  const task = tasks.value.find((item) => item.id === taskId);
  const taskName = task?.title || `任务 ${taskId}`;
  const assigneeName = getAssigneeName(task?.assigneeId);

  if (
    !window.confirm(
      `确定要删除「${taskName}」吗？当前执行者：${assigneeName}。\n删除后应清理该任务相关依赖关系，后继任务保留。`,
    )
  ) {
    return;
  }

  deletingTaskId.value = taskId;

  try {
    await taskApi.deleteTask(taskId);
    await loadTasks();
    showNotice('团队任务已删除');
  } catch (error) {
    console.error('删除团队任务失败', error);
    showNotice(getApiErrorMessage(error, '删除团队任务失败'));
  } finally {
    deletingTaskId.value = null;
  }
};

onMounted(async () => {
  if (!Number.isInteger(teamId) || teamId <= 0) {
    await router.push('/teams');
    return;
  }

  await Promise.all([loadTeamProfile(), loadMembers(), loadTasks()]);
  refreshDeadlineFloor();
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
.section-note,
.field-label,
.form-tip,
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
.section-actions,
.task-card-top,
.meta-row,
.task-actions,
.member-actions,
.modal-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.section-title,
.task-card-top {
  justify-content: space-between;
}

.section-actions,
.member-actions {
  justify-content: flex-end;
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

.permission-panel {
  background: rgba(248, 250, 252, 0.92);
}

.rule-list {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.rule-item,
.task-limit-note {
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 700;
}

.rule-item {
  padding: 7px 12px;
  background: #eef6ff;
  color: #1d4ed8;
}

.member-rule-tip {
  margin-bottom: 16px;
}

.permission-callout {
  display: flex;
  gap: 12px;
  align-items: center;
  border-color: #bfdbfe;
  background: rgba(239, 246, 255, 0.92);
}

.permission-callout p {
  margin-top: 8px;
  color: #475569;
}

.lifecycle-panel {
  background: rgba(255, 255, 255, 0.9);
}

.lifecycle-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 12px;
  align-items: end;
}

.task-form {
  display: grid;
  gap: 12px;
}

.member-form {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 12px;
  align-items: end;
  margin-bottom: 16px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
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
  font-size: 13px;
  font-weight: 600;
}

.required-mark,
.form-error {
  color: #dc2626;
  font-weight: 700;
}

input,
textarea,
select,
button {
  font: inherit;
}

input,
textarea,
select {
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
textarea:focus,
select:focus {
  outline: none;
  border-color: #60a5fa;
  box-shadow: 0 0 0 3px rgba(96, 165, 250, 0.14);
}

input:disabled,
textarea:disabled,
select:disabled {
  opacity: 0.72;
  background: #f8fafc;
}

textarea {
  min-height: 92px;
  resize: vertical;
}

.form-actions,
.modal-actions {
  justify-content: flex-end;
}

.dependency-box {
  display: grid;
  gap: 10px;
  padding: 14px;
  border: 1px solid #dbeafe;
  border-radius: 16px;
  background: #f8fbff;
}

.dependency-heading {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  color: #475569;
  font-size: 13px;
}

.dependency-heading strong {
  color: #0f172a;
  font-size: 14px;
}

.dependency-option {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  gap: 10px;
  align-items: center;
  padding: 10px 12px;
  border: 1px solid #e5edf7;
  border-radius: 12px;
  background: #fff;
}

.dependency-option input {
  width: auto;
}

.dependency-option small {
  color: #64748b;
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

.task-card {
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease;
}

.task-card-assigned {
  border-color: #93c5fd;
  box-shadow: 0 12px 28px rgba(37, 99, 235, 0.08);
}

.task-card-unassigned {
  border-style: dashed;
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

.task-actions {
  justify-content: flex-end;
  margin-top: 14px;
}

.task-rule-row {
  display: flex;
  align-items: center;
  margin: 12px 0 2px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #f8fafc;
  color: #475569;
  font-size: 13px;
}

.dependency-summary {
  display: grid;
  gap: 6px;
  margin-top: 10px;
  padding: 10px 12px;
  border: 1px solid #e5edf7;
  border-radius: 12px;
  background: #fff;
  color: #64748b;
  font-size: 13px;
  line-height: 1.5;
}

.dependency-warning {
  color: #b91c1c;
  font-weight: 700;
}

.dependency-policy-row {
  background: #fff7ed;
  color: #9a3412;
}

.status-select {
  width: auto;
  min-width: 120px;
}

.task-limit-note {
  padding: 6px 10px;
  background: #f8fafc;
  color: #64748b;
}

.member-actions {
  gap: 10px;
}

.role-pill,
.status-pill,
.badge,
.relation-pill {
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

.relation-pill {
  padding: 4px 10px;
}

.relation-pill-mine {
  background: #dbeafe;
  color: #1d4ed8;
}

.relation-pill-empty {
  background: #f1f5f9;
  color: #475569;
}

.relation-pill-other {
  background: #f8fafc;
  color: #64748b;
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

.primary-btn {
  border: none;
  border-radius: 12px;
  padding: 10px 16px;
  background: #2563eb;
  color: #fff;
  cursor: pointer;
  font: inherit;
}

.danger-btn {
  border: none;
  border-radius: 12px;
  padding: 10px 16px;
  background: #fee2e2;
  color: #b91c1c;
  cursor: pointer;
  font: inherit;
}

.icon-btn {
  border: none;
  border-radius: 12px;
  padding: 8px 12px;
  background: #f1f5f9;
  color: #475569;
  cursor: pointer;
  font: inherit;
}

.primary-btn:disabled,
.secondary-btn:disabled,
.danger-btn:disabled,
.icon-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.empty-state {
  padding: 16px 0;
  color: #64748b;
  text-align: center;
}

.modal-mask {
  position: fixed;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: rgba(15, 23, 42, 0.45);
}

.modal-card {
  width: min(100%, 720px);
  max-height: calc(100vh - 40px);
  overflow-y: auto;
  background: #fff;
  border-radius: 24px;
  padding: 24px;
  box-shadow: 0 24px 80px rgba(15, 23, 42, 0.25);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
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

  .member-form {
    grid-template-columns: 1fr;
  }

  .lifecycle-grid,
  .dependency-option {
    grid-template-columns: 1fr;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }

  .section-actions,
  .member-actions,
  .task-actions,
  .modal-actions {
    justify-content: flex-start;
  }

  .status-select {
    width: 100%;
  }
}
</style>
