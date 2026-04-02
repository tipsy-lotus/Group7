package com.backend.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.backend.dto.TaskCreateRequest;
import com.backend.dto.TaskPageResponse;
import com.backend.dto.TaskResponse;
import com.backend.dto.TaskUpdateRequest;
import com.backend.entity.Task;
import com.backend.entity.Task.TaskPriority;
import com.backend.entity.Task.TaskStatus;
import com.backend.exception.BadRequestException;
import com.backend.exception.ForbiddenException;
import com.backend.exception.NotFoundException;
import com.backend.repository.TaskRepository;
import com.backend.service.TaskService;

import lombok.RequiredArgsConstructor;

/**
 * 任务服务实现类
 * <p>实现了{@link TaskService}接口，提供任务相关的业务逻辑</p>
 */
@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService{
    private final TaskRepository taskRepository;
    // 最大分页大小
    private static final int MAX_PAGE_SIZE = 50;
    /**
     * 查看任务列表（支持状态、优先级筛选，多字段排序）
     *
     * @param userId  用户ID（筛选当前用户的任务，必传）
     * @param page    页码（从1开始，<=0时默认1）
     * @param size    每页条数（<=0时默认10，>50时默认50）
     * @param status  任务状态筛选（可选值TODO/DOING/DONE，不传则不筛选）
     * @param priority 任务优先级筛选（可选值：LOW/MEDIUM/HIGH，不传则不筛选）
     * @param sort    排序参数（格式：字段名,方向，如"deadline,asc"；默认"createdAt,desc"）
     * @return 分页任务响应对象，包含当前页任务列表、总页数、总条数等
     */
    @Override
    public TaskPageResponse listTasks(Long userId, int page, int size,
                                      String status, String priority, String sort) {
        if (size > MAX_PAGE_SIZE) {
            size = MAX_PAGE_SIZE;
        }   
        // 定义允许排序的白名单
        List<String> allowedSortFields = List.of("createdAt", "priority", "deadline", "status", "updatedAt");
        
        // 默认按创建时间降序排序
        String field = "createdAt";
        Sort.Direction direction = Sort.Direction.DESC;

        // 解析前端传来的排序参数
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
                throw new BadRequestException("不支持的排序字段: " + inputField);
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
                throw new BadRequestException("无效的状态值: " + status);
            }
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), statusEnum));
        }
        if (priority != null && !priority.isEmpty()) {
            TaskPriority priorityEnum;
            try {
                priorityEnum = TaskPriority.valueOf(priority.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("无效的优先级值: " + priority);
            }
            spec = spec.and((root, query, cb) -> cb.equal(root.get("priority"), priorityEnum));
        }

        Page<Task> taskPage = taskRepository.findAll(spec, pageable);
        List<TaskResponse> taskResponses = taskPage.getContent().stream()
                .map(TaskResponse::new)
                .toList();
        return new TaskPageResponse(taskPage, taskResponses);
    }

    /**
     * 查看单个任务详情
     *
     * @param userId  用户ID（用于校验任务归属权，必传）
     * @param taskId  任务ID（必传）
     * @return 任务详情响应对象，包含任务所有字段信息
     */
    @Override
    public TaskResponse getTaskById(Long userId, Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("任务不存在"));
        if (!task.getUserId().equals(userId)) {
            throw new ForbiddenException("无权访问该任务");
        }
        return new TaskResponse(task);
    }

    /**
     * 创建任务
     *
     * @param userId  用户ID（必传）
     * @param request 任务创建请求对象
     * @return 任务响应对象，包含创建后的任务信息
     */
    @Override
    @Transactional
    public TaskResponse createTask(Long userId, TaskCreateRequest request) {
        // 截止时间不能是过去
        if (request.getDeadline().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("截止时间不能是过去的时间");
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

    /**
     * 删除任务
     *
     * @param userId  用户ID（用于校验任务归属权，必传）
     * @param taskId  任务ID（必传）
     */
    @Override
    @Transactional
    public void deleteTask(Long userId, Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("任务不存在"));
        if (!task.getUserId().equals(userId)) {
            throw new ForbiddenException("无权删除该任务");
        }
        taskRepository.delete(task);
    }
    
    /**
     * 更新任务
     *
     * @param userId  用户ID（用于校验任务归属权，必传）
     * @param taskId  任务ID（必传）
     * @param request 任务更新请求对象
     * @return 任务响应对象，包含更新后的任务信息
     */
    @Override
    @Transactional
    public TaskResponse updateTask(Long userId, Long taskId, TaskUpdateRequest request) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("任务不存在"));
        if (!task.getUserId().equals(userId)) {
            throw new ForbiddenException("无权修改该任务");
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
                throw new BadRequestException("截止时间不能是过去的时间");
            }
            task.setDeadline(request.getDeadline());
        }
        task.setUpdatedAt(LocalDateTime.now());
        Task updated = taskRepository.save(task);
        return new TaskResponse(updated);
    }
}
