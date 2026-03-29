package com.backend.service.impl;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.backend.repository.TaskRepository;
import com.backend.service.TaskService;
import com.backend.entity.Task;
import com.backend.entity.Task.TaskPriority;
import com.backend.entity.Task.TaskStatus;

import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import com.backend.dto.TaskCreateRequest;
import com.backend.dto.TaskUpdateRequest;
import com.backend.dto.TaskResponse;
import com.backend.dto.TaskPageResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService{
    private final TaskRepository taskRepository;

    // 查看任务列表（支持分页和筛选）
    @Override
    public TaskPageResponse listTasks(Long userId, int page, int size,
                                      String status, String priority, String sort) {
        // 定义允许排序的白名单
        List<String> allowedSortFields = List.of("createdAt", "priority", "deadline", "status", "updatedAt");
        
        // 默认按创建时间降序排序
        String field = "createdAt";
        Sort.Direction direction = Sort.Direction.DESC;


        // 解析前端传来的排序参数，格式为 "field,direction"，例如 "createdAt,asc"
        if (sort != null && !sort.isEmpty()) {
            String[] parts = sort.split(",");
            String inputField = parts[0];
            // 如果输入的排序字段在白名单中，则使用它，否则继续使用默认排序
            if (allowedSortFields.contains(inputField)) {
                field = inputField;
                if (parts.length > 1 && "asc".equalsIgnoreCase(parts[1])) {
                    direction = Sort.Direction.ASC;
                }
            } else {
                throw new IllegalArgumentException("不支持的排序字段: " + inputField);
            }
        }
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(direction, field));

        // 构建动态查询条件
        Specification<Task> spec = (root, query, cb) -> cb.equal(root.get("userId"), userId);
        if (status != null && !status.isEmpty()) {
            TaskStatus statusEnum;
            try {
                statusEnum = TaskStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("无效的状态值: " + status);
            }
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), statusEnum));
        }
        if (priority != null && !priority.isEmpty()) {
            TaskPriority priorityEnum;
            try {
                priorityEnum = TaskPriority.valueOf(priority.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("无效的优先级值: " + priority);
            }
            spec = spec.and((root, query, cb) -> cb.equal(root.get("priority"), priorityEnum));
        }

        Page<Task> taskPage = taskRepository.findAll(spec, pageable);
        List<TaskResponse> taskResponses = taskPage.getContent().stream()
                .map(TaskResponse::new)
                .toList();
        return new TaskPageResponse(taskPage, taskResponses);
    }

    // 查看单个任务详情
    @Override
    public TaskResponse getTaskById(Long userId, Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new RuntimeException("任务不存在"));
        if (!task.getUserId().equals(userId)) {
            throw new RuntimeException("无权访问该任务");
        }
        return new TaskResponse(task);
    }

    // 创建任务
    @Override
    @Transactional
    public TaskResponse createTask(Long userId, TaskCreateRequest request) {
        // 截止时间不能是过去
        if (request.getDeadline().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("截止时间不能是过去的时间");
        }
        Task task = new Task();
        task.setUserId(userId);
        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setDeadline(request.getDeadline());
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
        } else {
            task.setStatus(TaskStatus.TODO);        // 状态默认TODO
        }
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        } else {
            task.setPriority(TaskPriority.MEDIUM);  // 优先级默认MEDIUM
        }
        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());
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
    public TaskResponse updateTask(Long userId, Long taskId, TaskUpdateRequest request) {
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
        if (request.getStatus() != null) {
            task.setStatus(request.getStatus());
        }
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }
        if (request.getDeadline() != null) {
            // 截止时间不能是过去
            if (request.getDeadline().isBefore(LocalDateTime.now())) {
                throw new IllegalArgumentException("截止时间不能是过去的时间");
            }
            task.setDeadline(request.getDeadline());
        }
        task.setUpdatedAt(LocalDateTime.now());
        Task updated = taskRepository.save(task);
        return new TaskResponse(updated);
    }
}
