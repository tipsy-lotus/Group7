package com.backend.util;

import java.util.Optional;

import org.springframework.stereotype.Component;

import com.backend.entity.TeamMember;
import com.backend.entity.TeamMember.Role;
import com.backend.exception.ForbiddenException;
import com.backend.exception.NotFoundException;
import com.backend.repository.TeamMemberRepository;

import lombok.RequiredArgsConstructor;

/**
 * 权限检查工具类
 * 
 * 提供基于角色的权限校验方法，用于Service层进行权限检查。
 */
@Component
@RequiredArgsConstructor
public class PermissionChecker {

    private final TeamMemberRepository teamMemberRepository;

    /**
     * 检查用户是否是团队的Owner
     * 
     * @param teamId 团队ID
     * @param userId 用户ID
     * @throws NotFoundException  用户不是团队成员
     * @throws ForbiddenException 用户不是Owner
     */
    public void checkTeamOwner(Long teamId, Long userId) {
        TeamMember member = teamMemberRepository
                .findByTeamIdAndUserId(teamId, userId)
                .orElseThrow(() -> new NotFoundException("您不是该团队的成员"));

        if (member.getRole() != Role.OWNER) {
            throw new ForbiddenException("只有团队Owner可以执行此操作");
        }
    }

    /**
     * 检查用户是否是团队的Admin或Owner
     * 
     * @param teamId 团队ID
     * @param userId 用户ID
     * @throws NotFoundException  用户不是团队成员
     * @throws ForbiddenException 用户权限不足
     */
    public void checkTeamAdminOrOwner(Long teamId, Long userId) {
        TeamMember member = teamMemberRepository
                .findByTeamIdAndUserId(teamId, userId)
                .orElseThrow(() -> new NotFoundException("您不是该团队的成员"));

        if (member.getRole() == Role.MEMBER) {
            throw new ForbiddenException("权限不足，需要Admin或Owner权限");
        }
    }

    /**
     * 检查用户是否是团队的成员
     * 
     * @param teamId 团队ID
     * @param userId 用户ID
     * @throws NotFoundException 用户不是团队成员
     */
    public void checkTeamMember(Long teamId, Long userId) {
        teamMemberRepository
                .findByTeamIdAndUserId(teamId, userId)
                .orElseThrow(() -> new NotFoundException("您不是该团队的成员"));
    }

    /**
     * 获取用户在团队中的角色
     * 
     * @param teamId 团队ID
     * @param userId 用户ID
     * @return 用户角色（Optional）
     */
    public Optional<Role> getUserRole(Long teamId, Long userId) {
        return teamMemberRepository
                .findByTeamIdAndUserId(teamId, userId)
                .map(TeamMember::getRole);
    }
}
