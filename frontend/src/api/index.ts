import request from '@/utils/http';
import type { Task, TaskListResponse, CreateTaskData, UpdateTaskData } from '@/types/task';
import type {
  AddTeamMemberData,
  CreateTeamData,
  MyTeam,
  Team,
  TeamMember,
  UpdateTeamMemberRoleData,
} from '@/types/team';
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
    teamId?: number;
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
  async addTaskDependency(id: number, dependsOnTaskId: number) {
    return request.post<null>(`/tasks/${id}/dependencies`, { dependsOnTaskId });
  },
  async deleteTaskDependency(id: number, dependsOnTaskId: number) {
    return request.delete<null>(`/tasks/${id}/dependencies/${dependsOnTaskId}`);
  },
};

export const teamApi = {
  async createTeam(data: CreateTeamData) {
    return request.post<Team>('/teams', data);
  },
  async getMyTeams() {
    return request.get<MyTeam[]>('/teams/my');
  },
  async getTeamMembers(teamId: number) {
    return request.get<TeamMember[]>(`/teams/${teamId}/members`);
  },
  async addTeamMember(teamId: number, data: AddTeamMemberData) {
    return request.post<null>(`/teams/${teamId}/members`, data);
  },
  async updateTeamMemberRole(teamId: number, userId: number, data: UpdateTeamMemberRoleData) {
    return request.put<null>(`/teams/${teamId}/members/${userId}/role`, data);
  },
  async removeTeamMember(teamId: number, userId: number) {
    return request.delete<null>(`/teams/${teamId}/members/${userId}`);
  },
  async leaveTeam(teamId: number) {
    return request.post<null>(`/teams/${teamId}/leave`);
  },
  async dissolveTeam(teamId: number) {
    return request.post<null>(`/teams/${teamId}/dissolve`);
  },
};
