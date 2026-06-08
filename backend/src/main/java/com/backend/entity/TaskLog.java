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

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Related task id. Kept even if the task is deleted.
     */
    @Column(name = "task_id", nullable = false)
    private Long taskId;

    /**
     * Snapshot for displaying logs after the task is deleted.
     */
    @Column(name = "task_title_snapshot", nullable = false, length = 100)
    private String taskTitleSnapshot;

    /**
     * Current logged-in user id who performed the operation.
     */
    @Column(name = "actor_user_id", nullable = false)
    private Long actorUserId;

    /**
     * Username snapshot for readable log display.
     */
    @Column(name = "actor_username_snapshot", length = 20)
    private String actorUsernameSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation_type", nullable = false, length = 40)
    private OperationType operationType;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 40)
    private TargetType targetType;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope_type", nullable = false, length = 20)
    private ScopeType scopeType;

    /**
     * Null for personal tasks.
     */
    @Column(name = "team_id")
    private Long teamId;

    /**
     * Used for dependency changes, such as predecessor task id.
     */
    @Column(name = "related_task_id")
    private Long relatedTaskId;

    @Column(name = "old_value", length = 255)
    private String oldValue;

    @Column(name = "new_value", length = 255)
    private String newValue;

    /**
     * Human-readable change summary. Do not store passwords, tokens, or secrets.
     */
    @Column(name = "summary", nullable = false, length = 500)
    private String summary;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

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

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public enum OperationType {
        TASK_CREATED,
        BASIC_INFO_UPDATED,
        STATUS_UPDATED,
        ASSIGNEE_UPDATED,
        DEPENDENCY_ADDED,
        DEPENDENCY_REMOVED,
        TASK_DELETED,
        TASK_UNASSIGNED_AFTER_MEMBER_LEFT,
        TASK_UNASSIGNED_AFTER_MEMBER_REMOVED,
        TEAM_DISBANDED_TASK_CHANGED
    }

    public enum TargetType {
        PERSONAL_TASK,
        TEAM_TASK,
        TASK_STATUS,
        TASK_ASSIGNEE,
        TASK_DEPENDENCY
    }

    public enum ScopeType {
        PERSONAL,
        TEAM
    }
}
