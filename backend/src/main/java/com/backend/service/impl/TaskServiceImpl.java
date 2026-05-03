package com.backend.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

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
import com.backend.entity.TeamMember;
import com.backend.entity.TeamMember.Role;
import com.backend.exception.BadRequestException;
import com.backend.exception.ForbiddenException;
import com.backend.exception.NotFoundException;
import com.backend.repository.TaskRepository;
import com.backend.repository.TeamMemberRepository;
import com.backend.repository.TeamRepository;
import com.backend.repository.UserRepository;
import com.backend.service.TaskService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final List<String> ALLOWED_SORT_FIELDS = List.of(
        "createdAt", "deadline", "updatedAt");

    private final TaskRepository taskRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;

    /**
     * 查看任务列表（支持状态、优先级筛选，多字段排序）
     *
     * @param userId  用户ID
     * @param page    页码（从1开始，<=0时默认1）
     * @param size    每页条数（<=0时默认10，>50时默认50）
     * @param status  任务状态筛选（可选值TODO/DOING/DONE，不传则不筛选）
     * @param priority 任务优先级筛选（可选值：LOW/MEDIUM/HIGH，不传则不筛选）
     * @param sort    排序参数（格式：字段名,方向，如"deadline,asc"；默认"createdAt,desc"）
     * @param teamId  团队ID（可选）
     * @return 分页任务响应对象，包含当前页任务列表、总页数、总条数等
     */
    @Override
    public TaskPageResponse listTasks(Long userId, int page, int size, String status, String priority, String sort,
                                      Long teamId) {
        Pageable pageable = buildPageable(page, size, sort);
        // 如果teamId为null，则查询个人任务和分配给用户的团队任务；否则查询指定团队的任务
        Specification<Task> spec = (teamId == null)
                ? myTasksSpec(userId, status, priority)     
                : teamTasksSpec(userId, teamId, status, priority);  
        Page<Task> taskPage = taskRepository.findAll(spec, pageable);
        return new TaskPageResponse(taskPage,
                taskPage.getContent().stream().map(TaskResponse::new).toList());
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
        Task task = findTask(taskId);
        checkReadPermission(userId, task); // 权限校验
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

    // 私有辅助方法 

    // 查询个人任务和分配给用户的团队任务
    private Specification<Task> myTasksSpec(Long userId, String status, String priority) {
        Specification<Task> spec = (root, query, builder) -> builder.or(
                builder.and(builder.equal(root.get("userId"), userId), builder.isNull(root.get("teamId"))),
                builder.and(builder.equal(root.get("assigneeId"), userId), builder.isNotNull(root.get("teamId")))
        );
        return statusPriorityFilters(spec, status, priority);
    }

    // 查询指定团队的任务
    private Specification<Task> teamTasksSpec(Long userId, Long teamId, String status, String priority) {
        checkTeamPermission(teamId, userId);  // 权限校验
        Specification<Task> spec = (root, query, builder) -> builder.equal(root.get("teamId"), teamId);
        return statusPriorityFilters(spec, status, priority);
    }

    private Specification<Task> statusPriorityFilters(Specification<Task> spec, String status, String priority) {
        if (status != null && !status.isBlank()) {
            TaskStatus statusEnum;
            try {
                statusEnum = TaskStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("无效的任务状态: " + status);
            }
            spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), statusEnum));
        }
        if (priority != null && !priority.isBlank()) {
            TaskPriority priorityEnum;
            try {
                priorityEnum = TaskPriority.valueOf(priority.toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException("无效的任务优先级: " + priority);
            }
            spec = spec.and((root, q, cb) -> cb.equal(root.get("priority"), priorityEnum));
        }
        return spec;
    }
    
    // 团队权限校验
    private TeamMember checkTeamPermission(Long teamId, Long userId) {
        if (!teamRepository.existsById(teamId)) {
            throw new NotFoundException("团队不存在");
        }
        return teamMemberRepository.findByTeamIdAndUserId(teamId, userId)
                .orElseThrow(() -> new ForbiddenException("非团队成员无法访问团队任务"));
    }

    private Pageable buildPageable(int page, int size, String sort) {
        int pageSize = Math.min(size, MAX_PAGE_SIZE);
        String field = "createdAt";
        Sort.Direction direction = Sort.Direction.DESC;

        if (sort != null && !sort.isBlank()) {
            String[] parts = sort.split(",");
            String inputField = parts[0];
            if (!ALLOWED_SORT_FIELDS.contains(inputField)) {
                throw new BadRequestException("不支持的排序字段: " + inputField);
            }
            field = inputField;
            if (parts.length > 1 && "asc".equalsIgnoreCase(parts[1])) {
                direction = Sort.Direction.ASC;
            }
        }
        return PageRequest.of(page - 1, pageSize, Sort.by(direction, field));
    }

    private Task findTask(Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("任务不存在"));
    }

    // 读取权限校验
    private void checkReadPermission(Long userId, Task task) {
        if (task.getTeamId() == null) {
            if (!userId.equals(task.getUserId())) {
                throw new ForbiddenException("没有权限访问该个人任务");
            }
        } else {
            checkTeamPermission(task.getTeamId(), userId);
        }
    }
    
}