package com.backend.service;

import java.util.List;

import org.springframework.lang.Nullable;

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
     */
    TeamResponse createTeam(Long userId, String teamName, @Nullable String description);

    /**
     * 查询我加入的所有团队
     */
    List<MyTeamResponse> getMyTeams(Long userId);

    /**
     * 查看团队成员列表
     */
    List<TeamMemberResponse> getTeamMembers(Long teamId, Long userId);

    /**
     * 添加团队成员
     */
    void addTeamMember(Long teamId, Long userId, Long memberUserId);

    /**
     * 修改团队成员角色
     */
    void updateMemberRole(Long teamId, Long userId, Long memberId, Role newRole);

    /**
     * 删除团队成员
     */
    void deleteMember(Long teamId, Long userId, Long memberId);

    /**
     * 成员主动离开团队
     */
    void leaveTeam(Long teamId, Long userId);
}
