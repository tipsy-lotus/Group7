package com.backend.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * 任务实体类
 * 对应数据库表：tasks
 */
@Entity
@Table(name = "tasks")
@Data
@NoArgsConstructor
@ToString(exclude = "description") // 打印日志时不会输出超长描述
public class Task {

    /**
     * 任务ID（主键，自增）
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 任务标题
     * 长度不超过100
     * 非空
     */
    @Column(nullable = false, length = 100)
    private String title;

    /**
     * 任务描述
     * text类型,储存长文本
     */
    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * 任务状态
     * - TODO: 待办
     * - DOING: 进行中
     * - DONE: 已完成
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskStatus status = TaskStatus.TODO;

    /**
     * 任务优先级
     * - LOW: 低优先级
     * - MEDIUM: 中优先级
     * - HIGH: 高优先级
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskPriority priority = TaskPriority.MEDIUM;

    /**
     * 截止时间
     */
    @Column(nullable = false, name = "deadline")
    private LocalDateTime deadline;

    /**
     * 所属用户ID（外键）
     * - 非空
     * - 关联 users 表的 id
     */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * 所属团队ID（外键）
     * - 关联 teams 表的 id
     * - 团队任务时非空，个人任务时可空
     */
    @Column(name = "team_id")
    private Long teamId;

    /**
     * 被分配执行的用户ID（外键）
     * - 关联 users 表的 id
     * - 团队任务时使用，表示任务分配给谁执行
     * - 个人任务时可空
     */
    @Column(name = "assignee_id")
    private Long assigneeId;
    /**
     * 创建时间
     */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /**
     * 业务构造方法（创建任务时使用）
     * 
     * @param title  任务标题
     * @param userId 所属用户ID
     */
    public Task(String title, Long userId) {
        this.title = title;
        this.userId = userId;
    }

    /**
     * 业务构造方法（创建任务时使用，包含更多信息）
     * 
     * @param title       任务标题
     * @param description 任务描述
     * @param priority    优先级
     * @param deadline    截止时间
     * @param userId      所属用户ID
     */
    public Task(String title, String description, TaskPriority priority, LocalDateTime deadline, Long userId) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.deadline = deadline;
        this.userId = userId;
    }

    /**
     * 业务构造方法（创建团队任务时使用）
     * 
     * @param title       任务标题
     * @param description 任务描述
     * @param priority    优先级
     * @param deadline    截止时间
     * @param userId      所属用户ID（任务创建者）
     * @param teamId      所属团队ID
     * @param assigneeId  被分配执行的用户ID（可为null，表示暂未分配）
     */
    public Task(String title, String description, TaskPriority priority, LocalDateTime deadline,
            Long userId, Long teamId, Long assigneeId) {
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.deadline = deadline;
        this.userId = userId;
        this.teamId = teamId;
        this.assigneeId = assigneeId;
    }

    /**
     * 持久化前自动设置创建时间和更新时间
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 更新前自动设置更新时间
     */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * 任务状态枚举
     */
    public enum TaskStatus {
        TODO, DOING, DONE
    }

    /**
     * 任务优先级枚举
     */
    public enum TaskPriority {
        LOW, MEDIUM, HIGH
    }
}
