<template>
  <div class="task-page">
    <header class="page-header">
      <div>
        <p class="eyebrow">任务管理</p>
        <h1>{{ username }} 的任务面板</h1>
      </div>
      <button class="secondary-btn" @click="handleLogout">退出登录</button>
    </header>

    <section class="panel">
      <div class="filters">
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
          <option value="">默认排序</option>
          <option value="deadline,asc">截止时间升序</option>
          <option value="deadline,desc">截止时间降序</option>
          <option value="createdAt,desc">创建时间降序</option>
        </select>

        <button class="secondary-btn" @click="resetFilters">重置筛选</button>
      </div>
    </section>

    <section class="panel">
      <h2>创建任务</h2>
      <form class="task-form" @submit.prevent="createNewTask">
        <input
          v-model.trim="newTask.title"
          type="text"
          placeholder="任务标题"
          maxlength="100"
          required
        />
        <p class="form-tip">标题不能为空，且最多 100 个字符。</p>
        <textarea v-model.trim="newTask.description" placeholder="任务描述（可选）" />

        <div class="form-grid">
          <select v-model="newTask.priority">
            <option value="LOW">低</option>
            <option value="MEDIUM">中</option>
            <option value="HIGH">高</option>
          </select>

          <select v-model="newTask.status">
            <option value="TODO">待办</option>
            <option value="DOING">进行中</option>
            <option value="DONE">已完成</option>
          </select>

          <input v-model="newTask.deadline" type="datetime-local" required />
        </div>

        <p class="form-tip">截止时间不能为空，且必须晚于当前时间。</p>

        <button class="primary-btn" type="submit" :disabled="creatingTask || !newTask.title">
          {{ creatingTask ? '创建中...' : '创建任务' }}
        </button>
      </form>
    </section>

    <section class="panel">
      <div class="section-title">
        <h2>任务列表</h2>
        <span>{{ total }} 条</span>
      </div>

      <p v-if="loading" class="empty-state">加载中...</p>
      <p v-else-if="tasks.length === 0" class="empty-state">暂无任务，先创建一个吧。</p>

      <div v-else class="task-list">
        <article v-for="task in tasks" :key="task.id" class="task-card">
          <div class="task-card-top">
            <div>
              <h3>{{ task.title }}</h3>
              <p v-if="task.description">{{ task.description }}</p>
            </div>

            <select
              :value="task.status"
              class="status-select"
              @change="updateTaskStatus(task, ($event.target as HTMLSelectElement).value)"
            >
              <option value="TODO">待办</option>
              <option value="DOING">进行中</option>
              <option value="DONE">已完成</option>
            </select>
          </div>

          <div class="meta-row">
            <span :class="['badge', `priority-${task.priority.toLowerCase()}`]">
              {{ getPriorityText(task.priority) }}
            </span>
            <span v-if="task.deadline">截止：{{ formatDisplayDate(task.deadline) }}</span>
            <span>创建：{{ formatDisplayDate(task.createdAt) }}</span>
          </div>

          <div class="actions">
            <button class="secondary-btn" @click="openDetailDialog(task.id)">查看详情</button>
            <button class="secondary-btn" @click="openEditDialog(task)">编辑任务</button>
            <button class="danger-btn" @click="deleteTask(task.id)">删除</button>
          </div>
        </article>
      </div>

      <div v-if="total > pageSize" class="pagination">
        <button class="secondary-btn" :disabled="currentPage === 1" @click="prevPage">
          上一页
        </button>
        <span>第 {{ currentPage }} 页 / 共 {{ totalPages }} 页</span>
        <button class="secondary-btn" :disabled="currentPage === totalPages" @click="nextPage">
          下一页
        </button>
      </div>
    </section>

    <div v-if="editingTaskId !== null" class="modal-mask" @click.self="closeEditDialog">
      <div class="modal-card">
        <div class="modal-header">
          <h3>编辑任务</h3>
          <button class="icon-btn" type="button" @click="closeEditDialog">×</button>
        </div>

        <form class="task-form" @submit.prevent="submitEditTask">
          <input
            v-model.trim="editForm.title"
            type="text"
            placeholder="任务标题"
            maxlength="100"
            required
          />
          <textarea v-model.trim="editForm.description" placeholder="任务描述（可选）" />

          <div class="form-grid">
            <select v-model="editForm.priority">
              <option value="LOW">低</option>
              <option value="MEDIUM">中</option>
              <option value="HIGH">高</option>
            </select>

            <select v-model="editForm.status">
              <option value="TODO">待办</option>
              <option value="DOING">进行中</option>
              <option value="DONE">已完成</option>
            </select>

            <input v-model="editForm.deadline" type="datetime-local" />
          </div>

          <p class="form-tip">
            标题最多 100 个字符；如截止时间留空，提交后将保持当前截止时间不变；如填写，则必须晚于当前时间。
          </p>

          <div class="modal-actions">
            <button class="secondary-btn" type="button" @click="closeEditDialog">取消</button>
            <button class="primary-btn" type="submit" :disabled="updatingTask || !editForm.title">
              {{ updatingTask ? '保存中...' : '保存修改' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <div v-if="detailTask" class="modal-mask" @click.self="closeDetailDialog">
      <div class="modal-card">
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
            <span class="detail-label">截止时间</span>
            <strong>{{ detailTask.deadline ? formatDisplayDate(detailTask.deadline) : '未设置' }}</strong>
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
import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { taskApi } from '@/api';
import type { CreateTaskData, Task, TaskListResponse } from '@/types/task';

const router = useRouter();
const username = ref(localStorage.getItem('username') || '用户');
const tasks = ref<Task[]>([]);
const loading = ref(false);
const creatingTask = ref(false);
const updatingTask = ref(false);
const currentPage = ref(1);
const pageSize = ref(10);
const total = ref(0);
const serverTotalPages = ref(1);
const editingTaskId = ref<number | null>(null);
const detailTask = ref<Task | null>(null);
const noticeMessage = ref('');

const filters = reactive({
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

const totalPages = computed(() => Math.max(1, serverTotalPages.value));

const isFutureTime = (value?: string) => {
  if (!value) return false;
  return new Date(value).getTime() > Date.now();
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
  ({
    LOW: '低优先级',
    MEDIUM: '中优先级',
    HIGH: '高优先级',
  })[priority];

const getStatusText = (status: Task['status']) =>
  ({
    TODO: '待办',
    DOING: '进行中',
    DONE: '已完成',
  })[status];

const showNotice = (message: string) => {
  noticeMessage.value = message;
  window.setTimeout(() => {
    if (noticeMessage.value === message) {
      noticeMessage.value = '';
    }
  }, 2200);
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
  } finally {
    loading.value = false;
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
};

const resetEditForm = () => {
  editForm.title = '';
  editForm.description = '';
  editForm.priority = 'MEDIUM';
  editForm.status = 'TODO';
  editForm.deadline = '';
};

const createNewTask = async () => {
  if (!newTask.title) return;
  if (newTask.title.length > 100) {
    window.alert('任务标题不能超过 100 个字符');
    return;
  }
  if (!newTask.deadline) {
    window.alert('请填写截止时间');
    return;
  }
  if (!isFutureTime(newTask.deadline)) {
    window.alert('截止时间必须晚于当前时间');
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

    await taskApi.createTask(payload);
    resetForm();
    await loadTasks();
    showNotice('任务创建成功');
  } catch (error) {
    console.error('创建任务失败', error);
  } finally {
    creatingTask.value = false;
  }
};

const updateTaskStatus = async (task: Task, status: string) => {
  try {
    await taskApi.updateTask(task.id, { status: status as Task['status'] });
    task.status = status as Task['status'];
  } catch (error) {
    console.error('更新任务状态失败', error);
    await loadTasks();
  }
};

const openEditDialog = (task: Task) => {
  editingTaskId.value = task.id;
  editForm.title = task.title;
  editForm.description = task.description || '';
  editForm.status = task.status;
  editForm.priority = task.priority;
  editForm.deadline = toInputDatetime(task.deadline);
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
  }
};

const closeDetailDialog = () => {
  detailTask.value = null;
};

const submitEditTask = async () => {
  if (editingTaskId.value === null || !editForm.title) return;
  if (editForm.title.length > 100) {
    window.alert('任务标题不能超过 100 个字符');
    return;
  }
  if (editForm.deadline && !isFutureTime(editForm.deadline)) {
    window.alert('截止时间必须晚于当前时间');
    return;
  }

  updatingTask.value = true;

  try {
    await taskApi.updateTask(editingTaskId.value, {
      title: editForm.title,
      description: editForm.description || undefined,
      status: editForm.status,
      priority: editForm.priority,
      deadline: toApiDatetime(editForm.deadline),
    });
    closeEditDialog();
    await loadTasks();
    showNotice('任务更新成功');
  } catch (error) {
    console.error('更新任务失败', error);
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
    showNotice('任务删除成功');
  } catch (error) {
    console.error('删除任务失败', error);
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
  void loadTasks();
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
}

.eyebrow {
  margin: 0 0 6px;
  color: #2563eb;
  font-size: 12px;
  text-transform: uppercase;
  letter-spacing: 0.12em;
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

.task-form {
  display: grid;
  gap: 12px;
  margin-top: 16px;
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

.task-list {
  display: grid;
  gap: 16px;
}

.task-card {
  border: 1px solid #e5edf7;
  border-radius: 18px;
  padding: 18px;
  background: #fff;
}

.task-card-top {
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
}

.task-card p {
  margin-top: 8px;
  color: #64748b;
}

.meta-row {
  color: #64748b;
  font-size: 14px;
  margin-bottom: 14px;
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

.status-select {
  width: auto;
  min-width: 120px;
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
  width: min(100%, 640px);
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
  margin: 0;
  color: #64748b;
  font-size: 13px;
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
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .task-card-top,
  .section-title,
  .modal-actions {
    flex-direction: column;
    align-items: flex-start;
  }

  .status-select {
    width: 100%;
  }

  .detail-grid {
    grid-template-columns: 1fr;
  }
}
</style>
