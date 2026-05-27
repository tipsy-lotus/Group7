package com.backend.service;

import org.springframework.lang.Nullable;

import com.backend.dto.TaskCreateRequest;
import com.backend.dto.TaskPageResponse;
import com.backend.dto.TaskResponse;
import com.backend.dto.TaskUpdateRequest;

import jakarta.validation.constraints.NotNull;

public interface TaskService {
    // 查看任务列表（支持分页和筛选）
    TaskPageResponse listTasks(
            @NotNull Long userId,
            int page,
            int size,
            @Nullable String status,
            @Nullable String priority,
            @Nullable String sort,
            @Nullable Long teamId);

    // 查看单个任务详情（包括依赖关系）
    TaskResponse getTaskById(@NotNull Long userId, @NotNull Long taskId);

    // 创建任务
    TaskResponse createTask(@NotNull Long userId, @NotNull TaskCreateRequest request);

    // 删除任务
    void deleteTask(@NotNull Long userId, @NotNull Long taskId);

    // 更新任务
    TaskResponse updateTask(@NotNull Long userId, @NotNull Long taskId, @NotNull TaskUpdateRequest request);

    // 新增任务依赖关系
    void addTaskDependency(@NotNull Long userId, @NotNull Long taskId, @NotNull Long dependsOnTaskId);

    // 删除任务依赖关系
    void deleteTaskDependency(@NotNull Long userId, @NotNull Long taskId, @NotNull Long dependsOnTaskId);
}
