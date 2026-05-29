export interface TaskDependency {
  taskId: number;
  title: string;
  status: 'TODO' | 'DOING' | 'DONE';
  teamId?: number | null;
}

export interface Task {
  id: number;
  title: string;
  description?: string;
  status: 'TODO' | 'DOING' | 'DONE';
  priority: 'LOW' | 'MEDIUM' | 'HIGH';
  deadline?: string;
  userId?: number;
  teamId?: number | null;
  assigneeId?: number | null;
  predecessors?: TaskDependency[];
  successors?: TaskDependency[];
  blockedByUnfinishedDependencies?: boolean;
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
  teamId?: number | null;
  assigneeId?: number | null;
}

export interface UpdateTaskData extends Partial<CreateTaskData> {}
