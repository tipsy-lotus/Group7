package com.backend.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 任务操作日志实体类
 * <p>
 * 对应数据库表：task_logs
 * 用于记录任务创建、修改、状态变更、负责人变更、依赖变更、删除等关键操作。
 * </p>
 */
@Entity
@Table(name = "task_logs", indexes = {
        @Index(name = "idx_task_logs_task_id", columnList = "task_id"),
        @Index(name = "idx_task_logs_team_id", columnList = "team_id"),
        @Index(name = "idx_task_logs_actor_user_id", columnList = "actor_user_id"),
        @Index(name = "idx_task_logs_created_at", columnList = "created_at")
})
@Data
@NoArgsConstructor
public class TaskLog {

    /**
     * 日志ID，主键，自增
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 关联任务ID
     * <p>
     * 即使任务被删除，也保留原任务ID，便于后续追踪。
     * </p>
     */
    @Column(name = "task_id", nullable = false)
    private Long taskId;

    /**
     * 任务标题快照
     * <p>
     * 用于任务删除后仍能展示日志所属任务。
     * </p>
     */
    @Column(name = "task_title_snapshot", nullable = false, length = 100)
    private String taskTitleSnapshot;

    /**
     * 操作人用户ID
     * <p>
     * 必须使用后端从当前登录状态中获取的用户ID，不能信任前端传入的actorId。
     * </p>
     */
    @Column(name = "actor_user_id", nullable = false)
    private Long actorUserId;

    /**
     * 操作人用户名快照
     * <p>
     * 用于前端展示“谁进行了操作”。如果查询不到用户名，可为空。
     * </p>
     */
    @Column(name = "actor_username_snapshot", length = 20)
    private String actorUsernameSnapshot;

    /**
     * 操作类型
     * <p>
     * 例如任务创建、基本信息修改、状态修改、负责人修改等。
     * </p>
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "operation_type", nullable = false, length = 40)
    private OperationType operationType;

    /**
     * 操作对象类型
     * <p>
     * 用于说明本次操作影响的是任务本身、任务状态、负责人还是依赖关系。
     * </p>
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 40)
    private TargetType targetType;

    /**
     * 日志所属范围
     * <p>
     * 个人任务为PERSONAL，团队任务为TEAM。
     * </p>
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 20)
    private ScopeType scopeType;

    /**
     * 团队ID
     * <p>
     * 个人任务为空，团队任务记录所属团队ID。
     * </p>
     */
    @Column(name = "team_id")
    private Long teamId;

    /**
     * 相关任务ID
     * <p>
     * 主要用于任务依赖变更，例如记录被新增或删除的前置任务ID。
     * 普通任务创建、修改、删除场景可为空。
     * </p>
     */
    @Column(name = "related_task_id")
    private Long relatedTaskId;

    /**
     * 变更前的值
     * <p>
     * 例如原状态、原负责人、原优先级等。
     * </p>
     */
    @Column(name = "old_value", length = 255)
    private String oldValue;

    /**
     * 变更后的值
     * <p>
     * 例如新状态、新负责人、新优先级等。
     * </p>
     */
    @Column(name = "new_value", length = 255)
    private String newValue;

    /**
     * 可读的变更摘要
     * <p>
     * 用于前端直接展示，例如“将任务状态从TODO修改为DONE”。
     * 不应记录密码、Token、JWT等敏感信息。
     * </p>
     */
    @Column(name = "summary", nullable = false, length = 500)
    private String summary;

    /**
     * 日志创建时间
     */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /**
     * 业务构造方法
     *
     * @param taskId                关联任务ID
     * @param taskTitleSnapshot     任务标题快照
     * @param actorUserId           操作人用户ID
     * @param actorUsernameSnapshot 操作人用户名快照
     * @param operationType         操作类型
     * @param targetType            操作对象类型
     * @param scopeType             日志所属范围
     * @param teamId                团队ID，个人任务为空
     * @param relatedTaskId         相关任务ID，主要用于依赖变更
     * @param oldValue              变更前的值
     * @param newValue              变更后的值
     * @param summary               可读的变更摘要
     */
    public TaskLog(Long taskId,
            String taskTitleSnapshot,
            Long actorUserId,
            String actorUsernameSnapshot,
            OperationType operationType,
            TargetType targetType,
            ScopeType scopeType,
            Long teamId,
            Long relatedTaskId,
            String oldValue,
            String newValue,
            String summary) {
        this.taskId = taskId;
        this.taskTitleSnapshot = taskTitleSnapshot;
        this.actorUserId = actorUserId;
        this.actorUsernameSnapshot = actorUsernameSnapshot;
        this.operationType = operationType;
        this.targetType = targetType;
        this.scopeType = scopeType;
        this.teamId = teamId;
        this.relatedTaskId = relatedTaskId;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.summary = summary;
    }

    /**
     * 持久化前自动设置日志创建时间
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    /**
     * 任务操作类型枚举
     */
    public enum OperationType {
        /**
         * 创建任务
         */
        TASK_CREATED,

        /**
         * 修改任务标题、描述、优先级、截止时间等基本信息
         */
        BASIC_INFO_UPDATED,

        /**
         * 修改任务状态
         */
        STATUS_UPDATED,

        /**
         * 修改任务负责人
         */
        ASSIGNEE_UPDATED,

        /**
         * 新增任务依赖关系
         */
        DEPENDENCY_ADDED,

        /**
         * 删除任务依赖关系
         */
        DEPENDENCY_REMOVED,

        /**
         * 删除任务
         */
        TASK_DELETED,

        /**
         * 成员主动离开团队后，未完成任务被取消分配
         */
        TASK_UNASSIGNED_AFTER_MEMBER_LEFT,

        /**
         * 成员被移出团队后，未完成任务被取消分配
         */
        TASK_UNASSIGNED_AFTER_MEMBER_REMOVED,

        /**
         * 团队解散后，任务状态或访问方式发生变化
         */
        TEAM_DISBANDED_TASK_CHANGED
    }

    /**
     * 操作对象类型枚举
     */
    public enum TargetType {
        /**
         * 个人任务
         */
        PERSONAL_TASK,

        /**
         * 团队任务
         */
        TEAM_TASK,

        /**
         * 任务状态
         */
        TASK_STATUS,

        /**
         * 任务负责人
         */
        TASK_ASSIGNEE,

        /**
         * 任务依赖关系
         */
        TASK_DEPENDENCY
    }

    /**
     * 日志所属范围枚举
     */
    public enum ScopeType {
        /**
         * 个人任务范围
         */
        PERSONAL,

        /**
         * 团队任务范围
         */
        TEAM
    }
}