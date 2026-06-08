package com.backend.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.backend.dto.DeletedTaskLogResponse;
import com.backend.dto.TaskLogResponse;
import com.backend.entity.Task;
import com.backend.entity.Task.TaskStatus;
import com.backend.entity.TaskLog;
import com.backend.entity.TaskLog.OperationType;
import com.backend.entity.TaskLog.ScopeType;
import com.backend.entity.TaskLog.TargetType;
import com.backend.entity.Team;
import com.backend.entity.Team.TeamStatus;
import com.backend.entity.TeamMember;
import com.backend.entity.TeamMember.MemberStatus;
import com.backend.entity.TeamMember.Role;
import com.backend.exception.ConflictException;
import com.backend.exception.ForbiddenException;
import com.backend.repository.TaskLogRepository;
import com.backend.repository.TaskRepository;
import com.backend.repository.TeamMemberRepository;
import com.backend.repository.TeamRepository;

@ExtendWith(MockitoExtension.class)
class TaskLogQueryServiceImplTest {

    @Mock
    private TaskLogRepository taskLogRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private TeamMemberRepository teamMemberRepository;

    @InjectMocks
    private TaskLogQueryServiceImpl taskLogQueryService;

    private Task personalTask;
    private Task teamTask;

    @BeforeEach
    void setUp() {
        personalTask = task(1L, 10L, null, "Personal Task");
        teamTask = task(2L, 20L, 100L, "Team Task");
    }

    @Test
    @DisplayName("个人任务拥有者可以查看任务日志")
    void getTaskLogs_PersonalTaskOwner_ShouldReturnLogs() {
        TaskLog log = taskLog(1L, 1L, "Personal Task", 10L,
                OperationType.STATUS_UPDATED, TargetType.TASK_STATUS, ScopeType.PERSONAL, null,
                LocalDateTime.now());

        when(taskRepository.findById(1L)).thenReturn(Optional.of(personalTask));
        when(taskLogRepository.findByTaskIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(log));

        List<TaskLogResponse> responses = taskLogQueryService.getTaskLogs(10L, 1L);

        assertEquals(1, responses.size());
        assertEquals(1L, responses.get(0).getTaskId());
        assertEquals(OperationType.STATUS_UPDATED, responses.get(0).getOperationType());
        assertEquals(ScopeType.PERSONAL, responses.get(0).getScopeType());
    }

    @Test
    @DisplayName("非拥有者不能查看个人任务日志")
    void getTaskLogs_NotPersonalTaskOwner_ShouldThrowForbidden() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(personalTask));

        assertThrows(ForbiddenException.class, () -> taskLogQueryService.getTaskLogs(99L, 1L));

        verify(taskLogRepository, never()).findByTaskIdOrderByCreatedAtDesc(1L);
    }

    @Test
    @DisplayName("团队有效成员可以查看团队任务日志")
    void getTaskLogs_ActiveTeamMember_ShouldReturnLogs() {
        Team team = activeTeam(100L);
        TeamMember member = teamMember(100L, 20L);
        TaskLog log = taskLog(2L, 2L, "Team Task", 20L,
                OperationType.BASIC_INFO_UPDATED, TargetType.TEAM_TASK, ScopeType.TEAM, 100L,
                LocalDateTime.now());

        when(taskRepository.findById(2L)).thenReturn(Optional.of(teamTask));
        when(teamRepository.findById(100L)).thenReturn(Optional.of(team));
        when(teamMemberRepository.findByTeamIdAndUserIdAndStatus(100L, 20L, MemberStatus.ACTIVE))
                .thenReturn(Optional.of(member));
        when(taskLogRepository.findByTaskIdOrderByCreatedAtDesc(2L)).thenReturn(List.of(log));

        List<TaskLogResponse> responses = taskLogQueryService.getTaskLogs(20L, 2L);

        assertEquals(1, responses.size());
        assertEquals(100L, responses.get(0).getTeamId());
        assertEquals(ScopeType.TEAM, responses.get(0).getScopeType());
    }

    @Test
    @DisplayName("查看已删除个人任务历史日志时任务不能仍然存在")
    void getDeletedTaskLogs_TaskStillExists_ShouldThrowConflict() {
        when(taskRepository.existsById(1L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> taskLogQueryService.getDeletedTaskLogs(10L, 1L));

        verify(taskLogRepository, never()).findByTaskIdOrderByCreatedAtDesc(1L);
    }

    @Test
    @DisplayName("个人任务删除操作者可以查看已删除任务完整日志")
    void getDeletedTaskLogs_PersonalTaskActor_ShouldReturnHistoryLogs() {
        TaskLog deletedLog = taskLog(3L, 1L, "Deleted Personal Task", 10L,
                OperationType.TASK_DELETED, TargetType.PERSONAL_TASK, ScopeType.PERSONAL, null,
                LocalDateTime.now());

        when(taskRepository.existsById(1L)).thenReturn(false);
        when(taskLogRepository.findByTaskIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(deletedLog));

        List<TaskLogResponse> responses = taskLogQueryService.getDeletedTaskLogs(10L, 1L);

        assertEquals(1, responses.size());
        assertEquals(OperationType.TASK_DELETED, responses.get(0).getOperationType());
        assertEquals("Deleted Personal Task", responses.get(0).getChangeSummary());
    }

    @Test
    @DisplayName("查询可见删除记录时包含个人删除记录和当前团队删除记录")
    void listDeletedTaskLogs_ShouldReturnPersonalAndActiveTeamDeletedLogs() {
        LocalDateTime older = LocalDateTime.now().minusMinutes(10);
        LocalDateTime newer = LocalDateTime.now();
        TaskLog personalDeletedLog = taskLog(4L, 1L, "Deleted Personal Task", 10L,
                OperationType.TASK_DELETED, TargetType.PERSONAL_TASK, ScopeType.PERSONAL, null, older);
        TaskLog teamDeletedLog = taskLog(5L, 2L, "Deleted Team Task", 20L,
                OperationType.TASK_DELETED, TargetType.TEAM_TASK, ScopeType.TEAM, 100L, newer);

        when(taskLogRepository.findByOperationTypeAndActorUserIdAndScopeTypeOrderByCreatedAtDesc(
                OperationType.TASK_DELETED, 10L, ScopeType.PERSONAL))
                .thenReturn(List.of(personalDeletedLog));
        when(teamMemberRepository.findByUserIdAndStatus(10L, MemberStatus.ACTIVE))
                .thenReturn(List.of(teamMember(100L, 10L)));
        when(teamRepository.findById(100L)).thenReturn(Optional.of(activeTeam(100L)));
        when(taskLogRepository.findByOperationTypeAndTeamIdInOrderByCreatedAtDesc(
                OperationType.TASK_DELETED, List.of(100L)))
                .thenReturn(List.of(teamDeletedLog));

        List<DeletedTaskLogResponse> responses = taskLogQueryService.listDeletedTaskLogs(10L, null);

        assertEquals(2, responses.size());
        assertEquals(2L, responses.get(0).getTaskId());
        assertEquals(1L, responses.get(1).getTaskId());
    }

    private Task task(Long id, Long userId, Long teamId, String title) {
        Task task = new Task();
        task.setId(id);
        task.setUserId(userId);
        task.setTeamId(teamId);
        task.setTitle(title);
        task.setStatus(TaskStatus.TODO);
        return task;
    }

    private Team activeTeam(Long teamId) {
        Team team = new Team();
        team.setId(teamId);
        team.setName("Test Team");
        team.setOwnerId(10L);
        team.setStatus(TeamStatus.ACTIVE);
        return team;
    }

    private TeamMember teamMember(Long teamId, Long userId) {
        TeamMember member = new TeamMember();
        member.setTeamId(teamId);
        member.setUserId(userId);
        member.setRole(Role.MEMBER);
        member.setStatus(MemberStatus.ACTIVE);
        return member;
    }

    private TaskLog taskLog(
            Long id,
            Long taskId,
            String taskTitle,
            Long actorUserId,
            OperationType operationType,
            TargetType targetType,
            ScopeType scopeType,
            Long teamId,
            LocalDateTime createdAt) {
        TaskLog log = new TaskLog(
                taskId,
                taskTitle,
                actorUserId,
                "tester",
                operationType,
                targetType,
                scopeType,
                teamId,
                null,
                null,
                null,
                taskTitle);
        log.setId(id);
        log.setCreatedAt(createdAt);
        return log;
    }
}
