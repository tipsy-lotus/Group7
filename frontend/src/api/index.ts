import request from '@/utils/http';
import type { Task, TaskListResponse, CreateTaskData, UpdateTaskData } from '@/types/task';
import type { LoginData, LoginRequestData, RegisterData } from '@/types/user';

// 用户认证 API
export const authApi = {
  // 用户注册
  async register(data: RegisterData) {
    return request.post<null>('/auth/register', data);
  },
  // 用户登录
  async login(data: LoginRequestData): Promise<LoginData> {
    return request.post<LoginData>('/auth/login', data);
  },
};

// 任务管理 API
export const taskApi = {
  // 获取任务列表 (支持分页、筛选、排序)
  async getTasks(params?: {
    page?: number;
    size?: number;
    status?: 'TODO' | 'DOING' | 'DONE';
    priority?: 'LOW' | 'MEDIUM' | 'HIGH';
    sort?: string;
  }): Promise<TaskListResponse>  {
    return request.get<TaskListResponse>('/tasks', { params });
  },
  // 获取单个任务详情
  async getTaskById(id: number) {
    return request.get<Task>(`/tasks/${id}`);
  },
  // 创建任务
  async createTask(data: CreateTaskData) {
    return request.post<Task>('/tasks', data);
  },
  // 更新任务
  async updateTask(id: number, data: UpdateTaskData) {
    return request.put<Task>(`/tasks/${id}`, data);
  },
  // 删除任务
  async deleteTask(id: number) {
    return request.delete<null>(`/tasks/${id}`);
  },
};
