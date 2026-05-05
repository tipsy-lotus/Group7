package com.backend.service;

import java.util.List;

import com.backend.dto.MyTeamResponse;
import com.backend.dto.TeamMemberResponse;
import com.backend.dto.TeamResponse;
import com.backend.entity.TeamMember.Role;

/**
 * 团队管理业务接口
 */
public interface TeamService {

    /**
     * 创建团队
     * 
     * @param userId      创建者用户ID（自动成为Owner）
     * @param teamName    团队名称
     * @param description 团队描述（可选）
     * @return 新建的团队信息
     * @throws com.backend.exception.BadRequestException 参数不合法
     * @throws com.backend.exception.ConflictException   团队名称已存在
     * @throws com.backend.exception.NotFoundException   用户不存在
     */
    TeamResponse createTeam(Long userId, String teamName, String description);

    /**
     * 查询我加入的所有团队
     * 
     * @param userId 用户ID
     * @return 我加入的团队列表及我在各团队中的角色
     * @throws com.backend.exception.NotFoundException 用户不存在
     */
    List<MyTeamResponse> getMyTeams(Long userId);

    /**
     * 查看团队成员列表
     * 
     * @param teamId 团队ID
     * @param userId 当前用户ID（用于权限检查）
     * @return 团队成员列表（包含userId、username、role）
     * @throws com.backend.exception.BadRequestException 参数不合法
     * @throws com.backend.exception.NotFoundException   团队不存在或用户不是团队成员
     * @throws com.backend.exception.ForbiddenException  无权访问该团队
     */
    List<TeamMemberResponse> getTeamMembers(Long teamId, Long userId);

    /**
     * 添加团队成员
     * 
     * @param teamId       团队ID
     * @param userId       当前用户ID（需要Owner权限）
     * @param memberUserId 要添加的成员用户ID
     * @throws com.backend.exception.BadRequestException 参数不合法
     * @throws com.backend.exception.NotFoundException   团队或用户不存在
     * @throws com.backend.exception.ForbiddenException  无Owner权限
     * @throws com.backend.exception.ConflictException   用户已是团队成员
     */
    void addTeamMember(Long teamId, Long userId, Long memberUserId);

    /**
     * 修改团队成员角色
     * 
     * @param teamId   团队ID
     * @param userId   当前用户ID（需要Owner权限）
     * @param memberId 要修改角色的成员用户ID
     * @param newRole  新角色（只允许ADMIN或MEMBER）
     * @throws com.backend.exception.BadRequestException 参数不合法或非法的角色变更
     * @throws com.backend.exception.NotFoundException   团队不存在或用户不是团队成员
     * @throws com.backend.exception.ForbiddenException  无Owner权限或尝试修改Owner角色
     */
    void updateMemberRole(Long teamId, Long userId, Long memberId, Role newRole);

    /**
     * 删除团队成员
     * 
     * @param teamId   团队ID
     * @param userId   当前用户ID（需要Owner权限）
     * @param memberId 要删除的成员用户ID
     * @throws com.backend.exception.BadRequestException 参数不合法或尝试删除Owner
     * @throws com.backend.exception.NotFoundException   团队不存在或用户不是团队成员
     * @throws com.backend.exception.ForbiddenException  无Owner权限
     */
    void deleteMember(Long teamId, Long userId, Long memberId);
}
