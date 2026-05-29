package com.backend.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.backend.dto.MyTeamResponse;
import com.backend.dto.TeamMemberResponse;
import com.backend.dto.TeamResponse;
import com.backend.entity.Team;
import com.backend.entity.TeamMember;
import com.backend.entity.TeamMember.MemberStatus;
import com.backend.entity.TeamMember.Role;
import com.backend.entity.User;
import com.backend.exception.BadRequestException;
import com.backend.exception.ConflictException;
import com.backend.exception.ForbiddenException;
import com.backend.exception.NotFoundException;
import com.backend.repository.TaskRepository;
import com.backend.repository.TeamMemberRepository;
import com.backend.repository.TeamRepository;
import com.backend.repository.UserRepository;
import com.backend.service.TeamService;
import com.backend.util.PermissionChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 团队管理业务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TeamServiceImpl implements TeamService {

    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;
    private final PermissionChecker permissionChecker;

    /**
     * 创建团队
     * 
     * 步骤：
     * 1. 参数校验
     * 2. 检查团队名称是否重复
     * 3. 检查用户是否存在
     * 4. 保存团队
     * 5. 将创建者添加为Owner
     */
    @Override
    @Transactional
    public TeamResponse createTeam(Long userId, String teamName, String description) {
        // 1. 参数校验
        if (userId == null || userId <= 0) {
            throw new BadRequestException("用户ID不合法");
        }
        if (teamName == null || teamName.isBlank()) {
            throw new BadRequestException("团队名称不能为空");
        }
        if (teamName.length() < 2 || teamName.length() > 50) {
            throw new BadRequestException("团队名称长度必须在2-50个字符之间");
        }

        // 2. 检查团队名称是否重复
        if (teamRepository.existsByName(teamName)) {
            throw new ConflictException("团队名称已存在");
        }

        // 3. 检查用户是否存在
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("用户不存在"));

        // 4. 保存团队
        Team team = new Team(teamName, description, userId);
        Team savedTeam = teamRepository.save(team);
        log.info("创建团队成功: teamId={}, teamName={}, ownerId={}", savedTeam.getId(), teamName, userId);

        // 5. 将创建者添加为Owner
        TeamMember ownerMember = new TeamMember(savedTeam.getId(), userId, Role.OWNER);
        teamMemberRepository.save(ownerMember);

        // 6. 返回团队信息
        return new TeamResponse(
                savedTeam.getId(),
                savedTeam.getName(),
                savedTeam.getDescription(),
                savedTeam.getOwnerId(),
                savedTeam.getCreatedAt(),
                savedTeam.getUpdatedAt());
    }

    /**
     * 查询我加入的所有团队
     * 
     * 仅返回当前成员关系状态为ACTIVE且团队状态为ACTIVE的团队
     */
    @Override
    public List<MyTeamResponse> getMyTeams(Long userId) {
        // 1. 参数校验
        if (userId == null || userId <= 0) {
            throw new BadRequestException("用户ID不合法");
        }

        // 2. 检查用户是否存在
        if (!userRepository.existsById(userId)) {
            throw new NotFoundException("用户不存在");
        }

        // 3. 查询用户加入的ACTIVE成员关系
        List<TeamMember> teamMembers = teamMemberRepository.findByUserIdAndStatus(userId, MemberStatus.ACTIVE);

        // 4. 转换为MyTeamResponse，仅包含ACTIVE团队
        List<MyTeamResponse> myTeams = teamMembers.stream()
                .map(member -> {
                    Team team = teamRepository.findById(member.getTeamId())
                            .orElseThrow(() -> new NotFoundException("团队不存在"));
                    // 仅返回ACTIVE状态的团队
                    if (team.getStatus() == com.backend.entity.Team.TeamStatus.ACTIVE) {
                        return new MyTeamResponse(team.getId(), team.getName(), member.getRole());
                    }
                    return null;
                })
                .filter(response -> response != null)
                .collect(Collectors.toList());

        log.info("查询用户的有效团队列表成功: userId={}, teamCount={}", userId, myTeams.size());
        return myTeams;
    }

    /**
     * 查看团队成员列表
     * 
     * 要求当前用户是该团队的ACTIVE成员
     */
    @Override
    public List<TeamMemberResponse> getTeamMembers(Long teamId, Long userId) {
        // 1. 参数校验
        if (teamId == null || teamId <= 0) {
            throw new BadRequestException("团队ID不合法");
        }
        if (userId == null || userId <= 0) {
            throw new BadRequestException("用户ID不合法");
        }

        // 2. 检查团队是否存在
        if (!teamRepository.existsById(teamId)) {
            throw new NotFoundException("团队不存在");
        }

        // 3. 检查用户是否是团队的ACTIVE成员（权限检查）
        TeamMember userMember = teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("您不是该团队的有效成员"));

        // 4. 查询团队的所有ACTIVE成员
        List<TeamMember> teamMembers = teamMemberRepository.findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE);

        // 5. 转换为TeamMemberResponse（获取用户信息）
        List<TeamMemberResponse> memberResponses = teamMembers.stream()
                .map(member -> {
                    User user = userRepository.findById(member.getUserId())
                            .orElseThrow(() -> new NotFoundException("成员用户不存在"));
                    return new TeamMemberResponse(member.getUserId(), user.getUsername(), member.getRole());
                })
                .collect(Collectors.toList());

        log.info("查询团队成员列表成功: teamId={}, userId={}, memberCount={}", teamId, userId, memberResponses.size());
        return memberResponses;
    }

    /**
     * 添加团队成员
     */
    @Override
    @Transactional
    public void addTeamMember(Long teamId, Long userId, Long memberUserId) {
        // 1. 参数校验
        if (teamId == null || teamId <= 0) {
            throw new BadRequestException("团队ID不合法");
        }
        if (userId == null || userId <= 0) {
            throw new BadRequestException("当前用户ID不合法");
        }
        if (memberUserId == null || memberUserId <= 0) {
            throw new BadRequestException("成员用户ID不合法");
        }

        // 2. 检查团队是否存在且状态为ACTIVE
        if (!teamRepository.existsByIdAndStatus(teamId, com.backend.entity.Team.TeamStatus.ACTIVE)) {
            throw new NotFoundException("团队不存在或已被解散");
        }

        // 3. 检查当前用户是否是有效的Admin或Owner（权限检查）
        permissionChecker.checkActiveTeamAdminOrOwner(teamId, userId);

        // 4. 检查被添加用户是否存在
        if (!userRepository.existsById(memberUserId)) {
            throw new NotFoundException("用户不存在");
        }

        // 5. 检查用户是否已是团队的有效成员（不重复添加）
        if (teamMemberRepository.existsByTeamIdAndUserIdAndStatus(teamId, memberUserId, MemberStatus.ACTIVE)) {
            throw new ConflictException("用户已是团队成员");
        }

        // 6. 创建新的TeamMember记录（默认角色为MEMBER）
        TeamMember newMember = new TeamMember(teamId, memberUserId, Role.MEMBER);
        teamMemberRepository.save(newMember);

        log.info("添加团队成员成功: teamId={}, memberId={}, operatorId={}", teamId, memberUserId, userId);
    }

    /**
     * 修改团队成员角色
     */
    @Override
    @Transactional
    public void updateMemberRole(Long teamId, Long userId, Long memberId, Role newRole) {
        // 1. 参数校验
        if (teamId == null || teamId <= 0) {
            throw new BadRequestException("团队ID不合法");
        }
        if (userId == null || userId <= 0) {
            throw new BadRequestException("当前用户ID不合法");
        }
        if (memberId == null || memberId <= 0) {
            throw new BadRequestException("成员用户ID不合法");
        }
        if (newRole == null) {
            throw new BadRequestException("新角色不能为空");
        }

        // 2. 检查团队是否存在且状态为ACTIVE
        if (!teamRepository.existsByIdAndStatus(teamId, com.backend.entity.Team.TeamStatus.ACTIVE)) {
            throw new NotFoundException("团队不存在或已被解散");
        }

        // 3. 检查当前用户是否是有效的Admin或Owner（权限检查）
        permissionChecker.checkActiveTeamAdminOrOwner(teamId, userId);

        // 4. 检查目标用户是否是团队的有效成员
        TeamMember targetMember = teamMemberRepository
                .findByTeamIdAndUserIdAndStatus(teamId, memberId, MemberStatus.ACTIVE)
                .orElseThrow(() -> new NotFoundException("用户不是团队的有效成员"));

        // 5. 检查不能修改Owner的角色
        if (targetMember.getRole() == Role.OWNER) {
            throw new BadRequestException("非法的角色变更");
        }

        // 6. 检查新角色只能是ADMIN或MEMBER
        if (newRole == Role.OWNER) {
            throw new BadRequestException("非法的角色变更");
        }

        // 7. 更新成员角色
        targetMember.setRole(newRole);
        teamMemberRepository.save(targetMember);

        log.info("修改团队成员角色成功: teamId={}, memberId={}, newRole={}, operatorId={}", teamId, memberId, newRole, userId);
    }

    /**
     * 删除团队成员
     * 
     * 实际操作：将成员状态标记为 REMOVED，而非删除记录
     * 
     * 步骤：
     * 1. 参数校验
     * 2. 检查团队是否存在
     * 3. 检查当前用户是否是Owner（权限检查）
     * 4. 检查目标成员是否是团队成员且状态为ACTIVE
     * 5. 检查不能删除Owner
     * 6. 检查不能删除自己
     * 7. 将成员状态标记为REMOVED，设置leftAt
     * 8. 清理该成员在团队中的未完成任务（设为未分配）
     */
    @Override
    @Transactional
    public void deleteMember(Long teamId, Long userId, Long memberId) {
        // 1. 参数校验
        if (teamId == null || teamId <= 0) {
            throw new BadRequestException("团队ID不合法");
        }
        if (userId == null || userId <= 0) {
            throw new BadRequestException("当前用户ID不合法");
        }
        if (memberId == null || memberId <= 0) {
            throw new BadRequestException("成员用户ID不合法");
        }

        // 2. 检查团队是否存在且状态为ACTIVE
        if (!teamRepository.existsByIdAndStatus(teamId, com.backend.entity.Team.TeamStatus.ACTIVE)) {
            throw new NotFoundException("团队不存在或已被解散");
        }

        // 3. 检查当前用户是否是有效的Admin或Owner（权限检查）
        permissionChecker.checkActiveTeamAdminOrOwner(teamId, userId);

        // 4. 检查目标成员是否是团队成员且状态为ACTIVE
        TeamMember targetMember = teamMemberRepository
                .findByTeamIdAndUserIdAndStatus(teamId, memberId, MemberStatus.ACTIVE)
                .orElseThrow(() -> new NotFoundException("用户不是该团队的有效成员"));

        // 5. 检查不能删除Owner
        if (targetMember.getRole() == Role.OWNER) {
            throw new BadRequestException("不能移除团队Owner");
        }

        // 6. 检查不能删除自己
        if (userId.equals(memberId)) {
            throw new BadRequestException("不能移除自己");
        }

        // 7. 将成员状态标记为REMOVED，设置leftAt为当前时间
        targetMember.setStatus(MemberStatus.REMOVED);
        targetMember.setLeftAt(LocalDateTime.now());
        teamMemberRepository.save(targetMember);
        log.info("成员状态已标记为REMOVED: teamId={}, memberId={}, operatorId={}", teamId, memberId, userId);

        // 8. 清理该成员在团队中的未完成任务（设为未分配）
        int unassignedCount = taskRepository.unassignUnfinishedTasks(teamId, memberId);
        log.info("清理未完成任务: teamId={}, memberId={}, unassignedCount={}", teamId, memberId, unassignedCount);

        log.info("移除团队成员成功: teamId={}, memberId={}, operatorId={}", teamId, memberId, userId);
    }

    /**
     * 成员主动离开团队
     *
     * Owner 不允许直接离开，只能先解散团队。
     */
    @Override
    @Transactional
    public void leaveTeam(Long teamId, Long userId) {
        // 1. 参数校验
        if (teamId == null || teamId <= 0) {
            throw new BadRequestException("团队ID不合法");
        }
        if (userId == null || userId <= 0) {
            throw new BadRequestException("当前用户ID不合法");
        }

        // 2. 检查团队是否存在且状态为ACTIVE
        if (!teamRepository.existsByIdAndStatus(teamId, com.backend.entity.Team.TeamStatus.ACTIVE)) {
            throw new NotFoundException("团队不存在或已被解散");
        }

        // 3. 查找当前用户的有效成员关系
        TeamMember currentMember = teamMemberRepository
                .findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE)
                .orElseThrow(() -> new NotFoundException("您不是该团队的有效成员"));

        // 4. Owner 不允许直接离开
        if (currentMember.getRole() == Role.OWNER) {
            throw new BadRequestException("Owner不能直接离开团队，请先解散团队");
        }

        // 5. 标记为 LEFT，记录离开时间
        currentMember.setStatus(MemberStatus.LEFT);
        currentMember.setLeftAt(LocalDateTime.now());
        teamMemberRepository.save(currentMember);
        log.info("成员状态已标记为LEFT: teamId={}, memberId={}", teamId, userId);

        // 6. 清理该成员在团队中的未完成任务（设为未分配）
        int unassignedCount = taskRepository.unassignUnfinishedTasks(teamId, userId);
        log.info("清理未完成任务: teamId={}, memberId={}, unassignedCount={}", teamId, userId, unassignedCount);

        log.info("成员主动离开团队成功: teamId={}, memberId={}", teamId, userId);
    }

    /**
     * Owner 解散团队
     * 
     * 步骤：
     * 1. 参数校验
     * 2. 检查团队是否存在且状态为ACTIVE
     * 3. 检查当前用户是否是团队Owner
     * 4. 检查不能重复解散
     * 5. 将团队状态标记为DISBANDED，设置disbandedAt
     * 6. 历史数据保留（不删除）
     */
    @Override
    @Transactional
    public void dissolveTeam(Long teamId, Long userId) {
        // 1. 参数校验
        if (teamId == null || teamId <= 0) {
            throw new BadRequestException("团队ID不合法");
        }
        if (userId == null || userId <= 0) {
            throw new BadRequestException("当前用户ID不合法");
        }

        // 2. 检查团队是否存在且状态为ACTIVE
        Team team = teamRepository.findByIdAndStatus(teamId, com.backend.entity.Team.TeamStatus.ACTIVE)
                .orElseThrow(() -> new NotFoundException("团队不存在或已被解散"));

        // 3. 检查当前用户是否是团队Owner
        if (!userId.equals(team.getOwnerId())) {
            throw new ForbiddenException("只有团队Owner可以解散团队");
        }

        // 4. 将团队状态标记为DISBANDED，设置disbandedAt为当前时间
        team.setStatus(com.backend.entity.Team.TeamStatus.DISBANDED);
        team.setDisbandedAt(LocalDateTime.now());
        teamRepository.save(team);
        log.info("团队已解散: teamId={}, disbandedAt={}, ownerId={}", teamId, team.getDisbandedAt(), userId);

        // 5. 历史数据保留（不删除成员关系、任务、依赖关系等）
        // 当成员尝试访问解散团队时，权限检查会通过 existsByIdAndStatus(ACTIVE) 失败，从而拦截访问

        log.info("解散团队成功: teamId={}, userId={}", teamId, userId);
    }
}
