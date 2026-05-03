package com.backend.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.backend.dto.TeamResponse;
import com.backend.entity.Team;
import com.backend.entity.TeamMember;
import com.backend.entity.TeamMember.Role;
import com.backend.entity.User;
import com.backend.exception.BadRequestException;
import com.backend.exception.ConflictException;
import com.backend.exception.NotFoundException;
import com.backend.repository.TeamMemberRepository;
import com.backend.repository.TeamRepository;
import com.backend.repository.UserRepository;
import com.backend.service.TeamService;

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
}
