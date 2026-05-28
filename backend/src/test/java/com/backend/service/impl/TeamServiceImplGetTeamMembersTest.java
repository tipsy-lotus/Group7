package com.backend.service.impl;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.anyLong;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.backend.dto.TeamMemberResponse;
import com.backend.entity.TeamMember;
import com.backend.entity.TeamMember.Role;
import com.backend.entity.TeamMember.MemberStatus;
import com.backend.entity.User;
import com.backend.exception.BadRequestException;
import com.backend.exception.ForbiddenException;
import com.backend.exception.NotFoundException;
import com.backend.repository.TeamMemberRepository;
import com.backend.repository.TeamRepository;
import com.backend.repository.UserRepository;

/**
 * TeamServiceImpl - getTeamMembers 方法单元测试
 * 
 * 测试场景：
 * 1. 正常查询 - 返回团队成员列表
 * 2. 参数校验 - teamId/userId非法
 * 3. 团队不存在 - 返回404
 * 4. 用户不是团队成员 - 返回403
 * 5. 边界值测试 - 成员列表为空、单个成员、多个成员
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TeamServiceImpl - getTeamMembers 方法单元测试")
class TeamServiceImplGetTeamMembersTest {

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private TeamMemberRepository teamMemberRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TeamServiceImpl teamService;

    // ==================== 正常流程测试 ====================

    @Test
    @DisplayName("查询团队成员 - 正常流程，成功返回成员列表")
    void testGetTeamMembersSuccess() {
        // Arrange
        Long teamId = 1L;
        Long userId = 1L;

        // Mock 团队存在
        when(teamRepository.existsById(teamId)).thenReturn(true);

        // Mock 用户是团队成员
        TeamMember userMember = new TeamMember(teamId, userId, Role.OWNER);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(userMember));

        // Mock 团队的所有成员
        TeamMember member1 = new TeamMember(teamId, 1L, Role.OWNER);
        TeamMember member2 = new TeamMember(teamId, 2L, Role.ADMIN);
        TeamMember member3 = new TeamMember(teamId, 3L, Role.MEMBER);
        when(teamMemberRepository.findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE))
                .thenReturn(Arrays.asList(member1, member2, member3));

        // Mock 用户信息
        User user1 = new User();
        user1.setId(1L);
        user1.setUsername("owner1");
        User user2 = new User();
        user2.setId(2L);
        user2.setUsername("admin1");
        User user3 = new User();
        user3.setId(3L);
        user3.setUsername("member1");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user1));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user2));
        when(userRepository.findById(3L)).thenReturn(Optional.of(user3));

        // Act
        List<TeamMemberResponse> result = teamService.getTeamMembers(teamId, userId);

        // Assert
        assertNotNull(result);
        assertEquals(3, result.size());
        assertEquals("owner1", result.get(0).getUsername());
        assertEquals(Role.OWNER, result.get(0).getRole());
        assertEquals("admin1", result.get(1).getUsername());
        assertEquals(Role.ADMIN, result.get(1).getRole());
        assertEquals("member1", result.get(2).getUsername());
        assertEquals(Role.MEMBER, result.get(2).getRole());

        // Verify
        verify(teamRepository).existsById(teamId);
        verify(teamMemberRepository).findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE);
        verify(teamMemberRepository).findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE);
    }

    @Test
    @DisplayName("查询团队成员 - 成员列表为空")
    void testGetTeamMembersEmpty() {
        // Arrange
        Long teamId = 1L;
        Long userId = 1L;

        when(teamRepository.existsById(teamId)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(new TeamMember(teamId, userId, Role.OWNER)));
        when(teamMemberRepository.findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE))
                .thenReturn(Arrays.asList());

        // Act
        List<TeamMemberResponse> result = teamService.getTeamMembers(teamId, userId);

        // Assert
        assertNotNull(result);
        assertEquals(0, result.size());
    }

    // ==================== 参数校验 ====================

    @Test
    @DisplayName("参数校验 - teamId为null")
    void testGetTeamMembersWithNullTeamId() {
        // Act & Assert
        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> teamService.getTeamMembers(null, 1L));
        assertEquals("团队ID不合法", exception.getMessage());

        // Verify - 不应该调用Repository
        verify(teamRepository, never()).existsById(anyLong());
    }

    @Test
    @DisplayName("参数校验 - teamId为0")
    void testGetTeamMembersWithZeroTeamId() {
        // Act & Assert
        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> teamService.getTeamMembers(0L, 1L));
        assertEquals("团队ID不合法", exception.getMessage());
    }

    @Test
    @DisplayName("参数校验 - teamId为负数")
    void testGetTeamMembersWithNegativeTeamId() {
        // Act & Assert
        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> teamService.getTeamMembers(-1L, 1L));
        assertEquals("团队ID不合法", exception.getMessage());
    }

    @Test
    @DisplayName("参数校验 - userId为null")
    void testGetTeamMembersWithNullUserId() {
        // Act & Assert
        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> teamService.getTeamMembers(1L, null));
        assertEquals("用户ID不合法", exception.getMessage());
    }

    @Test
    @DisplayName("参数校验 - userId为0")
    void testGetTeamMembersWithZeroUserId() {
        // Act & Assert
        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> teamService.getTeamMembers(1L, 0L));
        assertEquals("用户ID不合法", exception.getMessage());
    }

    @Test
    @DisplayName("参数校验 - userId为负数")
    void testGetTeamMembersWithNegativeUserId() {
        // Act & Assert
        BadRequestException exception = assertThrows(BadRequestException.class,
                () -> teamService.getTeamMembers(1L, -1L));
        assertEquals("用户ID不合法", exception.getMessage());
    }

    // ==================== 业务规则校验 ====================

    @Test
    @DisplayName("业务规则 - 团队不存在")
    void testGetTeamMembersTeamNotFound() {
        // Arrange
        when(teamRepository.existsById(1L)).thenReturn(false);

        // Act & Assert
        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> teamService.getTeamMembers(1L, 1L));
        assertEquals("团队不存在", exception.getMessage());

        // Verify
        verify(teamRepository).existsById(1L);
        verify(teamMemberRepository, never()).findByTeamIdAndUserIdAndStatus(anyLong(), anyLong(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("业务规则 - 用户不是团队成员")
    void testGetTeamMembersUserNotMember() {
        // Arrange
        when(teamRepository.existsById(1L)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(1L, 1L, MemberStatus.ACTIVE))
                .thenReturn(Optional.empty());

        // Act & Assert
        ForbiddenException exception = assertThrows(ForbiddenException.class,
                () -> teamService.getTeamMembers(1L, 1L));
        assertEquals("您不是该团队的有效成员", exception.getMessage());

        // Verify
        verify(teamRepository).existsById(1L);
        verify(teamMemberRepository).findByTeamIdAndUserIdAndStatus(1L, 1L, MemberStatus.ACTIVE);
        verify(teamMemberRepository, never()).findByTeamIdAndStatus(anyLong(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    @DisplayName("业务规则 - 成员用户信息不存在（异常情况）")
    void testGetTeamMembersUserNotFoundInUserRepository() {
        // Arrange
        Long teamId = 1L;
        Long userId = 1L;

        when(teamRepository.existsById(teamId)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(new TeamMember(teamId, userId, Role.OWNER)));

        TeamMember member = new TeamMember(teamId, 2L, Role.MEMBER);
        when(teamMemberRepository.findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE))
                .thenReturn(Arrays.asList(member));

        // 成员用户信息不存在
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        // Act & Assert
        NotFoundException exception = assertThrows(NotFoundException.class,
                () -> teamService.getTeamMembers(teamId, userId));
        assertEquals("成员用户不存在", exception.getMessage());
    }

    // ==================== 权限检查 - 不同角色 ====================

    @Test
    @DisplayName("权限检查 - Owner可以查询团队成员")
    void testGetTeamMembersWithOwnerRole() {
        // Arrange
        Long teamId = 1L;
        Long userId = 1L;

        when(teamRepository.existsById(teamId)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(new TeamMember(teamId, userId, Role.OWNER)));
        when(teamMemberRepository.findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE))
                .thenReturn(Arrays.asList());

        // Act
        List<TeamMemberResponse> result = teamService.getTeamMembers(teamId, userId);

        // Assert
        assertNotNull(result);
        assertEquals(0, result.size());
        verify(teamMemberRepository).findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE);
    }

    @Test
    @DisplayName("权限检查 - Admin可以查询团队成员")
    void testGetTeamMembersWithAdminRole() {
        // Arrange
        Long teamId = 1L;
        Long userId = 2L;

        when(teamRepository.existsById(teamId)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(new TeamMember(teamId, userId, Role.ADMIN)));
        when(teamMemberRepository.findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE))
                .thenReturn(Arrays.asList());

        // Act
        List<TeamMemberResponse> result = teamService.getTeamMembers(teamId, userId);

        // Assert
        assertNotNull(result);
        assertEquals(0, result.size());
        verify(teamMemberRepository).findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE);
    }

    @Test
    @DisplayName("权限检查 - Member也可以查询团队成员")
    void testGetTeamMembersWithMemberRole() {
        // Arrange
        Long teamId = 1L;
        Long userId = 3L;

        when(teamRepository.existsById(teamId)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(new TeamMember(teamId, userId, Role.MEMBER)));
        when(teamMemberRepository.findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE))
                .thenReturn(Arrays.asList());

        // Act
        List<TeamMemberResponse> result = teamService.getTeamMembers(teamId, userId);

        // Assert
        assertNotNull(result);
        assertEquals(0, result.size());
        verify(teamMemberRepository).findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE);
    }

    // ==================== 边界值和特殊情况 ====================

    @Test
    @DisplayName("边界值 - 只有一个成员")
    void testGetTeamMembersWithSingleMember() {
        // Arrange
        Long teamId = 1L;
        Long userId = 1L;

        when(teamRepository.existsById(teamId)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(new TeamMember(teamId, userId, Role.OWNER)));

        TeamMember member = new TeamMember(teamId, 1L, Role.OWNER);
        when(teamMemberRepository.findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE))
                .thenReturn(Arrays.asList(member));

        User user = new User();
        user.setId(1L);
        user.setUsername("owner1");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        // Act
        List<TeamMemberResponse> result = teamService.getTeamMembers(teamId, userId);

        // Assert
        assertEquals(1, result.size());
        assertEquals("owner1", result.get(0).getUsername());
    }

    @Test
    @DisplayName("边界值 - 大量成员（10个）")
    void testGetTeamMembersWithManyMembers() {
        // Arrange
        Long teamId = 1L;
        Long userId = 1L;

        when(teamRepository.existsById(teamId)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(new TeamMember(teamId, userId, Role.OWNER)));

        // 创建10个成员
        List<TeamMember> members = new java.util.ArrayList<>();
        for (long i = 1L; i <= 10L; i++) {
            members.add(new TeamMember(teamId, i, i == 1L ? Role.OWNER : Role.MEMBER));
        }
        when(teamMemberRepository.findByTeamIdAndStatus(teamId, MemberStatus.ACTIVE)).thenReturn(members);

        // Mock 所有成员的用户信息
        for (long i = 1L; i <= 10L; i++) {
            User user = new User();
            user.setId(i);
            user.setUsername("user" + i);
            when(userRepository.findById(i)).thenReturn(Optional.of(user));
        }

        // Act
        List<TeamMemberResponse> result = teamService.getTeamMembers(teamId, userId);

        // Assert
        assertEquals(10, result.size());
        assertEquals("user1", result.get(0).getUsername());
        assertEquals("user10", result.get(9).getUsername());
    }
}
