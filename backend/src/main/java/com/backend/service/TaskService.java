package com.backend.service;

import com.backend.dto.TaskCreateRequest;
import com.backend.dto.TaskPageResponse;
import com.backend.dto.TaskResponse;
import com.backend.dto.TaskUpdateRequest;

import org.springframework.lang.Nullable;

public interface TaskService {
    // 查看任务列表（支持分页和筛选）
    TaskPageResponse listTasks(
            Long userId,
            int page,
            int size,
            @Nullable String status,
            @Nullable String priority,
            @Nullable String sort,
            @Nullable Long teamId);

    // 查看单个任务详情
    TaskResponse getTaskById(Long userId, Long taskId);

    // 创建任务
    TaskResponse createTask(Long userId, TaskCreateRequest request);

    // 删除任务
    void deleteTask(Long userId, Long taskId);

    // 更新任务
    TaskResponse updateTask(Long userId, Long taskId, TaskUpdateRequest request);
}
