package com.backend.service;

import java.util.List;

import com.backend.dto.MyTeamResponse;
import com.backend.dto.TeamMemberResponse;
import com.backend.dto.TeamResponse;

/**
 * 团队管理业务接口
 */
public interface TeamService {

    /**
     * 创建团队
     * 
     * 步骤：
     * 1. 参数校验
     * 2. 检查团队名称是否重复
     * 3. 检查用户是否存在
     * 4. 保存团队
     * 5. 将创建者添加为Owner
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
     * 步骤：
     * 1. 参数校验
     * 2. 检查团队是否存在
     * 3. 检查用户是否是团队成员（权限检查）
     * 4. 查询团队所有成员
     * 5. 获取每个成员的用户信息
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
     * 步骤：
     * 1. 参数校验
     * 2. 检查团队是否存在
     * 3. 检查当前用户是否是Owner（权限检查）
     * 4. 检查被添加用户是否存在
     * 5. 检查用户是否已是团队成员（不重复添加）
     * 6. 创建新的TeamMember记录（默认角色为MEMBER）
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
}
