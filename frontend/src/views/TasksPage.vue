<template>
  <div class="task-page">
    <header class="page-header">
      <div class="hero-copy">
        <p class="eyebrow">任务管理</p>
        <h1>{{ greetingText }}，{{ username }}</h1>
        <p class="hero-subtitle">这里汇总个人任务，以及分配给你的团队任务。</p>
      </div>
      <div class="header-actions">
        <RouterLink class="secondary-btn" to="/teams">我的团队</RouterLink>
        <button class="secondary-btn" @click="handleLogout">退出登录</button>
      </div>
    </header>

    <section class="stats-grid">
      <article class="stat-card">
        <span class="stat-label">任务总数</span>
        <strong class="stat-value">{{ total }}</strong>
        <span class="stat-note">当前筛选条件下的任务数量</span>
      </article>
      <article class="stat-card stat-card-todo">
        <span class="stat-label">待办</span>
        <strong class="stat-value">{{ todoCount }}</strong>
        <span class="stat-note">适合优先开始处理</span>
      </article>
      <article class="stat-card stat-card-doing">
        <span class="stat-label">进行中</span>
        <strong class="stat-value">{{ doingCount }}</strong>
        <span class="stat-note">正在推进中的事项</span>
      </article>
      <article class="stat-card stat-card-done">
        <span class="stat-label">已完成</span>
        <strong class="stat-value">{{ doneCount }}</strong>
        <span class="stat-note">已经顺利完成的任务</span>
      </article>
      <article class="stat-card stat-card-personal">
        <span class="stat-label">个人任务</span>
        <strong class="stat-value">{{ personalTaskCount }}</strong>
        <span class="stat-note">自己创建的个人事项</span>
      </article>
      <article class="stat-card stat-card-team">
        <span class="stat-label">团队任务</span>
        <strong class="stat-value">{{ teamTaskCount }}</strong>
        <span class="stat-note">团队中分配给你的事项</span>
      </article>
    </section>

    <section class="panel">
      <div class="filters">
        <select v-model="filters.scope" @change="reloadFromFirstPage">
          <option value="ALL">全部任务</option>
          <option value="PERSONAL">仅个人任务</option>
          <option value="TEAM">仅团队任务</option>
        </select>

        <select v-model="filters.status" @change="reloadFromFirstPage">
          <option value="">全部状态</option>
          <option value="TODO">待办</option>
          <option value="DOING">进行中</option>
          <option value="DONE">已完成</option>
        </select>

        <select v-model="filters.priority" @change="reloadFromFirstPage">
          <option value="">全部优先级</option>
          <option value="LOW">低</option>
          <option value="MEDIUM">中</option>
          <option value="HIGH">高</option>
        </select>

        <select v-model="filters.sort" @change="reloadFromFirstPage">
          <option value="">创建时间降序（默认）</option>
          <option value="deadline,asc">截止时间升序</option>
          <option value="deadline,desc">截止时间降序</option>
          <option value="createdAt,asc">创建时间升序</option>
        </select>

        <button class="secondary-btn" @click="resetFilters">重置筛选</button>
      </div>
    </section>

    <section class="panel">
      <div class="section-title">
        <h2>任务列表</h2>
        <span>{{ visibleTasks.length }} / {{ total }} 条</span>
      </div>

      <p v-if="loading" class="empty-state">加载中...</p>
      <p v-else-if="visibleTasks.length === 0" class="empty-state">当前筛选下暂无任务。</p>

      <div v-else class="task-list">
        <article
          v-for="task in visibleTasks"
          :key="task.id"
          class="task-card"
          :class="[
            `task-card-${task.status.toLowerCase()}`,
            {
              'task-card-urgent': isDeadlineSoon(task.deadline),
              'task-card-team': isTeamTask(task),
            },
          ]"
        >
          <div class="task-card-top">
            <div class="task-title-block">
              <span class="status-bar" :class="`status-bar-${task.status.toLowerCase()}`" />
              <div class="task-title-copy">
                <div class="task-title-row">
                  <h3>{{ task.title }}</h3>
                  <span class="status-pill" :class="`status-pill-${task.status.toLowerCase()}`">
                    {{ getStatusText(task.status) }}
                  </span>
                  <span class="source-pill" :class="isTeamTask(task) ? 'source-pill-team' : 'source-pill-personal'">
                    {{ getTaskSourceText(task) }}
                  </span>
                  <span v-if="isTeamTask(task)" class="relation-pill">
                    {{ getAssigneeText(task) }}
                  </span>
                </div>
                <p v-if="task.description">{{ task.description }}</p>
              </div>
            </div>

            <div class="task-inline-tools">
              <span
                v-if="task.deadline && isDeadlineSoon(task.deadline) && task.status !== 'DONE'"
                class="deadline-alert"
                :class="{ 'deadline-alert-overdue': isDeadlinePassed(task.deadline) }"
              >
                {{ isDeadlinePassed(task.deadline) ? '已逾期' : '即将到期' }}
              </span>
              <select
                :value="task.status"
                class="status-select"
                :disabled="isStatusUpdating(task.id)"
                @change="updateTaskStatus(task, ($event.target as HTMLSelectElement).value)"
              >
                <option value="TODO">待办</option>
                <option value="DOING">进行中</option>
                <option value="DONE" :disabled="Boolean(task.blockedByUnfinishedDependencies)">已完成</option>
              </select>
            </div>
          </div>

          <div class="meta-row">
            <span :class="['badge', `priority-${task.priority.toLowerCase()}`]">
              {{ getPriorityText(task.priority) }}
            </span>
            <span
              v-if="task.deadline"
              :class="{ 'deadline-text-urgent': isDeadlineSoon(task.deadline) && task.status !== 'DONE' }"
            >
              截止：{{ formatDisplayDate(task.deadline) }}
            </span>
            <span v-if="isTeamTask(task)">团队 ID：{{ task.teamId }}</span>
            <span v-if="isTeamTask(task)">执行者：{{ getAssigneeText(task) }}</span>
            <span>创建：{{ formatDisplayDate(task.createdAt) }}</span>
          </div>

          <div class="task-rule-row" :class="isTeamTask(task) ? 'task-rule-row-team' : 'task-rule-row-personal'">
            {{ getTaskRuleText(task) }}
          </div>

          <div class="actions">
            <button class="icon-action-btn" @click="openDetailDialog(task.id)">
              <span class="action-icon">◉</span>
              <span>查看详情</span>
            </button>
            <button v-if="!isTeamTask(task)" class="icon-action-btn" @click="openEditDialog(task)">
              <span class="action-icon">✎</span>
              <span>编辑任务</span>
            </button>
            <button v-if="!isTeamTask(task)" class="icon-action-btn danger-action-btn" @click="deleteTask(task.id)">
              <span class="action-icon">⌫</span>
              <span>删除</span>
            </button>
            <RouterLink v-else class="icon-action-btn" :to="`/teams/${task.teamId}`">
              <span class="action-icon">↗</span>
              <span>进入团队</span>
            </RouterLink>
          </div>
        </article>
      </div>

      <div v-if="total > pageSize" class="pagination">
        <button class="secondary-btn" :disabled="currentPage === 1" @click="prevPage">上一页</button>
        <span>第 {{ currentPage }} 页 / 共 {{ totalPages }} 页</span>
        <button class="secondary-btn" :disabled="currentPage === totalPages" @click="nextPage">
          下一页
        </button>
      </div>
    </section>

    <section class="panel">
      <div class="section-title create-header">
        <h2>创建个人任务</h2>
        <button class="secondary-btn" type="button" @click="toggleCreatePanel">
          {{ createPanelExpanded ? '收起创建区' : '展开创建区' }}
        </button>
      </div>

      <transition name="expand">
        <form v-if="createPanelExpanded" class="task-form" @submit.prevent="createNewTask">
          <label class="field-group">
            <span class="field-label">
              任务标题
              <span class="required-mark">*</span>
            </span>
            <input
              v-model.trim="newTask.title"
              type="text"
              placeholder="请输入任务标题"
              maxlength="100"
              required
            />
          </label>
          <p class="form-tip" :class="{ 'form-error': Boolean(createTitleError) }">
            {{ createTitleError || '标题不能为空，且最多 100 个字符。' }}
          </p>

          <label class="field-group">
            <span class="field-label">任务描述</span>
            <textarea v-model.trim="newTask.description" placeholder="任务描述（可选）" />
          </label>

          <div class="form-grid">
            <label class="field-group">
              <span class="field-label">优先级</span>
              <select v-model="newTask.priority">
                <option value="LOW">低</option>
                <option value="MEDIUM">中</option>
                <option value="HIGH">高</option>
              </select>
            </label>

            <label class="field-group">
              <span class="field-label">状态</span>
              <select v-model="newTask.status">
                <option value="TODO">待办</option>
                <option value="DOING">进行中</option>
                <option value="DONE">已完成</option>
              </select>
            </label>

            <label class="field-group">
              <span class="field-label">
                截止时间
                <span class="required-mark">*</span>
              </span>
              <input
                v-model="newTask.deadline"
                type="datetime-local"
                :min="minDeadlineValue"
                required
                @focus="refreshDeadlineFloor"
              />
            </label>
          </div>

          <p class="form-tip" :class="{ 'form-error': Boolean(createDeadlineError) }">
            {{ createDeadlineError || '截止时间不能为空，且不能早于当前时间。' }}
          </p>

          <div class="dependency-box">
            <div class="dependency-heading">
              <span>前置任务依赖</span>
              <small>{{ createDependencyIds.length }} 个已选</small>
            </div>
            <p v-if="personalDependencyCandidates.length === 0" class="empty-dependency">暂无可选择的个人任务</p>
            <template v-else>
              <label
                v-for="task in personalDependencyCandidates"
                :key="task.id"
                class="dependency-option"
              >
                <input v-model="createDependencyIds" type="checkbox" :value="task.id" />
                <span>{{ task.title }}</span>
                <small>{{ getStatusText(task.status) }}</small>
              </label>
            </template>
          </div>

          <button class="primary-btn" type="submit" :disabled="creatingTask">
            {{ creatingTask ? '创建中...' : '创建任务' }}
          </button>
        </form>
      </transition>
    </section>

    <div v-if="editingTaskId !== null" class="modal-mask" @click.self="closeEditDialog">
      <div class="modal-card" @wheel.stop>
        <div class="modal-header">
          <h3>编辑任务</h3>
          <button class="icon-btn" type="button" @click="closeEditDialog">×</button>
        </div>

        <form class="task-form" @submit.prevent="submitEditTask">
          <label class="field-group">
            <span class="field-label">
              任务标题
              <span class="required-mark">*</span>
            </span>
            <input
              v-model.trim="editForm.title"
              type="text"
              placeholder="请输入任务标题"
              maxlength="100"
              required
            />
          </label>
          <p class="form-tip" :class="{ 'form-error': Boolean(editTitleError) }">
            {{ editTitleError || '标题不能为空，且最多 100 个字符。' }}
          </p>

          <label class="field-group">
            <span class="field-label">任务描述</span>
            <textarea v-model.trim="editForm.description" placeholder="任务描述（可选）" />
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
              <span class="field-label">
                截止时间
                <span class="required-mark required-mark-soft">建议填写</span>
              </span>
              <input
                v-model="editForm.deadline"
                type="datetime-local"
                :min="minDeadlineValue"
                @focus="refreshDeadlineFloor"
              />
            </label>
          </div>

          <p class="form-tip" :class="{ 'form-error': Boolean(editDeadlineError) }">
            {{
              editDeadlineError ||
              '如截止时间留空，提交后将保持当前截止时间不变；如填写，则不能早于当前时间。'
            }}
          </p>

          <div class="dependency-box">
            <div class="dependency-heading">
              <span>前置任务依赖</span>
              <small>{{ editDependencyIds.length }} 个已选</small>
            </div>
            <p v-if="editPersonalDependencyCandidates.length === 0" class="empty-dependency">暂无可选择的个人任务</p>
            <template v-else>
              <label
                v-for="task in editPersonalDependencyCandidates"
                :key="task.id"
                class="dependency-option"
              >
                <input v-model="editDependencyIds" type="checkbox" :value="task.id" />
                <span>{{ task.title }}</span>
                <small>{{ getStatusText(task.status) }}</small>
              </label>
            </template>
          </div>

          <div class="modal-actions">
            <button class="secondary-btn" type="button" @click="closeEditDialog">取消</button>
            <button class="primary-btn" type="submit" :disabled="updatingTask">
              {{ updatingTask ? '保存中...' : '保存修改' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <div v-if="detailTask" class="modal-mask" @click.self="closeDetailDialog">
      <div class="modal-card" @wheel.stop>
        <div class="modal-header">
          <h3>任务详情</h3>
          <button class="icon-btn" type="button" @click="closeDetailDialog">×</button>
        </div>

        <div class="detail-grid">
          <div class="detail-item">
            <span class="detail-label">标题</span>
            <strong>{{ detailTask.title }}</strong>
          </div>
          <div class="detail-item">
            <span class="detail-label">状态</span>
            <strong>{{ getStatusText(detailTask.status) }}</strong>
          </div>
          <div class="detail-item">
            <span class="detail-label">优先级</span>
            <strong>{{ getPriorityText(detailTask.priority) }}</strong>
          </div>
          <div class="detail-item">
            <span class="detail-label">任务类型</span>
            <strong>{{ getTaskSourceText(detailTask) }}</strong>
          </div>
          <div class="detail-item">
            <span class="detail-label">截止时间</span>
            <strong>{{ detailTask.deadline ? formatDisplayDate(detailTask.deadline) : '未设置' }}</strong>
          </div>
          <div v-if="isTeamTask(detailTask)" class="detail-item">
            <span class="detail-label">团队 ID</span>
            <strong>{{ detailTask.teamId }}</strong>
          </div>
          <div v-if="isTeamTask(detailTask)" class="detail-item">
            <span class="detail-label">执行者</span>
            <strong>{{ getAssigneeText(detailTask) }}</strong>
          </div>
          <div class="detail-item detail-item-full detail-rule-item">
            <span class="detail-label">操作规则</span>
            <p>{{ getTaskRuleText(detailTask) }}</p>
          </div>
          <div class="detail-item detail-item-full">
            <span class="detail-label">前置依赖</span>
            <p :class="{ 'dependency-warning': detailTask.blockedByUnfinishedDependencies }">
              {{ getDependencySummary(detailTask.predecessors, '无前置任务') }}
            </p>
          </div>
          <div class="detail-item detail-item-full">
            <span class="detail-label">后继任务</span>
            <p>{{ getDependencySummary(detailTask.successors, '无后继任务') }}</p>
          </div>
          <div class="detail-item detail-item-full">
            <span class="detail-label">描述</span>
            <p>{{ detailTask.description || '暂无描述' }}</p>
          </div>
          <div class="detail-item">
            <span class="detail-label">创建时间</span>
            <strong>{{ formatDisplayDate(detailTask.createdAt) }}</strong>
          </div>
          <div class="detail-item">
            <span class="detail-label">更新时间</span>
            <strong>{{ formatDisplayDate(detailTask.updatedAt) }}</strong>
          </div>
        </div>

        <div class="modal-actions">
          <button class="secondary-btn" type="button" @click="closeDetailDialog">关闭</button>
        </div>
      </div>
    </div>

    <transition name="toast">
      <p v-if="noticeMessage" class="toast-message">{{ noticeMessage }}</p>
    </transition>
  </div>
</template>

<script setup lang="ts">
/**
 * 任务管理主页面
 * - 任务列表（增删改查 + 分页）
 * - 状态 / 优先级 / 排序筛选
 * - 创建任务、编辑任务、任务详情弹窗
 * - 防重复提交 + 截止时间校验
 * - 退出登录
 */
import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { taskApi } from '@/api';
import type { CreateTaskData, Task, TaskListResponse } from '@/types/task';

const router = useRouter();
const username = ref(localStorage.getItem('username') || '用户');
const tasks = ref<Task[]>([]);
const dependencyCandidateTasks = ref<Task[]>([]);
const loading = ref(false);
const creatingTask = ref(false);
const updatingTask = ref(false);
const updatingStatusId = ref<number | null>(null);
const currentPage = ref(1);
const pageSize = ref(10);
const total = ref(0);
const serverTotalPages = ref(1);
const editingTaskId = ref<number | null>(null);
const detailTask = ref<Task | null>(null);
const createDependencyIds = ref<number[]>([]);
const editDependencyIds = ref<number[]>([]);
const originalEditDependencyIds = ref<number[]>([]);
const editingTaskBlocked = ref(false);
const noticeMessage = ref('');
const createPanelExpanded = ref(false);
const deadlineFloor = ref(getCurrentDatetimeLocal());
const currentUserId = Number(localStorage.getItem('userId') || 0);

const filters = reactive({
  scope: 'ALL' as 'ALL' | 'PERSONAL' | 'TEAM',
  status: '' as '' | Task['status'],
  priority: '' as '' | Task['priority'],
  sort: '',
});

const newTask = reactive<CreateTaskData>({
  title: '',
  description: '',
  status: 'TODO',
  priority: 'MEDIUM',
  deadline: '',
});

const editForm = reactive<CreateTaskData>({
  title: '',
  description: '',
  status: 'TODO',
  priority: 'MEDIUM',
  deadline: '',
});

function getCurrentDatetimeLocal() {
  const now = new Date();
  const offset = now.getTimezoneOffset();
  const localDate = new Date(now.getTime() - offset * 60 * 1000);
  return localDate.toISOString().slice(0, 16);
}

const refreshDeadlineFloor = () => {
  deadlineFloor.value = getCurrentDatetimeLocal();
};

const totalPages = computed(() => Math.max(1, serverTotalPages.value));
const todoCount = computed(() => tasks.value.filter((task) => task.status === 'TODO').length);
const doingCount = computed(() => tasks.value.filter((task) => task.status === 'DOING').length);
const doneCount = computed(() => tasks.value.filter((task) => task.status === 'DONE').length);
const personalTaskCount = computed(() => tasks.value.filter((task) => !isTeamTask(task)).length);
const teamTaskCount = computed(() => tasks.value.filter((task) => isTeamTask(task)).length);
const personalDependencyCandidates = computed(() => dependencyCandidateTasks.value.filter((task) => !isTeamTask(task)));
const editPersonalDependencyCandidates = computed(() =>
  dependencyCandidateTasks.value.filter((task) => !isTeamTask(task) && task.id !== editingTaskId.value),
);
const visibleTasks = computed(() => {
  if (filters.scope === 'PERSONAL') {
    return tasks.value.filter((task) => !isTeamTask(task));
  }

  if (filters.scope === 'TEAM') {
    return tasks.value.filter((task) => isTeamTask(task));
  }

  return tasks.value;
});
const minDeadlineValue = computed(() => deadlineFloor.value);
const createTitleError = computed(() => {
  if (!newTask.title) return '';
  return newTask.title.length > 100 ? '任务标题不能超过 100 个字符。' : '';
});
const editTitleError = computed(() => {
  if (!editForm.title) return '';
  return editForm.title.length > 100 ? '任务标题不能超过 100 个字符。' : '';
});
const createDeadlineError = computed(() => {
  if (!newTask.deadline) return '';
  return isFutureTime(newTask.deadline) ? '' : '截止时间不能早于当前时间。';
});
const editDeadlineError = computed(() => {
  if (!editForm.deadline) return '';
  return isFutureTime(editForm.deadline) ? '' : '截止时间不能早于当前时间。';
});
const greetingText = computed(() => {
  const hour = new Date().getHours();
  if (hour < 12) return '上午好';
  if (hour < 18) return '下午好';
  return '晚上好';
});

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

const getPriorityText = (priority: Task['priority']) =>
  ({ LOW: '低优先级', MEDIUM: '中优先级', HIGH: '高优先级' })[priority];

const getStatusText = (status: Task['status']) =>
  ({ TODO: '待办', DOING: '进行中', DONE: '已完成' })[status];

const isTeamTask = (task: Task) => Boolean(task.teamId);

const getTaskSourceText = (task: Task) => (isTeamTask(task) ? '团队任务' : '个人任务');

const getAssigneeText = (task: Task) => {
  if (!task.assigneeId) return '未分配';
  return task.assigneeId === currentUserId ? '我' : `用户 ${task.assigneeId}`;
};

const isStatusUpdating = (taskId: number) => updatingStatusId.value === taskId;

const getTaskRuleText = (task: Task) => {
  if (task.blockedByUnfinishedDependencies) {
    return isTeamTask(task)
      ? '团队任务：存在未完成前置任务，当前任务无法开展'
      : '个人任务：存在未完成前置任务，当前任务无法开展';
  }

  if (!isTeamTask(task)) {
    return '个人任务：你可以编辑任务信息、修改状态或删除任务。';
  }

  if (task.assigneeId === currentUserId) {
    return '团队任务：当前列表只允许你修改状态；其余操作请进入团队空间由 Owner/Admin 处理。';
  }

  return '团队任务：你可以查看该任务，但不能在个人任务页修改它。';
};

const getDependencySummary = (dependencies: Task['predecessors'] | Task['successors'], emptyText: string) => {
  if (!dependencies || dependencies.length === 0) return emptyText;
  return dependencies.map((item) => `${item.title}（${getStatusText(item.status)}）`).join('、');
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

const isDeadlinePassed = (value?: string) => {
  if (!value) return false;
  return new Date(value.replace(' ', 'T')).getTime() < Date.now();
};

const isDeadlineSoon = (value?: string) => {
  if (!value) return false;
  const diff = new Date(value.replace(' ', 'T')).getTime() - Date.now();
  return diff <= 1000 * 60 * 60 * 24 && diff > -1000 * 60 * 60 * 24 * 365;
};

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

const loadTasks = async () => {
  loading.value = true;

  try {
    const params: Parameters<typeof taskApi.getTasks>[0] = {
      page: currentPage.value,
      size: pageSize.value,
    };

    if (filters.status) params.status = filters.status;
    if (filters.priority) params.priority = filters.priority;
    if (filters.sort) params.sort = filters.sort;

    const data: TaskListResponse = await taskApi.getTasks(params);
    tasks.value = data.tasks;
    total.value = data.total;
    serverTotalPages.value = data.totalPages || 1;
  } catch (error) {
    console.error('加载任务失败', error);
    tasks.value = [];
    serverTotalPages.value = 1;
    showNotice(getApiErrorMessage(error, '任务加载失败'));
  } finally {
    loading.value = false;
  }
};

const loadDependencyCandidateTasks = async () => {
  try {
    const data = await taskApi.getTasks({ page: 1, size: 500 });
    dependencyCandidateTasks.value = data.tasks;
  } catch (error) {
    console.error('加载依赖候选任务失败', error);
    dependencyCandidateTasks.value = tasks.value;
  }
};

const reloadFromFirstPage = () => {
  currentPage.value = 1;
  void loadTasks();
};

const resetForm = () => {
  newTask.title = '';
  newTask.description = '';
  newTask.priority = 'MEDIUM';
  newTask.status = 'TODO';
  newTask.deadline = '';
  createDependencyIds.value = [];
};

const toggleCreatePanel = () => {
  refreshDeadlineFloor();
  createPanelExpanded.value = !createPanelExpanded.value;
};

const resetEditForm = () => {
  editForm.title = '';
  editForm.description = '';
  editForm.priority = 'MEDIUM';
  editForm.status = 'TODO';
  editForm.deadline = '';
  editDependencyIds.value = [];
  originalEditDependencyIds.value = [];
  editingTaskBlocked.value = false;
};

const createNewTask = async () => {
  if (creatingTask.value) return;

  refreshDeadlineFloor();

  if (!newTask.title) {
    showNotice('请填写任务标题');
    return;
  }
  if (newTask.title.length > 100) {
    showNotice('任务标题不能超过 100 个字符');
    return;
  }
  if (!newTask.deadline) {
    showNotice('请填写截止时间');
    return;
  }
  if (!isFutureTime(newTask.deadline)) {
    showNotice('截止时间不能早于当前时间');
    return;
  }

  creatingTask.value = true;

  try {
    const payload: CreateTaskData = {
      title: newTask.title,
      description: newTask.description || undefined,
      priority: newTask.priority,
      status: newTask.status,
      deadline: toApiDatetime(newTask.deadline),
    };

    const createdTask = await taskApi.createTask(payload);
    await syncTaskDependencies(createdTask.id, [], createDependencyIds.value);
    resetForm();
    createPanelExpanded.value = false;
    await loadTasks();
    await loadDependencyCandidateTasks();
    showNotice('任务创建成功');
  } catch (error) {
    console.error('创建任务失败', error);
    showNotice(getApiErrorMessage(error, '创建任务失败'));
  } finally {
    creatingTask.value = false;
  }
};

const updateTaskStatus = async (task: Task, status: string) => {
  if (task.status === status || updatingStatusId.value !== null) return;

  updatingStatusId.value = task.id;

  try {
    await taskApi.updateTask(task.id, { status: status as Task['status'] });
    task.status = status as Task['status'];
    void loadDependencyCandidateTasks();
    showNotice('任务状态已更新');
  } catch (error) {
    console.error('更新任务状态失败', error);
    showNotice(getApiErrorMessage(error, '更新任务状态失败'));
    await loadTasks();
  } finally {
    updatingStatusId.value = null;
  }
};

const openEditDialog = async (task: Task) => {
  refreshDeadlineFloor();

  try {
    const editableTask = await taskApi.getTaskById(task.id);
    editingTaskId.value = editableTask.id;
    editForm.title = editableTask.title;
    editForm.description = editableTask.description || '';
    editForm.status = editableTask.status;
    editForm.priority = editableTask.priority;
    editForm.deadline = toInputDatetime(editableTask.deadline);
    originalEditDependencyIds.value = editableTask.predecessors?.map((item) => item.taskId) || [];
    editDependencyIds.value = [...originalEditDependencyIds.value];
    editingTaskBlocked.value = Boolean(editableTask.blockedByUnfinishedDependencies);
  } catch (error) {
    console.error('获取任务详情失败', error);
    showNotice(getApiErrorMessage(error, '获取任务详情失败'));
  }
};

const closeEditDialog = () => {
  editingTaskId.value = null;
  resetEditForm();
};

const openDetailDialog = async (taskId: number) => {
  try {
    detailTask.value = await taskApi.getTaskById(taskId);
  } catch (error) {
    console.error('获取任务详情失败', error);
    showNotice(getApiErrorMessage(error, '获取任务详情失败'));
  }
};

const closeDetailDialog = () => {
  detailTask.value = null;
};

const submitEditTask = async () => {
  if (editingTaskId.value === null || updatingTask.value) return;

  refreshDeadlineFloor();

  if (!editForm.title) {
    showNotice('请填写任务标题');
    return;
  }
  if (editForm.title.length > 100) {
    showNotice('任务标题不能超过 100 个字符');
    return;
  }
  if (editForm.deadline && !isFutureTime(editForm.deadline)) {
    showNotice('截止时间不能早于当前时间');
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
    });
    await syncTaskDependencies(taskId, originalEditDependencyIds.value, editDependencyIds.value);
    closeEditDialog();
    await loadTasks();
    await loadDependencyCandidateTasks();
    showNotice('任务更新成功');
  } catch (error) {
    console.error('更新任务失败', error);
    showNotice(getApiErrorMessage(error, '更新任务失败'));
  } finally {
    updatingTask.value = false;
  }
};

const deleteTask = async (id: number) => {
  if (!window.confirm('确定要删除这个任务吗？')) {
    return;
  }

  try {
    await taskApi.deleteTask(id);

    if (tasks.value.length === 1 && currentPage.value > 1) {
      currentPage.value -= 1;
    }

    await loadTasks();
    await loadDependencyCandidateTasks();
    showNotice('任务删除成功');
  } catch (error) {
    console.error('删除任务失败', error);
    showNotice(getApiErrorMessage(error, '删除任务失败'));
  }
};

const prevPage = () => {
  if (currentPage.value > 1) {
    currentPage.value -= 1;
    void loadTasks();
  }
};

const nextPage = () => {
  if (currentPage.value < totalPages.value) {
    currentPage.value += 1;
    void loadTasks();
  }
};

const resetFilters = () => {
  filters.scope = 'ALL';
  filters.status = '';
  filters.priority = '';
  filters.sort = '';
  reloadFromFirstPage();
};

const handleLogout = async () => {
  localStorage.removeItem('token');
  localStorage.removeItem('username');
  localStorage.removeItem('userId');
  await router.push('/login');
};

onMounted(() => {
  refreshDeadlineFloor();
  void loadTasks();
  void loadDependencyCandidateTasks();
});
</script>

<style scoped>
.task-page {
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

.eyebrow {
  margin: 0 0 6px;
  color: #2563eb;
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 0.12em;
}

.hero-copy {
  display: grid;
  gap: 6px;
}

.hero-subtitle {
  color: #64748b;
  font-size: 15px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.stats-grid {
  width: min(100%, 960px);
  margin: 0 auto 20px;
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 14px;
}

.stat-card {
  display: grid;
  gap: 8px;
  padding: 20px;
  border-radius: 22px;
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.92) 0%, rgba(244, 248, 255, 0.94) 100%);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 16px 40px rgba(15, 23, 42, 0.08);
}

.stat-card-todo {
  background:
    linear-gradient(180deg, rgba(239, 246, 255, 0.96) 0%, rgba(219, 234, 254, 0.92) 100%);
}

.stat-card-doing {
  background:
    linear-gradient(180deg, rgba(255, 247, 237, 0.96) 0%, rgba(254, 215, 170, 0.88) 100%);
}

.stat-card-done {
  background:
    linear-gradient(180deg, rgba(240, 253, 244, 0.96) 0%, rgba(187, 247, 208, 0.9) 100%);
}

.stat-card-personal {
  background:
    linear-gradient(180deg, rgba(250, 245, 255, 0.96) 0%, rgba(233, 213, 255, 0.88) 100%);
}

.stat-card-team {
  background:
    linear-gradient(180deg, rgba(236, 253, 245, 0.96) 0%, rgba(167, 243, 208, 0.86) 100%);
}

.stat-label {
  color: #64748b;
  font-size: 13px;
}

.stat-value {
  font-size: 34px;
  line-height: 1;
  color: #0f172a;
}

.stat-note {
  color: #475569;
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

.filters,
.form-grid,
.actions,
.pagination,
.meta-row,
.section-title,
.task-card-top,
.modal-actions {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
}

.section-title {
  justify-content: space-between;
  margin-bottom: 16px;
}

.create-header {
  align-items: center;
}

.task-form {
  display: grid;
  gap: 12px;
  margin-top: 16px;
}

.field-group {
  display: grid;
  gap: 8px;
  color: #334155;
  font-size: 14px;
}

.field-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #475569;
  font-size: 13px;
  font-weight: 600;
}

.required-mark {
  color: #dc2626;
  font-size: 14px;
  font-weight: 700;
}

.required-mark-soft {
  color: #f97316;
  font-size: 12px;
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
}

input:focus,
textarea:focus,
select:focus {
  outline: none;
  border-color: #60a5fa;
  box-shadow: 0 0 0 3px rgba(96, 165, 250, 0.14);
}

textarea {
  min-height: 96px;
  resize: vertical;
}

.primary-btn,
.secondary-btn,
.danger-btn,
.icon-btn {
  border: none;
  border-radius: 12px;
  padding: 10px 16px;
  cursor: pointer;
}

.primary-btn {
  background: #2563eb;
  color: #fff;
}

.secondary-btn {
  background: #e5eefc;
  color: #1d4ed8;
}

.danger-btn {
  background: #fee2e2;
  color: #b91c1c;
}

.icon-btn {
  padding: 8px 12px;
  background: #f1f5f9;
  color: #475569;
}

.primary-btn:disabled,
.secondary-btn:disabled,
.danger-btn:disabled,
.icon-btn:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.task-list {
  display: grid;
  gap: 16px;
}

.task-card {
  position: relative;
  border: 1px solid #e5edf7;
  border-radius: 18px;
  padding: 18px;
  background: #fff;
  overflow: hidden;
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    border-color 0.2s ease;
}

.task-card::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 5px;
  background: #cbd5e1;
}

.task-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 18px 36px rgba(15, 23, 42, 0.1);
}

.task-card-todo::before {
  background: #94a3b8;
}

.task-card-doing::before {
  background: #f59e0b;
}

.task-card-done::before {
  background: #22c55e;
}

.task-card-team::before {
  background: #2563eb;
}

.task-card-urgent {
  border-color: #fdba74;
  box-shadow: 0 14px 30px rgba(249, 115, 22, 0.12);
}

.task-card-top {
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.task-title-block {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  flex: 1;
}

.status-bar {
  width: 10px;
  min-width: 10px;
  height: 48px;
  border-radius: 999px;
  margin-top: 2px;
}

.status-bar-todo {
  background: linear-gradient(180deg, #cbd5e1 0%, #94a3b8 100%);
}

.status-bar-doing {
  background: linear-gradient(180deg, #fdba74 0%, #f59e0b 100%);
}

.status-bar-done {
  background: linear-gradient(180deg, #86efac 0%, #22c55e 100%);
}

.task-title-copy {
  flex: 1;
}

.task-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.task-card p {
  margin-top: 8px;
  color: #64748b;
}

.task-inline-tools {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: flex-end;
}

.status-pill {
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  padding: 5px 10px;
  font-size: 12px;
  font-weight: 700;
}

.source-pill {
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  padding: 5px 10px;
  font-size: 12px;
  font-weight: 700;
}

.relation-pill {
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  padding: 5px 10px;
  background: #eef6ff;
  color: #1d4ed8;
  font-size: 12px;
  font-weight: 700;
}

.source-pill-personal {
  background: #f3e8ff;
  color: #7e22ce;
}

.source-pill-team {
  background: #dbeafe;
  color: #1d4ed8;
}

.status-pill-todo {
  background: #e2e8f0;
  color: #475569;
}

.status-pill-doing {
  background: #ffedd5;
  color: #c2410c;
}

.status-pill-done {
  background: #dcfce7;
  color: #166534;
}

.meta-row {
  color: #64748b;
  font-size: 14px;
  margin-bottom: 14px;
}

.task-rule-row {
  margin: 0 0 14px;
  padding: 10px 12px;
  border-radius: 12px;
  color: #475569;
  font-size: 13px;
  line-height: 1.5;
}

.task-rule-row-personal {
  background: #f8fafc;
}

.task-rule-row-team {
  background: #eff6ff;
  color: #1e40af;
}

.dependency-warning {
  color: #b91c1c;
  font-weight: 700;
}

.badge {
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 13px;
}

.priority-low {
  background: #dcfce7;
  color: #166534;
}

.priority-medium {
  background: #fef3c7;
  color: #92400e;
}

.priority-high {
  background: #fee2e2;
  color: #b91c1c;
}

.deadline-alert {
  display: inline-flex;
  align-items: center;
  border-radius: 999px;
  padding: 6px 10px;
  background: #fff7ed;
  color: #c2410c;
  font-size: 12px;
  font-weight: 700;
}

.deadline-alert-overdue {
  background: #fee2e2;
  color: #b91c1c;
}

.deadline-text-urgent {
  color: #c2410c;
  font-weight: 700;
}

.status-select {
  width: auto;
  min-width: 120px;
}

.icon-action-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border: none;
  border-radius: 12px;
  padding: 10px 14px;
  background: #eff6ff;
  color: #1d4ed8;
  cursor: pointer;
  text-decoration: none;
}

.danger-action-btn {
  background: #fef2f2;
  color: #b91c1c;
}

.action-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  min-width: 18px;
  font-size: 14px;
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
  overflow: hidden;
}

.modal-card {
  width: min(100%, 640px);
  max-height: calc(100vh - 40px);
  overflow-y: auto;
  overscroll-behavior: contain;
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
}

.modal-actions {
  justify-content: flex-end;
}

.detail-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  margin-top: 20px;
}

.detail-item {
  display: grid;
  gap: 6px;
  padding: 14px;
  border-radius: 16px;
  background: #f8fbff;
}

.detail-rule-item {
  border: 1px solid #bfdbfe;
  background: #eff6ff;
}

.detail-item-full {
  grid-column: 1 / -1;
}

.detail-item p {
  margin: 0;
  color: #475569;
  line-height: 1.6;
}

.detail-label {
  font-size: 12px;
  color: #64748b;
}

.form-tip {
  margin: -4px 0 0;
  color: #64748b;
  font-size: 13px;
}

.form-error {
  color: #dc2626;
  font-weight: 600;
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
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  color: #334155;
  font-weight: 700;
}

.dependency-heading small,
.dependency-option small,
.empty-dependency {
  color: #64748b;
  font-size: 13px;
  font-weight: 500;
}

.dependency-option {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  background: #fff;
  color: #0f172a;
}

.dependency-option input {
  width: auto;
}

.empty-dependency {
  margin: 0;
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

.expand-enter-active,
.expand-leave-active {
  transition: all 0.22s ease;
  transform-origin: top;
}

.expand-enter-from,
.expand-leave-to {
  opacity: 0;
  transform: scaleY(0.96);
}

@media (max-width: 640px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .header-actions {
    justify-content: flex-start;
  }

  .stats-grid {
    grid-template-columns: 1fr;
  }

  .task-card-top,
  .section-title,
  .modal-actions {
    flex-direction: column;
    align-items: flex-start;
  }

  .task-inline-tools {
    width: 100%;
    justify-content: flex-start;
  }

  .status-select {
    width: 100%;
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }

  .dependency-option {
    grid-template-columns: auto minmax(0, 1fr);
  }

  .dependency-option small {
    grid-column: 2;
  }
}
</style>
