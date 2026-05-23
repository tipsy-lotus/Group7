package com.backend.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 任务依赖关系实体类
 * <p>
 * 对应数据库表：task_dependencies
 * </p>
 * <p>
 * 表示 task_id 依赖于 depends_on_task_id（前置任务）。
 * </p>
 */
@Entity
@Table(name = "task_dependencies", uniqueConstraints = @UniqueConstraint(columnNames = { "task_id",
        "depends_on_task_id" }), indexes = {
                @Index(name = "idx_task_dependencies_task_id", columnList = "task_id"),
                @Index(name = "idx_task_dependencies_depends_on_task_id", columnList = "depends_on_task_id")
        })
@Data
@NoArgsConstructor
public class TaskDependency {

    /**
     * 依赖关系ID（主键，自增）
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 当前任务ID（后继任务，外键关联 tasks 表）
     */
    @Column(name = "task_id", nullable = false)
    private Long taskId;

    /**
     * 被依赖的任务ID（前置任务，外键关联 tasks 表）
     */
    @Column(name = "depends_on_task_id", nullable = false)
    private Long dependsOnTaskId;

    /**
     * 创建时间
     */
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    /**
     * 业务构造方法
     *
     * @param taskId          当前任务ID（后继任务）
     * @param dependsOnTaskId 被依赖的任务ID（前置任务）
     */
    public TaskDependency(Long taskId, Long dependsOnTaskId) {
        this.taskId = taskId;
        this.dependsOnTaskId = dependsOnTaskId;
    }

    /**
     * 持久化前自动设置创建时间
     */
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}