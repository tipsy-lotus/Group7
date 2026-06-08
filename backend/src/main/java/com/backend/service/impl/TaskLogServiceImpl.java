package com.backend.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.backend.entity.Task;
import com.backend.entity.Task.TaskStatus;
import com.backend.entity.TaskLog;
import com.backend.entity.TaskLog.OperationType;
import com.backend.entity.TaskLog.ScopeType;
import com.backend.entity.TaskLog.TargetType;
import com.backend.repository.TaskLogRepository;
import com.backend.repository.UserRepository;
import com.backend.service.TaskLogService;

import lombok.RequiredArgsConstructor;

/**
 * 任务操作日志服务实现类
 * <p>
 * 统一负责构造并保存任务操作日志，避免日志写入代码散落在Controller中。
 * </p>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class TaskLogServiceImpl implements TaskLogService {

    private final TaskLogRepository taskLogRepository;
    private final UserRepository userRepository;

    /**
     * 记录任务创建日志
     */
    @Override
    public void recordTaskCreated(Long actorUserId, Task task) {
        saveLog(
                actorUserId,
                task,
                OperationType.TASK_CREATED,
                getTaskTargetType(task),
                null,
                null,
                task.getTitle(),
                "创建了任务“" + task.getTitle() + "”");
    }

    /**
     * 记录任务基本信息修改日志
     */
    @Override
    public void recordBasicInfoUpdated(
            Long actorUserId,
            Task task,
            String changedFields) {
        saveLog(
                actorUserId,
                task,
                OperationType.BASIC_INFO_UPDATED,
                getTaskTargetType(task),
                null,
                null,
                changedFields,
                "修改了任务基本信息：" + changedFields);
    }

    /**
     * 记录任务状态修改日志
     */
    @Override
    public void recordStatusUpdated(
            Long actorUserId,
            Task task,
            TaskStatus oldStatus,
            TaskStatus newStatus) {
        saveLog(
                actorUserId,
                task,
                OperationType.STATUS_UPDATED,
                TargetType.TASK_STATUS,
                null,
                enumToString(oldStatus),
                enumToString(newStatus),
                "将任务状态从“" + enumToString(oldStatus)
                        + "”修改为“" + enumToString(newStatus) + "”");
    }

    /**
     * 记录任务负责人修改日志
     */
    @Override
    public void recordAssigneeUpdated(
            Long actorUserId,
            Task task,
            Long oldAssigneeId,
            Long newAssigneeId) {
        String oldAssignee = assigneeToString(oldAssigneeId);
        String newAssignee = assigneeToString(newAssigneeId);

        saveLog(
                actorUserId,
                task,
                OperationType.ASSIGNEE_UPDATED,
                TargetType.TASK_ASSIGNEE,
                null,
                oldAssignee,
                newAssignee,
                "将任务负责人从“" + oldAssignee
                        + "”修改为“" + newAssignee + "”");
    }

    /**
     * 记录新增任务依赖日志
     */
    @Override
    public void recordDependencyAdded(
            Long actorUserId,
            Task task,
            Long dependsOnTaskId) {
        saveLog(
                actorUserId,
                task,
                OperationType.DEPENDENCY_ADDED,
                TargetType.TASK_DEPENDENCY,
                dependsOnTaskId,
                null,
                String.valueOf(dependsOnTaskId),
                "新增了前置任务依赖，前置任务ID为"
                        + dependsOnTaskId);
    }

    /**
     * 记录删除任务依赖日志
     */
    @Override
    public void recordDependencyRemoved(
            Long actorUserId,
            Task task,
            Long dependsOnTaskId) {
        saveLog(
                actorUserId,
                task,
                OperationType.DEPENDENCY_REMOVED,
                TargetType.TASK_DEPENDENCY,
                dependsOnTaskId,
                String.valueOf(dependsOnTaskId),
                null,
                "删除了前置任务依赖，前置任务ID为"
                        + dependsOnTaskId);
    }

    /**
     * 记录任务删除日志
     */
    @Override
    public void recordTaskDeleted(Long actorUserId, Task task) {
        saveLog(
                actorUserId,
                task,
                OperationType.TASK_DELETED,
                getTaskTargetType(task),
                null,
                task.getTitle(),
                null,
                "删除了任务“" + task.getTitle() + "”");
    }

    /**
     * 统一构造并保存日志
     *
     * @param actorUserId   操作人用户ID
     * @param task          关联任务
     * @param operationType 操作类型
     * @param targetType    操作对象类型
     * @param relatedTaskId 相关任务ID
     * @param oldValue      变更前的值
     * @param newValue      变更后的值
     * @param summary       可读摘要
     */
    private void saveLog(
            Long actorUserId,
            Task task,
            OperationType operationType,
            TargetType targetType,
            Long relatedTaskId,
            String oldValue,
            String newValue,
            String summary) {
        String actorUsername = getActorUsername(actorUserId);
        ScopeType scopeType = getScopeType(task);

        TaskLog taskLog = new TaskLog(
                task.getId(),
                task.getTitle(),
                actorUserId,
                actorUsername,
                operationType,
                targetType,
                scopeType,
                task.getTeamId(),
                relatedTaskId,
                oldValue,
                newValue,
                summary);

        taskLogRepository.save(taskLog);
    }

    /**
     * 获取操作人用户名快照
     */
    private String getActorUsername(Long actorUserId) {
        return userRepository.findById(actorUserId)
                .map(user -> user.getUsername())
                .orElse("未知用户");
    }

    /**
     * 判断日志属于个人任务还是团队任务
     */
    private ScopeType getScopeType(Task task) {
        return task.getTeamId() == null
                ? ScopeType.PERSONAL
                : ScopeType.TEAM;
    }

    /**
     * 根据任务范围确定操作对象类型
     */
    private TargetType getTaskTargetType(Task task) {
        return task.getTeamId() == null
                ? TargetType.PERSONAL_TASK
                : TargetType.TEAM_TASK;
    }

    /**
     * 将任务状态转换为可记录的字符串
     */
    private String enumToString(TaskStatus status) {
        return status == null ? "无" : status.name();
    }

    /**
     * 将负责人ID转换为可读内容
     */
    private String assigneeToString(Long assigneeId) {
        if (assigneeId == null) {
            return "未分配";
        }

        return userRepository.findById(assigneeId)
                .map(user -> user.getUsername() + "（ID：" + assigneeId + "）")
                .orElse("用户ID：" + assigneeId);
    }
}