package com.backend.service;

import com.backend.entity.Task;
import com.backend.entity.Task.TaskStatus;

/**
 * 任务操作日志服务接口
 * <p>
 * 统一封装任务操作日志写入逻辑，避免日志记录代码散落在Controller或业务方法中。
 * </p>
 */
public interface TaskLogService {

    /**
     * 记录任务创建日志
     *
     * @param actorUserId 操作人用户ID，必须来自当前登录用户
     * @param task        已成功创建的任务
     */
    void recordTaskCreated(Long actorUserId, Task task);

    /**
     * 记录任务基本信息修改日志
     * <p>
     * 基本信息包括标题、描述、优先级、截止时间等。
     * </p>
     *
     * @param actorUserId   操作人用户ID，必须来自当前登录用户
     * @param task          修改后的任务
     * @param changedFields 本次发生变化的字段摘要
     */
    void recordBasicInfoUpdated(Long actorUserId, Task task, String changedFields);

    /**
     * 记录任务状态修改日志
     *
     * @param actorUserId 操作人用户ID，必须来自当前登录用户
     * @param task        修改后的任务
     * @param oldStatus   修改前状态
     * @param newStatus   修改后状态
     */
    void recordStatusUpdated(Long actorUserId, Task task, TaskStatus oldStatus, TaskStatus newStatus);

    /**
     * 记录任务负责人修改日志
     *
     * @param actorUserId   操作人用户ID，必须来自当前登录用户
     * @param task          修改后的任务
     * @param oldAssigneeId 修改前负责人用户ID
     * @param newAssigneeId 修改后负责人用户ID
     */
    void recordAssigneeUpdated(Long actorUserId, Task task, Long oldAssigneeId, Long newAssigneeId);

    /**
     * 记录任务依赖新增日志
     *
     * @param actorUserId     操作人用户ID，必须来自当前登录用户
     * @param task            当前任务
     * @param dependsOnTaskId 新增的前置任务ID
     */
    void recordDependencyAdded(Long actorUserId, Task task, Long dependsOnTaskId);

    /**
     * 记录任务依赖删除日志
     *
     * @param actorUserId     操作人用户ID，必须来自当前登录用户
     * @param task            当前任务
     * @param dependsOnTaskId 被删除的前置任务ID
     */
    void recordDependencyRemoved(Long actorUserId, Task task, Long dependsOnTaskId);

    /**
     * 记录任务删除日志
     * <p>
     * 删除任务前应先保留任务快照，再写入日志，保证任务删除后仍能追踪。
     * </p>
     *
     * @param actorUserId 操作人用户ID，必须来自当前登录用户
     * @param task        即将被删除或已通过权限校验的任务
     */
    void recordTaskDeleted(Long actorUserId, Task task);
}