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

/**
 * 团队实体类
 * <p>
 * 对应数据库表：teams
 * </p>
 * <p>
 * 每个团队由一个用户（Owner）创建，可包含多名成员。
 * </p>
 */
@Entity
@Table(name = "teams")
@Data
@NoArgsConstructor
public class Team {

    /**
     * 团队ID（主键，自增）
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 团队名称
     * <p>
     * 唯一，非空，长度2-50
     * </p>
     */
    @Column(unique = true, nullable = false, length = 50)
    private String name;

    /**
     * 团队描述（可选）
     */
    @Column(columnDefinition = "TEXT")
    private String description;

    /**
     * 团队拥有者ID（外键，关联 users 表）
     * <p>
     * 非空，创建团队时自动设置
     * </p>
     */
    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    /**
     * 团队生命周期状态
     * <p>
     * ACTIVE：正常使用中
     * DISBANDED：已解散
     * </p>
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TeamStatus status = TeamStatus.ACTIVE;

    /**
     * 团队解散时间
     */
    @Column(name = "disbanded_at")
    private LocalDateTime disbandedAt;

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
     * 业务构造方法（创建团队时使用）
     *
     * @param name    团队名称
     * @param ownerId 拥有者用户ID
     */
    public Team(String name, Long ownerId) {
        this.name = name;
        this.ownerId = ownerId;
    }

    /**
     * 业务构造方法（创建团队时使用，包含描述）
     *
     * @param name        团队名称
     * @param description 团队描述
     * @param ownerId     拥有者用户ID
     */
    public Team(String name, String description, Long ownerId) {
        this.name = name;
        this.description = description;
        this.ownerId = ownerId;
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
     * 团队生命周期状态枚举
     */
    public enum TeamStatus {
        ACTIVE,
        DISBANDED
    }
}