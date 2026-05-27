package com.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.backend.entity.TeamMember;
import com.backend.entity.TeamMember.MemberStatus;
import com.backend.entity.TeamMember.Role;

/**
 * 团队成员关系数据访问层
 */
@Repository
public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {

    /**
     * 根据团队ID查找所有成员关系
     *
     * @param teamId 团队ID
     * @return 成员关系列表
     */
    List<TeamMember> findByTeamId(Long teamId);

    /**
     * 根据团队ID和成员状态查找成员关系
     *
     * @param teamId 团队ID
     * @param status 成员状态
     * @return 成员关系列表
     */
    List<TeamMember> findByTeamIdAndStatus(Long teamId, MemberStatus status);

    /**
     * 根据用户ID查找所有加入过的团队成员关系
     *
     * @param userId 用户ID
     * @return 成员关系列表
     */
    List<TeamMember> findByUserId(Long userId);

    /**
     * 根据用户ID和成员状态查找团队成员关系
     *
     * @param userId 用户ID
     * @param status 成员状态
     * @return 成员关系列表
     */
    List<TeamMember> findByUserIdAndStatus(Long userId, MemberStatus status);

    /**
     * 根据团队ID和用户ID查找成员关系
     *
     * @param teamId 团队ID
     * @param userId 用户ID
     * @return 成员关系（可能为空）
     */
    Optional<TeamMember> findByTeamIdAndUserId(Long teamId, Long userId);

    /**
     * 根据团队ID、用户ID和成员状态查找成员关系
     *
     * @param teamId 团队ID
     * @param userId 用户ID
     * @param status 成员状态
     * @return 成员关系（可能为空）
     */
    Optional<TeamMember> findByTeamIdAndUserIdAndStatus(Long teamId, Long userId, MemberStatus status);

    /**
     * 检查用户是否是团队成员
     *
     * @param teamId 团队ID
     * @param userId 用户ID
     * @return 是否是成员
     */
    boolean existsByTeamIdAndUserId(Long teamId, Long userId);

    /**
     * 检查用户是否是指定状态的团队成员
     *
     * @param teamId 团队ID
     * @param userId 用户ID
     * @param status 成员状态
     * @return 是否存在该状态的成员关系
     */
    boolean existsByTeamIdAndUserIdAndStatus(Long teamId, Long userId, MemberStatus status);

    /**
     * 根据团队ID和角色查找成员
     *
     * @param teamId 团队ID
     * @param role   角色
     * @return 成员列表
     */
    List<TeamMember> findByTeamIdAndRole(Long teamId, Role role);

    /**
     * 删除团队的所有成员
     *
     * @param teamId 团队ID
     */
    void deleteByTeamId(Long teamId);

    /**
     * 删除指定团队中指定用户的成员记录
     *
     * @param teamId 团队ID
     * @param userId 用户ID
     */
    void deleteByTeamIdAndUserId(Long teamId, Long userId);

    /**
     * 根据团队ID统计成员数量
     *
     * @param teamId 团队ID
     * @return 成员数量
     */
    long countByTeamId(Long teamId);
}