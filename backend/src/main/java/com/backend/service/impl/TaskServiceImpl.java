package com.backend.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.backend.dto.TaskCreateRequest;
import com.backend.dto.TaskDependencyListResponse;
import com.backend.dto.TaskDependencyResponse;
import com.backend.dto.TaskPageResponse;
import com.backend.dto.TaskResponse;
import com.backend.dto.TaskUpdateRequest;
import com.backend.entity.Task;
import com.backend.entity.Task.TaskPriority;
import com.backend.entity.Task.TaskStatus;
import com.backend.entity.TaskDependency;
import com.backend.entity.Team;
import com.backend.entity.Team.TeamStatus;
import com.backend.entity.TeamMember;
import com.backend.entity.TeamMember.MemberStatus;
import com.backend.entity.TeamMember.Role;
import com.backend.exception.BadRequestException;
import com.backend.exception.ConflictException;
import com.backend.exception.ForbiddenException;
import com.backend.exception.NotFoundException;
import com.backend.repository.TaskDependencyRepository;
import com.backend.repository.TaskRepository;
import com.backend.repository.TeamMemberRepository;
import com.backend.repository.TeamRepository;
import com.backend.service.TaskLogService;
import com.backend.service.TaskService;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@Service
@Validated
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final List<String> ALLOWED_SORT_FIELDS = List.of(
            "createdAt", "deadline", "updatedAt");

    private final TaskRepository taskRepository;
    private final TaskDependencyRepository taskDependencyRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final TaskLogService taskLogService;

    /**
     * 查看任务列表（支持状态、优先级筛选，多字段排序）
     *
     * @param userId   用户ID
     * @param page     页码（从1开始，<=0时默认1）
     * @param size     每页条数（<=0时默认10，>50时默认50）
     * @param status   任务状态筛选（可选值TODO/DOING/DONE，不传则不筛选）
     * @param priority 任务优先级筛选（可选值：LOW/MEDIUM/HIGH，不传则不筛选）
     * @param sort     排序参数（格式：字段名,方向，如"deadline,asc"；默认"createdAt,desc"）
     * @param teamId   团队ID（可选）
     * @return 分页任务响应对象，包含当前页任务列表、总页数、总条数等
     */
    @Override
    public TaskPageResponse listTasks(
            @NotNull Long userId,
            int page,
            int size,
            @Nullable String status,
            @Nullable String priority,
            @Nullable String sort,
            @Nullable Long teamId) {
        Pageable pageable = buildPageable(page, size, sort);
        // 如果teamId为null，则查询个人任务和分配给用户的团队任务；否则查询指定团队的任务
        Specification<Task> spec = (teamId == null)
                ? myTasksSpec(userId, status, priority)
                : teamTasksSpec(userId, teamId, status, priority);
        Page<Task> taskPage = taskRepository.findAll(spec, pageable);
        Map<Long, Boolean> blockedMap = buildBlockedMap(taskPage.getContent());
        // 输出任务列表时，返回每个任务是否存在未完成的前置任务
        return new TaskPageResponse(taskPage,
                taskPage.getContent().stream()
                        .map(task -> new TaskResponse(task, null, null, blockedMap.getOrDefault(task.getId(), false)))
                        .toList());
    }

    /**
     * 查看单个任务详情
     *
     * @param userId 用户ID（用于校验任务归属权，必传）
     * @param taskId 任务ID（必传）
     * @return 任务详情响应对象，包含任务所有字段信息
     */
    @Override
    public TaskResponse getTaskById(@NotNull Long userId, @NotNull Long taskId) {
        Task task = findTask(taskId);
        checkReadPermission(userId, task); // 权限校验
        TaskDependencyListResponse dependencies = buildDependencyList(task);
        return new TaskResponse(
                task,
                dependencies.getPredecessors(),
                dependencies.getSuccessors(),
                taskDependencyRepository.existsUnfinishedPredecessor(task.getId()));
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
    public TaskResponse createTask(@NotNull Long userId, @NotNull TaskCreateRequest request) {
        validateDeadline(request.getDeadline());

        Task task = new Task();
        task.setUserId(userId);
        task.setTeamId(request.getTeamId());

        if (request.getTeamId() == null) { // 个人任务
            if (request.getAssigneeId() != null) {
                throw new BadRequestException("个人任务不支持指定负责人");
            }
            task.setAssigneeId(null);
        } else { // 团队任务
            ensureAdminOrOwner(request.getTeamId(), userId); // 权限校验
            Long assigneeId = request.getAssigneeId();
            if (assigneeId != null && !isTeamMember(request.getTeamId(), assigneeId)) {
                throw new BadRequestException("任务只能分配给当前团队成员");
            }
            task.setAssigneeId(assigneeId);
        }

        task.setTitle(request.getTitle());
        task.setDescription(request.getDescription());
        task.setStatus(Optional.ofNullable(request.getStatus()).orElse(TaskStatus.TODO));
        task.setPriority(Optional.ofNullable(request.getPriority()).orElse(TaskPriority.MEDIUM));
        task.setDeadline(request.getDeadline());

        Task savedTask = taskRepository.save(task);
        taskLogService.recordTaskCreated(userId, savedTask); // 创建任务成功后记录日志
        return new TaskResponse(savedTask, null, null, false);
    }

    /**
     * 删除任务
     *
     * @param userId 用户ID（必传）
     * @param taskId 任务ID（必传）
     */
    @Override
    @Transactional
    public void deleteTask(@NotNull Long userId, @NotNull Long taskId) {
        Task task = findTask(taskId);
        if (task.getTeamId() == null) {
            if (!userId.equals(task.getUserId())) {
                throw new ForbiddenException("没有权限删除该个人任务");
            }
        } else {
            ensureAdminOrOwner(task.getTeamId(), userId);
        }

        // 删除任务前记录任务日志
        taskLogService.recordTaskDeleted(userId, task);

        // 删除任务时同时删除相关依赖关系，但后继任务仍保留
        taskDependencyRepository.deleteByTaskId(taskId);
        taskDependencyRepository.deleteByDependsOnTaskId(taskId);
        taskRepository.delete(task);
    }

    /**
     * 更新任务
     *
     * @param userId  用户ID（必传）
     * @param taskId  任务ID（必传）
     * @param request 任务更新请求对象，包含可更新的字段信息
     * @return 更新后的任务响应对象
     */
    @Override
    @Transactional
    public TaskResponse updateTask(
            @NotNull Long userId,
            @NotNull Long taskId,
            @NotNull TaskUpdateRequest request) {
        Task task = findTask(taskId);

        String oldTitle = task.getTitle();
        String oldDescription = task.getDescription();
        TaskPriority oldPriority = task.getPriority();
        LocalDateTime oldDeadline = task.getDeadline();
        TaskStatus oldStatus = task.getStatus();
        Long oldAssigneeId = task.getAssigneeId();

        if (task.getTeamId() == null) {
            // 个人任务
            if (!userId.equals(task.getUserId())) {
                throw new ForbiddenException("没有权限更新该个人任务");
            }
            if (request.getAssigneeId() != null) {
                throw new BadRequestException("个人任务不支持指定负责人");
            }
            applyTaskUpdate(task, request);
        } else {
            // 团队任务
            TeamMember member = checkTeamPermission(task.getTeamId(), userId);
            Role role = member.getRole();

            if (role == Role.MEMBER) {
                // Member只能修改自己任务的状态
                if (!userId.equals(task.getAssigneeId())) {
                    throw new ForbiddenException("团队成员只能操作分配给自己的任务");
                }
                if (request.getStatus() == null ||
                        request.getTitle() != null || request.getDescription() != null ||
                        request.getPriority() != null || request.getDeadline() != null ||
                        request.getAssigneeId() != null) {
                    throw new ForbiddenException("团队成员只能修改任务状态");
                }
                changeTaskStatus(task, request.getStatus()); // 状态变更需要单独校验依赖关系
            } else { // ADMIN or OWNER
                if (request.getAssigneeId() != null && !isTeamMember(task.getTeamId(), request.getAssigneeId())) {
                    throw new BadRequestException("任务只能分配给当前团队成员");
                }
                applyTaskUpdate(task, request);
                // 允许设置 assigneeId 为 null（未分配状态）或有效值
                task.setAssigneeId(request.getAssigneeId());
            }
        }
        Task savedTask = taskRepository.save(task);
        recordTaskUpdateLogs(
                userId,
                savedTask,
                oldTitle,
                oldDescription,
                oldPriority,
                oldDeadline,
                oldStatus,
                oldAssigneeId);

        return new TaskResponse(
                savedTask,
                null,
                null,
                taskDependencyRepository.existsUnfinishedPredecessor(savedTask.getId()));
    }

    /**
     * 添加任务依赖
     * 
     * @param userId          当前用户ID（必传）
     * @param taskId          任务ID（必传）
     * @param dependsOnTaskId 前置任务ID（必传）
     */
    @Override
    @Transactional
    public void addTaskDependency(
            @NotNull Long userId,
            @NotNull Long taskId,
            @NotNull Long dependsOnTaskId) {
        Task task = findTask(taskId);
        Task predecessor = findTask(dependsOnTaskId);
        checkDependencyWritePermission(userId, task);
        validateDependencyScope(userId, task, predecessor);

        if (taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(taskId, dependsOnTaskId)) {
            throw new ConflictException("依赖关系已存在");
        }
        if (wouldCreateCycle(taskId, dependsOnTaskId)) {
            throw new BadRequestException("依赖关系不能形成循环");
        }

        taskDependencyRepository.save(new TaskDependency(taskId, dependsOnTaskId));
        taskLogService.recordDependencyAdded(userId, task, dependsOnTaskId);
    }

    /**
     * 删除任务依赖
     * 
     * @param userId          当前用户ID（必传）
     * @param taskId          任务ID（必传）
     * @param dependsOnTaskId 前置任务ID（必传）
     */
    @Override
    @Transactional
    public void deleteTaskDependency(
            @NotNull Long userId,
            @NotNull Long taskId,
            @NotNull Long dependsOnTaskId) {
        Task task = findTask(taskId);
        findTask(dependsOnTaskId);
        checkDependencyWritePermission(userId, task);

        if (!taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(taskId, dependsOnTaskId)) {
            throw new NotFoundException("依赖关系不存在");
        }
        taskDependencyRepository.deleteByTaskIdAndDependsOnTaskId(taskId, dependsOnTaskId);
        taskLogService.recordDependencyRemoved(userId, task, dependsOnTaskId);
    }

    // 私有辅助方法

    // 查询个人任务和分配给用户的团队任务
    private Specification<Task> myTasksSpec(
            @NotNull Long userId,
            @Nullable String status,
            @Nullable String priority) {
        Specification<Task> spec = (root, query, builder) -> builder.or(
                builder.and(builder.equal(root.get("userId"), userId), builder.isNull(root.get("teamId"))),
                builder.and(builder.equal(root.get("assigneeId"), userId), builder.isNotNull(root.get("teamId"))));
        return statusPriorityFilters(spec, status, priority);
    }

    // 查询指定团队的任务
    private Specification<Task> teamTasksSpec(
            @NotNull Long userId,
            @NotNull Long teamId,
            @Nullable String status,
            @Nullable String priority) {
        checkTeamPermission(teamId, userId); // 权限校验
        Specification<Task> spec = (root, query, builder) -> builder.equal(root.get("teamId"), teamId);
        return statusPriorityFilters(spec, status, priority);
    }

    private Specification<Task> statusPriorityFilters(
            @NotNull Specification<Task> spec,
            @Nullable String status,
            @Nullable String priority) {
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
    private TeamMember checkTeamPermission(@NotNull Long teamId, @NotNull Long userId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("团队不存在"));
        if (team.getStatus() == TeamStatus.DISBANDED) {
            throw new ConflictException("团队已解散，无法继续操作团队任务");
        }
        return teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("当前用户已不是该团队的有效成员"));
    }

    private Pageable buildPageable(int page, int size, @Nullable String sort) {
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

    private Task findTask(@NotNull Long taskId) {
        return taskRepository.findById(taskId)
                .orElseThrow(() -> new NotFoundException("任务不存在"));
    }

    // 读取权限校验
    private void checkReadPermission(@NotNull Long userId, @NotNull Task task) {
        if (task.getTeamId() == null) {
            if (!userId.equals(task.getUserId())) {
                throw new ForbiddenException("没有权限访问该个人任务");
            }
        } else {
            checkTeamPermission(task.getTeamId(), userId);
        }
    }

    private void validateDeadline(@NotNull LocalDateTime deadline) {
        if (deadline.isBefore(LocalDateTime.now())) {
            throw new BadRequestException("截止时间不能为过去的时间");
        }
    }

    private void ensureAdminOrOwner(@NotNull Long teamId, @NotNull Long userId) {
        Role role = checkTeamPermission(teamId, userId).getRole();
        if (role != Role.ADMIN && role != Role.OWNER) {
            throw new ForbiddenException("只有拥有者或管理员才能执行此操作");
        }
    }

    private void applyTaskUpdate(@NotNull Task task, @NotNull TaskUpdateRequest request) {
        if (request.getTitle() != null && !request.getTitle().isBlank()) {
            task.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }
        if (request.getStatus() != null) {
            changeTaskStatus(task, request.getStatus());
        }
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }
        if (request.getDeadline() != null) {
            validateDeadline(request.getDeadline());
            task.setDeadline(request.getDeadline());
        }
        task.setUpdatedAt(LocalDateTime.now());
    }

    /**
     * 根据任务更新前后的差异记录对应操作日志
     */
    private void recordTaskUpdateLogs(
            Long userId,
            Task savedTask,
            String oldTitle,
            String oldDescription,
            TaskPriority oldPriority,
            LocalDateTime oldDeadline,
            TaskStatus oldStatus,
            Long oldAssigneeId) {
        List<String> changedFields = new ArrayList<>();

        if (!Objects.equals(oldTitle, savedTask.getTitle())) {
            changedFields.add("标题");
        }
        if (!Objects.equals(oldDescription, savedTask.getDescription())) {
            changedFields.add("描述");
        }
        if (!Objects.equals(oldPriority, savedTask.getPriority())) {
            changedFields.add("优先级");
        }
        if (!Objects.equals(oldDeadline, savedTask.getDeadline())) {
            changedFields.add("截止时间");
        }

        if (!changedFields.isEmpty()) {
            taskLogService.recordBasicInfoUpdated(
                    userId,
                    savedTask,
                    String.join("、", changedFields));
        }

        if (!Objects.equals(oldStatus, savedTask.getStatus())) {
            taskLogService.recordStatusUpdated(
                    userId,
                    savedTask,
                    oldStatus,
                    savedTask.getStatus());
        }

        if (!Objects.equals(oldAssigneeId, savedTask.getAssigneeId())) {
            taskLogService.recordAssigneeUpdated(
                    userId,
                    savedTask,
                    oldAssigneeId,
                    savedTask.getAssigneeId());
        }
    }

    private boolean isTeamMember(@NotNull Long teamId, @NotNull Long userId) {
        return teamMemberRepository.existsByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE);
    }

    private void changeTaskStatus(@NotNull Task task, @NotNull TaskStatus targetStatus) {
        if (targetStatus == TaskStatus.DONE && taskDependencyRepository.existsUnfinishedPredecessor(task.getId())) {
            throw new BadRequestException("当前任务存在未完成前置任务，不能标记为DONE");
        }
        task.setStatus(targetStatus);
    }

    private void checkDependencyWritePermission(@NotNull Long userId, @NotNull Task task) {
        if (task.getTeamId() == null) {
            if (!userId.equals(task.getUserId())) {
                throw new ForbiddenException("无权执行该操作");
            }
        } else {
            ensureAdminOrOwner(task.getTeamId(), userId);
        }
    }

    private void validateDependencyScope(@NotNull Long userId, @NotNull Task task, @NotNull Task predecessor) {
        if (task.getId().equals(predecessor.getId())) {
            throw new BadRequestException("任务不能依赖自身");
        }
        if (task.getTeamId() == null) {
            if (predecessor.getTeamId() != null || !userId.equals(task.getUserId())
                    || !userId.equals(predecessor.getUserId())) {
                throw new BadRequestException("个人任务只能依赖当前用户自己的其他个人任务");
            }
            return;
        }
        if (predecessor.getTeamId() == null || !task.getTeamId().equals(predecessor.getTeamId())) {
            throw new BadRequestException("团队任务只能依赖同一团队中的其他任务");
        }
    }

    private boolean wouldCreateCycle(@NotNull Long taskId, @NotNull Long dependsOnTaskId) {
        ArrayDeque<Long> stack = new ArrayDeque<>();
        Set<Long> visited = new HashSet<>();
        stack.push(dependsOnTaskId);

        while (!stack.isEmpty()) {
            Long currentTaskId = stack.pop();
            if (currentTaskId.equals(taskId)) {
                return true;
            }
            if (!visited.add(currentTaskId)) {
                continue;
            }
            taskDependencyRepository.findByTaskId(currentTaskId).stream()
                    .map(TaskDependency::getDependsOnTaskId)
                    .forEach(stack::push);
        }
        return false;
    }

    private TaskDependencyListResponse buildDependencyList(@NotNull Task task) {
        List<TaskDependency> predecessorEdges = taskDependencyRepository.findByTaskId(task.getId());
        List<TaskDependency> successorEdges = taskDependencyRepository.findByDependsOnTaskId(task.getId());
        return new TaskDependencyListResponse(
                buildDependencyResponses(predecessorEdges.stream().map(TaskDependency::getDependsOnTaskId).toList()),
                buildDependencyResponses(successorEdges.stream().map(TaskDependency::getTaskId).toList()));
    }

    private List<TaskDependencyResponse> buildDependencyResponses(@NotNull List<Long> taskIds) {
        if (taskIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Task> taskMap = taskRepository.findAllById(taskIds).stream()
                .collect(Collectors.toMap(Task::getId, Function.identity()));
        List<TaskDependencyResponse> responses = new ArrayList<>();
        for (Long taskId : taskIds) {
            Task task = taskMap.get(taskId);
            if (task != null) {
                responses.add(new TaskDependencyResponse(
                        task.getId(),
                        task.getTitle(),
                        task.getStatus(),
                        task.getTeamId()));
            }
        }
        return responses;
    }

    private Map<Long, Boolean> buildBlockedMap(@NotNull List<Task> tasks) {
        return tasks.stream()
                .collect(Collectors.toMap(
                        Task::getId,
                        task -> taskDependencyRepository.existsUnfinishedPredecessor(task.getId())));
    }

}