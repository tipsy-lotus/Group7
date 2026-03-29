package com.backend.service.impl;

import org.springframework.stereotype.Service;

import com.backend.repository.TaskRepository;
import com.backend.service.TaskService;
import com.backend.entity.Task;
import com.backend.entity.Task.TaskPriority;
import com.backend.entity.Task.TaskStatus;

import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import com.backend.dto.TaskRequest;
import com.backend.dto.TaskResponse;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService{
    private final TaskRepository taskRepository;

    // 创建任务
    @Override
    @Transactional
    public TaskResponse createTask(Long userId, TaskRequest request) {
        // 校验标题
        if (request.getTitle() == null || request.getTitle().trim().isEmpty()) {
            throw new IllegalArgumentException("任务标题不能为空");
        }
        Task task = new Task();
        task.setUserId(userId);
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setDeadline(request.getDeadline());
        // 状态默认TODO
        if (request.getStatus() != null && !request.getStatus().isEmpty()) {
            try {
                task.setStatus(TaskStatus.valueOf(request.getStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("无效的状态值: " + request.getStatus());
            }
        }else {
            task.setStatus(TaskStatus.TODO);
        }
        // 优先级默认MEDIUM
        if (request.getPriority() != null && !request.getPriority().isEmpty()) {
            try {
                task.setPriority(TaskPriority.valueOf(request.getPriority().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("无效的优先级值: " + request.getPriority());
            }
        }else {
            task.setPriority(TaskPriority.MEDIUM);
        }
        // 保存任务到数据库
        Task savedTask = taskRepository.save(task);
        // 返回任务响应
        return new TaskResponse(savedTask);
    }

    // 删除任务
    @Override
    @Transactional
    public void deleteTask(Long userId, Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("任务不存在"));
        if (!task.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除该任务");
        }
        taskRepository.delete(task);
    }
    
    // 更新任务
    @Override
    @Transactional
    public TaskResponse updateTask(Long userId, Long taskId, TaskRequest request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("任务不存在"));
        if (!task.getUserId().equals(userId)) {
            throw new RuntimeException("无权修改该任务");
        }
        if (request.getTitle() != null && !request.getTitle().isEmpty()) {
            task.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }
        if (request.getStatus() != null && !request.getStatus().isEmpty()) {
            try {
                task.setStatus(TaskStatus.valueOf(request.getStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("无效的状态值: " + request.getStatus());
            }
        }
        if (request.getPriority() != null && !request.getPriority().isEmpty()) {
            try {
                task.setPriority(TaskPriority.valueOf(request.getPriority().toUpperCase()));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("无效的优先级值: " + request.getPriority());
            }
        }
        if (request.getDeadline() != null) {
            task.setDeadline(request.getDeadline());
        }
        Task updated = taskRepository.save(task);
        return new TaskResponse(updated);
    }
}
