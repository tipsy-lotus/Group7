package com.backend.service;
import com.backend.dto.TaskRequest;
import com.backend.dto.TaskResponse;

public interface TaskService {
    TaskResponse createTask(Long userId, TaskRequest request);
    void deleteTask(Long userId, Long taskId);
    TaskResponse updateTask(Long userId, Long taskId, TaskRequest request);
}
