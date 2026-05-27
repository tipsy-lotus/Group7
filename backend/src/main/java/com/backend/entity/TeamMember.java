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
import jakarta.persistence.UniqueConstraint;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 团队成员关系实体类
 * <p>
 * 对应数据库表：team_members
 * </p>
 * <p>
 * 记录用户与团队的关联关系，包含角色权限与成员生命周期状态。
 * </p>
 */
@Entity
@Table(name = "team_members", uniqueConstraints = {
        @UniqueConstraint(columnNames = { "team_id", "user_id" })
})
@Data
@NoArgsConstructor
public class TeamMember {

    /**
     * 成员ID（主键，自增）
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 团队ID（外键，关联 teams 表）
     */
    @Column(name = "team_id", nullable = false)
    private Long teamId;

    /**
     * 用户ID（外键，关联 users 表）
     */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * 角色权限
     * <p>
     * OWNER：团队所有者，拥有最高权限
     * ADMIN：管理员，可管理成员和任务
     * MEMBER：普通成员，可查看和操作任务
     * </p>
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /**
     * 成员生命周期状态
     * <p>
     * ACTIVE：当前仍是团队成员
     * LEFT：成员主动离开团队
     * REMOVED：成员被Owner移出团队
     * </p>
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberStatus status = MemberStatus.ACTIVE;

    /**
     * 成员离开或被移出时间
     */
    @Column(name = "left_at")
    private LocalDateTime leftAt;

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
     * 业务构造方法
     *
     * @param teamId 团队ID
     * @param userId 用户ID
     * @param role   角色
     */
    public TeamMember(Long teamId, Long userId, Role role) {
        this.teamId = teamId;
        this.userId = userId;
        this.role = role;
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
     * 角色枚举
     */
    public enum Role {
        OWNER,
        ADMIN,
        MEMBER
    }

    /**
     * 成员生命周期状态枚举
     */
    public enum MemberStatus {
        ACTIVE,
        LEFT,
        REMOVED
    }
}