export interface Task {
  id: number;
  title: string;
  description?: string;
  status: 'TODO' | 'DOING' | 'DONE';
  priority: 'LOW' | 'MEDIUM' | 'HIGH';
  deadline?: string; // ISO 8601 格式字符串
  createdAt: string;
  updatedAt: string;
}

export interface TaskListResponse {
  total: number;
  page: number;
  size: number;
  totalPages: number;
  tasks: Task[];
}

export interface CreateTaskData {
  title: string;
  description?: string;
  status?: 'TODO' | 'DOING' | 'DONE';
  priority?: 'LOW' | 'MEDIUM' | 'HIGH';
  deadline?: string;
}

export interface UpdateTaskData extends Partial<CreateTaskData> {}
