import request from '@/utils/http';
import type { Task, TaskListResponse, CreateTaskData, UpdateTaskData } from '@/types/task';
import type { LoginData, LoginRequestData, RegisterData } from '@/types/user';

export const authApi = {
  async register(data: RegisterData) {
    return request.post<null>('/auth/register', data);
  },
  async login(data: LoginRequestData): Promise<LoginData> {
    return request.post<LoginData>('/auth/login', data);
  },
};

export const taskApi = {
  async getTasks(params?: {
    page?: number;
    size?: number;
    status?: 'TODO' | 'DOING' | 'DONE';
    priority?: 'LOW' | 'MEDIUM' | 'HIGH';
    sort?: string;
  }): Promise<TaskListResponse> {
    return request.get<TaskListResponse>('/tasks', { params });
  },
  async getTaskById(id: number) {
    return request.get<Task>(`/tasks/${id}`);
  },
  async createTask(data: CreateTaskData) {
    return request.post<Task>('/tasks', data);
  },
  async updateTask(id: number, data: UpdateTaskData) {
    return request.put<Task>(`/tasks/${id}`, data);
  },
  async deleteTask(id: number) {
    return request.delete<null>(`/tasks/${id}`);
  },
};
