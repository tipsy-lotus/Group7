package com.backend.service.impl;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.backend.entity.Team;
import com.backend.entity.TeamMember;
import com.backend.entity.TeamMember.MemberStatus;
import com.backend.entity.TeamMember.Role;
import com.backend.exception.BadRequestException;
import com.backend.exception.ForbiddenException;
import com.backend.exception.NotFoundException;
import com.backend.repository.TaskRepository;
import com.backend.repository.TeamMemberRepository;
import com.backend.repository.TeamRepository;
import com.backend.repository.UserRepository;
import com.backend.util.PermissionChecker;

/**
 * TeamServiceImpl - deleteMember 方法单元测试
 * 
 * 测试场景：
 * 1. 正常移除成员 ✓
 * 2. 参数校验（团队ID、操作者ID、成员ID）✓
 * 3. 团队不存在检查 ✓
 * 4. 操作者不是Owner检查 ✓
 * 5. 成员不存在检查 ✓
 * 6. 不能移除Owner ✓
 * 7. 不能移除自己 ✓
 * 8. 验证成员状态设为REMOVED ✓
 * 9. 验证leftAt字段被设置 ✓
 * 10. 验证调用unassignUnfinishedTasks清理任务 ✓
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TeamServiceImpl - deleteMember (Member Removal) 单元测试")
class TeamServiceImplDeleteMemberTest {

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private TeamMemberRepository teamMemberRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private PermissionChecker permissionChecker;

    @InjectMocks
    private TeamServiceImpl teamService;

    private Team testTeam;
    private TeamMember ownerMember;
    private TeamMember activeMember;

    @BeforeEach
    void setUp() {
        testTeam = new Team("Test Team", 1L);
        testTeam.setId(1L);

        ownerMember = new TeamMember(1L, 1L, Role.OWNER);
        ownerMember.setId(1L);
        ownerMember.setStatus(MemberStatus.ACTIVE);

        activeMember = new TeamMember(1L, 2L, Role.MEMBER);
        activeMember.setId(2L);
        activeMember.setStatus(MemberStatus.ACTIVE);
    }

    // ==================== 正常流程测试 ====================

    @Test
    @DisplayName("移除成员 - 正常流程（Owner移除Member）")
    void testDeleteMemberSuccess() {
        // Arrange
        Long teamId = 1L;
        Long operatorId = 1L; // Owner
        Long memberId = 2L; // Member to remove

        when(teamRepository.existsById(teamId)).thenReturn(true);
        when(permissionChecker.checkTeamOwner(teamId, operatorId)).thenReturn(null);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, memberId, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(activeMember));
        when(taskRepository.unassignUnfinishedTasks(teamId, memberId)).thenReturn(2);

        // Act
        teamService.deleteMember(teamId, operatorId, memberId);

        // Assert
        // 验证状态被设为REMOVED
        assertEquals(MemberStatus.REMOVED, activeMember.getStatus(), "成员状态应被设为REMOVED");

        // 验证leftAt被设置
        assertNotNull(activeMember.getLeftAt(), "leftAt应被设置");

        // 验证save被调用
        verify(teamMemberRepository).save(activeMember);

        // 验证清理任务
        verify(taskRepository).unassignUnfinishedTasks(teamId, memberId);
    }

    @Test
    @DisplayName("移除成员 - 正常流程（Owner移除Admin）")
    void testDeleteAdminSuccess() {
        // Arrange
        Long teamId = 1L;
        Long operatorId = 1L; // Owner
        Long memberId = 3L; // Admin to remove

        TeamMember adminMember = new TeamMember(1L, 3L, Role.ADMIN);
        adminMember.setId(3L);
        adminMember.setStatus(MemberStatus.ACTIVE);

        when(teamRepository.existsById(teamId)).thenReturn(true);
        when(permissionChecker.checkTeamOwner(teamId, operatorId)).thenReturn(null);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, memberId, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(adminMember));
        when(taskRepository.unassignUnfinishedTasks(teamId, memberId)).thenReturn(1);

        // Act
        teamService.deleteMember(teamId, operatorId, memberId);

        // Assert
        assertEquals(MemberStatus.REMOVED, adminMember.getStatus(), "Admin状态应被设为REMOVED");
        verify(teamMemberRepository).save(adminMember);
        verify(taskRepository).unassignUnfinishedTasks(teamId, memberId);
    }

    // ==================== 参数校验测试 ====================

    @Test
    @DisplayName("移除成员 - 团队ID不合法")
    void testDeleteMemberInvalidTeamId() {
        // Assert
        assertThrows(BadRequestException.class, () -> {
            teamService.deleteMember(-1L, 1L, 2L);
        }, "团队ID不合法时应抛出BadRequestException");
    }

    @Test
    @DisplayName("移除成员 - 操作者ID不合法")
    void testDeleteMemberInvalidOperatorId() {
        // Assert
        assertThrows(BadRequestException.class, () -> {
            teamService.deleteMember(1L, 0L, 2L);
        }, "操作者ID不合法时应抛出BadRequestException");
    }

    @Test
    @DisplayName("移除成员 - 成员ID不合法")
    void testDeleteMemberInvalidMemberId() {
        // Assert
        assertThrows(BadRequestException.class, () -> {
            teamService.deleteMember(1L, 1L, -1L);
        }, "成员ID不合法时应抛出BadRequestException");
    }

    // ==================== 权限校验测试 ====================

    @Test
    @DisplayName("移除成员 - 团队不存在")
    void testDeleteMemberTeamNotFound() {
        // Arrange
        when(teamRepository.existsById(1L)).thenReturn(false);

        // Assert
        assertThrows(NotFoundException.class, () -> {
            teamService.deleteMember(1L, 1L, 2L);
        }, "团队不存在时应抛出NotFoundException");
    }

    @Test
    @DisplayName("移除成员 - 操作者不是Owner")
    void testDeleteMemberOperatorNotOwner() {
        // Arrange
        when(teamRepository.existsById(1L)).thenReturn(true);
        when(permissionChecker.checkTeamOwner(1L, 2L))
                .thenThrow(new ForbiddenException("只有团队Owner可以执行此操作"));

        // Assert
        assertThrows(ForbiddenException.class, () -> {
            teamService.deleteMember(1L, 2L, 3L);
        }, "操作者不是Owner时应抛出ForbiddenException");
    }

    @Test
    @DisplayName("移除成员 - 成员不存在或状态不是ACTIVE")
    void testDeleteMemberNotFound() {
        // Arrange
        when(teamRepository.existsById(1L)).thenReturn(true);
        when(permissionChecker.checkTeamOwner(1L, 1L)).thenReturn(null);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(1L, 2L, MemberStatus.ACTIVE))
                .thenReturn(Optional.empty());

        // Assert
        assertThrows(NotFoundException.class, () -> {
            teamService.deleteMember(1L, 1L, 2L);
        }, "成员不存在或不是ACTIVE状态时应抛出NotFoundException");
    }

    // ==================== 业务逻辑校验测试 ====================

    @Test
    @DisplayName("移除成员 - 不能移除Owner")
    void testDeleteMemberCannotRemoveOwner() {
        // Arrange
        when(teamRepository.existsById(1L)).thenReturn(true);
        when(permissionChecker.checkTeamOwner(1L, 1L)).thenReturn(null);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(1L, 1L, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(ownerMember));

        // Assert
        assertThrows(BadRequestException.class, () -> {
            teamService.deleteMember(1L, 1L, 1L);
        }, "不能移除Owner");
    }

    @Test
    @DisplayName("移除成员 - 不能移除自己")
    void testDeleteMemberCannotRemoveSelf() {
        // Arrange
        TeamMember operatorAsMember = new TeamMember(1L, 1L, Role.ADMIN);
        operatorAsMember.setId(3L);
        operatorAsMember.setStatus(MemberStatus.ACTIVE);

        when(teamRepository.existsById(1L)).thenReturn(true);
        when(permissionChecker.checkTeamOwner(1L, 1L)).thenReturn(null);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(1L, 1L, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(operatorAsMember));

        // Assert
        assertThrows(BadRequestException.class, () -> {
            teamService.deleteMember(1L, 1L, 1L);
        }, "不能移除自己");
    }

    // ==================== 任务清理验证 ====================

    @Test
    @DisplayName("移除成员 - 验证清理0个未完成任务")
    void testDeleteMemberCleanupZeroTasks() {
        // Arrange
        when(teamRepository.existsById(1L)).thenReturn(true);
        when(permissionChecker.checkTeamOwner(1L, 1L)).thenReturn(null);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(1L, 2L, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(activeMember));
        when(taskRepository.unassignUnfinishedTasks(1L, 2L)).thenReturn(0);

        // Act
        teamService.deleteMember(1L, 1L, 2L);

        // Assert
        verify(taskRepository).unassignUnfinishedTasks(1L, 2L);
        assertEquals(MemberStatus.REMOVED, activeMember.getStatus());
    }

    @Test
    @DisplayName("移除成员 - 验证清理多个未完成任务")
    void testDeleteMemberCleanupMultipleTasks() {
        // Arrange
        when(teamRepository.existsById(1L)).thenReturn(true);
        when(permissionChecker.checkTeamOwner(1L, 1L)).thenReturn(null);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(1L, 2L, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(activeMember));
        when(taskRepository.unassignUnfinishedTasks(1L, 2L)).thenReturn(5);

        // Act
        teamService.deleteMember(1L, 1L, 2L);

        // Assert
        verify(taskRepository).unassignUnfinishedTasks(1L, 2L);
        assertEquals(MemberStatus.REMOVED, activeMember.getStatus());
    }
}
