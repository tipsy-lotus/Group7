package com.backend.service;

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
import static org.mockito.ArgumentMatchers.argThat;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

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
import com.backend.service.impl.TeamServiceImpl;
import com.backend.util.PermissionChecker;

/**
 * 团队生命周期管理服务单元测试
 * 
 * 测试重点：
 * 1. 成员离开/被移除后权限立即失效
 * 2. 未完成任务自动设置为未分配状态
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("团队生命周期管理服务测试")
class TeamServiceLifecycleTest {

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private TeamMemberRepository teamMemberRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private PermissionChecker permissionChecker;

    @InjectMocks
    private TeamServiceImpl teamService;

    private static final Long TEAM_ID = 1L;
    private static final Long OWNER_ID = 1L;
    private static final Long ADMIN_ID = 2L;
    private static final Long MEMBER_ID = 3L;

    @BeforeEach
    void setUp() {
        // 初始化测试数据
    }

    // ============ 成员主动离开团队测试 ============

    @Test
    @DisplayName("✅ 成员主动离开团队 - 正常场景")
    void testLeaveTeam_Success() {
        // Arrange
        TeamMember member = createTeamMember(TEAM_ID, MEMBER_ID, Role.MEMBER, MemberStatus.ACTIVE);

        when(teamRepository.existsByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE))
                .thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, MEMBER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(member));
        when(taskRepository.unassignUnfinishedTasks(TEAM_ID, MEMBER_ID))
                .thenReturn(3);

        // Act
        teamService.leaveTeam(TEAM_ID, MEMBER_ID);

        // Assert
        assertEquals(MemberStatus.LEFT, member.getStatus());
        assertNotNull(member.getLeftAt());
        verify(teamMemberRepository, times(1))
                .save(argThat(m -> m.getStatus() == MemberStatus.LEFT && m.getLeftAt() != null));
        verify(taskRepository, times(1)).unassignUnfinishedTasks(TEAM_ID, MEMBER_ID);
    }

    @Test
    @DisplayName("❌ Owner 不允许直接离开团队")
    void testLeaveTeam_OwnerCannotLeave() {
        // Arrange
        TeamMember owner = createTeamMember(TEAM_ID, OWNER_ID, Role.OWNER, MemberStatus.ACTIVE);

        when(teamRepository.existsByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE))
                .thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, OWNER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(owner));

        // Act & Assert
        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> teamService.leaveTeam(TEAM_ID, OWNER_ID));

        assertEquals("Owner不能直接离开团队，请先解散团队", exception.getMessage());
        verify(teamMemberRepository, never()).save(any());
    }

    @Test
    @DisplayName("❌ 非有效成员不能离开团队")
    void testLeaveTeam_NotActiveMember() {
        // Arrange
        when(teamRepository.existsByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE))
                .thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, MEMBER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.empty());

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> teamService.leaveTeam(TEAM_ID, MEMBER_ID));

        assertEquals("您不是该团队的有效成员", exception.getMessage());
        verify(taskRepository, never()).unassignUnfinishedTasks(anyLong(), anyLong());
    }

    @Test
    @DisplayName("❌ 团队不存在时不能离开")
    void testLeaveTeam_TeamNotFound() {
        // Arrange
        when(teamRepository.existsByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE))
                .thenReturn(false);

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> teamService.leaveTeam(TEAM_ID, MEMBER_ID));

        assertEquals("团队不存在或已被解散", exception.getMessage());
    }

    // ============ Owner 移除成员测试 ============

    @Test
    @DisplayName("✅ Owner 移除普通成员 - 正常场景")
    void testDeleteMember_Success() {
        // Arrange
        Team team = createTeam(TEAM_ID, OWNER_ID);
        TeamMember owner = createTeamMember(TEAM_ID, OWNER_ID, Role.OWNER, MemberStatus.ACTIVE);
        TeamMember targetMember = createTeamMember(TEAM_ID, MEMBER_ID, Role.MEMBER, MemberStatus.ACTIVE);

        when(teamRepository.existsByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, OWNER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(owner));
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, MEMBER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(targetMember));
        when(taskRepository.unassignUnfinishedTasks(TEAM_ID, MEMBER_ID))
                .thenReturn(2);

        // Act
        teamService.deleteMember(TEAM_ID, OWNER_ID, MEMBER_ID);

        // Assert
        assertEquals(MemberStatus.REMOVED, targetMember.getStatus());
        assertNotNull(targetMember.getLeftAt());
        verify(teamMemberRepository, times(1))
                .save(argThat(m -> m.getStatus() == MemberStatus.REMOVED && m.getLeftAt() != null));
        verify(taskRepository, times(1)).unassignUnfinishedTasks(TEAM_ID, MEMBER_ID);
    }

    @Test
    @DisplayName("❌ 普通成员不能移除成员")
    void testDeleteMember_NotAdminOrOwner() {
        // Arrange
        Team team = createTeam(TEAM_ID, OWNER_ID);
        TeamMember member = createTeamMember(TEAM_ID, ADMIN_ID, Role.MEMBER, MemberStatus.ACTIVE);

        when(teamRepository.existsByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, ADMIN_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(member));
        doThrow(new ForbiddenException("权限不足，需要Admin或Owner权限"))
                .when(permissionChecker).checkActiveTeamAdminOrOwner(TEAM_ID, ADMIN_ID);

        // Act & Assert
        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> teamService.deleteMember(TEAM_ID, ADMIN_ID, MEMBER_ID));

        assertEquals("权限不足，需要Admin或Owner权限", exception.getMessage());
        verify(taskRepository, never()).unassignUnfinishedTasks(anyLong(), anyLong());
    }

    @Test
    @DisplayName("❌ 不能移除 Owner")
    void testDeleteMember_CannotRemoveOwner() {
        // Arrange
        Team team = createTeam(TEAM_ID, OWNER_ID);
        TeamMember owner = createTeamMember(TEAM_ID, OWNER_ID, Role.OWNER, MemberStatus.ACTIVE);
        TeamMember targetOwner = createTeamMember(TEAM_ID, 999L, Role.OWNER, MemberStatus.ACTIVE);

        when(teamRepository.existsByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, OWNER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(owner));
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, 999L, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(targetOwner));

        // Act & Assert
        BadRequestException exception = assertThrows(
                BadRequestException.class,
                () -> teamService.deleteMember(TEAM_ID, OWNER_ID, 999L));

        assertEquals("不能移除团队Owner", exception.getMessage());
    }

    // ============ Owner 解散团队测试 ============

    @Test
    @DisplayName("✅ Owner 解散团队 - 正常场景")
    void testDissolveTeam_Success() {
        // Arrange
        Team team = createTeam(TEAM_ID, OWNER_ID);

        when(teamRepository.findByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE))
                .thenReturn(Optional.of(team));

        // Act
        teamService.dissolveTeam(TEAM_ID, OWNER_ID);

        // Assert
        assertEquals(Team.TeamStatus.DISBANDED, team.getStatus());
        assertNotNull(team.getDisbandedAt());
        verify(teamRepository, times(1))
                .save(argThat(t -> t.getStatus() == Team.TeamStatus.DISBANDED && t.getDisbandedAt() != null));
    }

    @Test
    @DisplayName("❌ 非 Owner 不能解散团队")
    void testDissolveTeam_NotOwner() {
        // Arrange
        Team team = createTeam(TEAM_ID, OWNER_ID);
        // 但尝试用其他用户解散

        when(teamRepository.findByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE))
                .thenReturn(Optional.of(team));

        // Act & Assert
        ForbiddenException exception = assertThrows(
                ForbiddenException.class,
                () -> teamService.dissolveTeam(TEAM_ID, ADMIN_ID));

        assertEquals("只有团队Owner可以解散团队", exception.getMessage());
        verify(teamRepository, never()).save(any());
    }

    @Test
    @DisplayName("❌ 已解散的团队不能重复解散")
    void testDissolveTeam_AlreadyDisbanded() {
        // Arrange
        when(teamRepository.findByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE))
                .thenReturn(Optional.empty());

        // Act & Assert
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> teamService.dissolveTeam(TEAM_ID, OWNER_ID));

        assertEquals("团队不存在或已被解散", exception.getMessage());
        verify(teamRepository, never()).save(any());
    }

    // ============ 关键业务规则测试：权限失效和任务处理 ============

    @Test
    @DisplayName("🔑 业务规则1：成员离开后权限立即失效")
    void testBusinessRule_MemberPermissionInvalidAfterLeaving() {
        // 验证离开成员的状态被标记为 LEFT
        TeamMember member = createTeamMember(TEAM_ID, MEMBER_ID, Role.MEMBER, MemberStatus.ACTIVE);

        when(teamRepository.existsByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE))
                .thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, MEMBER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(member));
        when(taskRepository.unassignUnfinishedTasks(TEAM_ID, MEMBER_ID))
                .thenReturn(0);

        // Act - 成员离开
        teamService.leaveTeam(TEAM_ID, MEMBER_ID);

        // Assert - 成员状态应该是 LEFT
        assertEquals(MemberStatus.LEFT, member.getStatus());

        // 验证：后续对该成员的查询会返回 empty（权限检查失效）
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, MEMBER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.empty());

        // 如果再次尝试访问，应该被拒绝
        NotFoundException exception = assertThrows(
                NotFoundException.class,
                () -> teamService.leaveTeam(TEAM_ID, MEMBER_ID));
        assertEquals("您不是该团队的有效成员", exception.getMessage());
    }

    @Test
    @DisplayName("🔑 业务规则2：移除/离开成员的未完成任务自动设置为未分配")
    void testBusinessRule_UnassignUnfinishedTasksWhenMemberRemoved() {
        // Arrange
        Team team = createTeam(TEAM_ID, OWNER_ID);
        TeamMember owner = createTeamMember(TEAM_ID, OWNER_ID, Role.OWNER, MemberStatus.ACTIVE);
        TeamMember member = createTeamMember(TEAM_ID, MEMBER_ID, Role.MEMBER, MemberStatus.ACTIVE);

        when(teamRepository.existsByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE)).thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, OWNER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(owner));
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, MEMBER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(member));

        // 重要：验证调用了清理方法，并返回了被清理的任务数
        int tasksUnassigned = 5;
        when(taskRepository.unassignUnfinishedTasks(TEAM_ID, MEMBER_ID))
                .thenReturn(tasksUnassigned);

        // Act - Owner 移除成员
        teamService.deleteMember(TEAM_ID, OWNER_ID, MEMBER_ID);

        // Assert - 应该调用了清理方法
        verify(taskRepository, times(1)).unassignUnfinishedTasks(TEAM_ID, MEMBER_ID);

        // 验证成员状态被标记为 REMOVED
        assertEquals(MemberStatus.REMOVED, member.getStatus());
    }

    @Test
    @DisplayName("🔑 业务规则2扩展：离开成员的未完成任务被清理")
    void testBusinessRule_UnassignTasksWhenMemberLeaves() {
        // Arrange - 验证同样的清理逻辑适用于主动离开
        TeamMember member = createTeamMember(TEAM_ID, MEMBER_ID, Role.ADMIN, MemberStatus.ACTIVE);

        when(teamRepository.existsByIdAndStatus(TEAM_ID, Team.TeamStatus.ACTIVE))
                .thenReturn(true);
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(TEAM_ID, MEMBER_ID, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(member));

        // 验证任务被清理的情况
        int tasksUnassigned = 3;
        when(taskRepository.unassignUnfinishedTasks(TEAM_ID, MEMBER_ID))
                .thenReturn(tasksUnassigned);

        // Act - 成员主动离开
        teamService.leaveTeam(TEAM_ID, MEMBER_ID);

        // Assert
        verify(taskRepository, times(1)).unassignUnfinishedTasks(TEAM_ID, MEMBER_ID);
        assertEquals(MemberStatus.LEFT, member.getStatus());
    }

    // ============ 辅助方法 ============

    private Team createTeam(Long id, Long ownerId) {
        Team team = new Team();
        team.setId(id);
        team.setName("Test Team");
        team.setOwnerId(ownerId);
        team.setStatus(Team.TeamStatus.ACTIVE);
        team.setCreatedAt(LocalDateTime.now());
        team.setUpdatedAt(LocalDateTime.now());
        return team;
    }

    private TeamMember createTeamMember(Long teamId, Long userId, Role role, MemberStatus status) {
        TeamMember member = new TeamMember();
        member.setTeamId(teamId);
        member.setUserId(userId);
        member.setRole(role);
        member.setStatus(status);
        member.setCreatedAt(LocalDateTime.now());
        member.setUpdatedAt(LocalDateTime.now());
        return member;
    }
}
