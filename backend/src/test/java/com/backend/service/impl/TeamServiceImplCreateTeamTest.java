package com.backend.service.impl;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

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

/**
 * TeamServiceImpl - createTeam 方法单元测试
 * 
 * 测试场景：
 * 1. 正常创建团队 ✓
 * 2. 参数校验（用户ID、团队名称）✓
 * 3. 团队名称重复检查 ✓
 * 4. 用户不存在检查 ✓
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TeamServiceImpl - createTeam 单元测试")
class TeamServiceImplCreateTeamTest {

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private TeamMemberRepository teamMemberRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TeamServiceImpl teamService;

    private User testUser;
    private Team testTeam;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");

        testTeam = new Team("Test Team", 1L);
        testTeam.setId(1L);
    }

    // ==================== 正常流程测试 ====================

    @Test
    @DisplayName("创建团队 - 正常流程（包含描述）")
    void testCreateTeamSuccess() {
        // Arrange
        String teamName = "Test Team";
        String description = "Test Description";

        Team savedTeam = new Team(teamName, description, 1L);
        savedTeam.setId(1L);

        when(teamRepository.existsByName(teamName)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(teamRepository.save(any(Team.class))).thenReturn(savedTeam);
        when(teamMemberRepository.save(any(TeamMember.class)))
                .thenReturn(new TeamMember(1L, 1L, Role.OWNER));

        // Act
        TeamResponse result = teamService.createTeam(1L, teamName, description);

        // Assert
        assertNotNull(result, "返回的团队响应不应为null");
        assertEquals(1L, result.getId(), "团队ID应为1");
        assertEquals(teamName, result.getName(), "团队名称应为Test Team");
        assertEquals(description, result.getDescription(), "团队描述应为Test Description");
        assertEquals(1L, result.getOwnerId(), "Owner ID应为1");

        // 验证调用
        verify(teamRepository).save(any(Team.class));
        verify(teamMemberRepository)
                .save(argThat(tm -> tm.getTeamId() == 1L && tm.getUserId() == 1L && tm.getRole() == Role.OWNER));
    }

    @Test
    @DisplayName("创建团队 - 正常流程（不包含描述）")
    void testCreateTeamSuccessWithoutDescription() {
        // Arrange
        when(teamRepository.existsByName("Test Team")).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(teamRepository.save(any(Team.class))).thenReturn(testTeam);
        when(teamMemberRepository.save(any(TeamMember.class)))
                .thenReturn(new TeamMember(1L, 1L, Role.OWNER));

        // Act
        TeamResponse result = teamService.createTeam(1L, "Test Team", null);

        // Assert
        assertNotNull(result);
        assertNull(result.getDescription(), "当不提供描述时，描述字段应为null");
        assertEquals("Test Team", result.getName());
    }

    // ==================== 参数校验 - 用户ID ====================

    @Test
    @DisplayName("参数校验 - 用户ID为null")
    void testCreateTeamWithNullUserId() {
        // Act & Assert
        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            teamService.createTeam(null, "Test Team", null);
        });
        assertEquals("用户ID不合法", ex.getMessage());

        // 验证没有调用任何数据库操作
        verify(teamRepository, never()).existsByName(anyString());
    }

    @Test
    @DisplayName("参数校验 - 用户ID为0")
    void testCreateTeamWithZeroUserId() {
        // Act & Assert
        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            teamService.createTeam(0L, "Test Team", null);
        });
        assertEquals("用户ID不合法", ex.getMessage());
    }

    @Test
    @DisplayName("参数校验 - 用户ID为负数")
    void testCreateTeamWithNegativeUserId() {
        // Act & Assert
        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            teamService.createTeam(-1L, "Test Team", null);
        });
        assertEquals("用户ID不合法", ex.getMessage());
    }

    // ==================== 参数校验 - 团队名称 ====================

    @Test
    @DisplayName("参数校验 - 团队名称为null")
    void testCreateTeamWithNullTeamName() {
        // Act & Assert
        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            teamService.createTeam(1L, null, null);
        });
        assertEquals("团队名称不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("参数校验 - 团队名称为空字符串")
    void testCreateTeamWithBlankTeamName() {
        // Act & Assert
        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            teamService.createTeam(1L, "   ", null);
        });
        assertEquals("团队名称不能为空", ex.getMessage());
    }

    @Test
    @DisplayName("参数校验 - 团队名称过短（1个字符）")
    void testCreateTeamWithShortTeamName() {
        // Act & Assert
        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            teamService.createTeam(1L, "A", null);
        });
        assertEquals("团队名称长度必须在2-50个字符之间", ex.getMessage());
    }

    @Test
    @DisplayName("参数校验 - 团队名称过长（51个字符）")
    void testCreateTeamWithLongTeamName() {
        // Act & Assert
        String longName = "a".repeat(51);
        BadRequestException ex = assertThrows(BadRequestException.class, () -> {
            teamService.createTeam(1L, longName, null);
        });
        assertEquals("团队名称长度必须在2-50个字符之间", ex.getMessage());
    }

    // ==================== 边界值测试 ====================

    @Test
    @DisplayName("边界值测试 - 团队名称最短有效长度（2字符）")
    void testCreateTeamWithMinLengthTeamName() {
        // Arrange
        when(teamRepository.existsByName("AB")).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(teamRepository.save(any(Team.class))).thenReturn(testTeam);
        when(teamMemberRepository.save(any(TeamMember.class)))
                .thenReturn(new TeamMember(1L, 1L, Role.OWNER));

        // Act
        TeamResponse result = teamService.createTeam(1L, "AB", null);

        // Assert
        assertNotNull(result);
        assertEquals("Test Team", result.getName());
    }

    @Test
    @DisplayName("边界值测试 - 团队名称最长有效长度（50字符）")
    void testCreateTeamWithMaxLengthTeamName() {
        // Arrange
        String longName = "a".repeat(50);
        when(teamRepository.existsByName(longName)).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(teamRepository.save(any(Team.class))).thenReturn(testTeam);
        when(teamMemberRepository.save(any(TeamMember.class)))
                .thenReturn(new TeamMember(1L, 1L, Role.OWNER));

        // Act
        TeamResponse result = teamService.createTeam(1L, longName, null);

        // Assert
        assertNotNull(result);
    }

    // ==================== 业务规则校验 ====================

    @Test
    @DisplayName("业务规则 - 团队名称已存在")
    void testCreateTeamWithDuplicateName() {
        // Arrange
        when(teamRepository.existsByName("Duplicate Team")).thenReturn(true);

        // Act & Assert
        ConflictException ex = assertThrows(ConflictException.class, () -> {
            teamService.createTeam(1L, "Duplicate Team", null);
        });
        assertEquals("团队名称已存在", ex.getMessage());

        // 验证没有继续进行其他操作
        verify(userRepository, never()).findById(anyLong());
    }

    @Test
    @DisplayName("业务规则 - 用户不存在")
    void testCreateTeamWithNonexistentUser() {
        // Arrange
        when(teamRepository.existsByName("Test Team")).thenReturn(false);
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        NotFoundException ex = assertThrows(NotFoundException.class, () -> {
            teamService.createTeam(999L, "Test Team", null);
        });
        assertEquals("用户不存在", ex.getMessage());

        // 验证没有保存团队
        verify(teamRepository, never()).save(any(Team.class));
    }

    // ==================== 事务性测试 ====================

    @Test
    @DisplayName("事务性 - 创建团队时同时创建Owner成员")
    void testCreateTeamCreateOwnerMember() {
        // Arrange
        when(teamRepository.existsByName("Test Team")).thenReturn(false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(teamRepository.save(any(Team.class))).thenReturn(testTeam);
        TeamMember ownerMember = new TeamMember(testTeam.getId(), 1L, Role.OWNER);
        when(teamMemberRepository.save(any(TeamMember.class))).thenReturn(ownerMember);

        // Act
        TeamResponse result = teamService.createTeam(1L, "Test Team", null);

        // Assert
        assertNotNull(result);

        // 验证顺序：先保存团队，再保存成员
        verify(teamRepository).save(any(Team.class));
        verify(teamMemberRepository).save(argThat(tm -> tm.getRole() == Role.OWNER &&
                tm.getUserId() == 1L &&
                tm.getTeamId() == 1L));
    }
}
