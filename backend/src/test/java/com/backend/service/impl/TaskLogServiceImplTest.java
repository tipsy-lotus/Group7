package com.backend.service.impl;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.backend.entity.Task;
import com.backend.entity.Task.TaskStatus;
import com.backend.entity.TaskLog;
import com.backend.entity.TaskLog.OperationType;
import com.backend.entity.TaskLog.ScopeType;
import com.backend.entity.TaskLog.TargetType;
import com.backend.entity.User;
import com.backend.repository.TaskLogRepository;
import com.backend.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class TaskLogServiceImplTest {

    @Mock
    private TaskLogRepository taskLogRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TaskLogServiceImpl taskLogService;

    private Task personalTask;
    private Task teamTask;
    private User actor;

    @BeforeEach
    void setUp() {
        personalTask = task(1L, 10L, null, "Personal Task");
        teamTask = task(2L, 10L, 100L, "Team Task");

        actor = new User();
        actor.setId(10L);
        actor.setUsername("alice");
    }

    @Test
    @DisplayName("记录个人任务创建日志")
    void recordTaskCreated_PersonalTask_ShouldSaveCreatedLog() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(actor));

        taskLogService.recordTaskCreated(10L, personalTask);

        TaskLog log = savedLog();
        assertEquals(1L, log.getTaskId());
        assertEquals("Personal Task", log.getTaskTitleSnapshot());
        assertEquals(10L, log.getActorUserId());
        assertEquals("alice", log.getActorUsernameSnapshot());
        assertEquals(OperationType.TASK_CREATED, log.getOperationType());
        assertEquals(TargetType.PERSONAL_TASK, log.getTargetType());
        assertEquals(ScopeType.PERSONAL, log.getScopeType());
        assertNull(log.getTeamId());
        assertEquals("Personal Task", log.getNewValue());
    }

    @Test
    @DisplayName("记录任务状态修改日志")
    void recordStatusUpdated_ShouldSaveStatusChangeLog() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(actor));

        taskLogService.recordStatusUpdated(10L, personalTask, TaskStatus.TODO, TaskStatus.DONE);

        TaskLog log = savedLog();
        assertEquals(OperationType.STATUS_UPDATED, log.getOperationType());
        assertEquals(TargetType.TASK_STATUS, log.getTargetType());
        assertEquals(ScopeType.PERSONAL, log.getScopeType());
        assertEquals("TODO", log.getOldValue());
        assertEquals("DONE", log.getNewValue());
    }

    @Test
    @DisplayName("记录任务基本信息修改日志")
    void recordBasicInfoUpdated_ShouldSaveChangedFields() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(actor));

        taskLogService.recordBasicInfoUpdated(10L, personalTask, "title,priority,deadline");

        TaskLog log = savedLog();
        assertEquals(OperationType.BASIC_INFO_UPDATED, log.getOperationType());
        assertEquals(TargetType.PERSONAL_TASK, log.getTargetType());
        assertNull(log.getOldValue());
        assertEquals("title,priority,deadline", log.getNewValue());
    }

    @Test
    @DisplayName("记录负责人变更日志")
    void recordAssigneeUpdated_ShouldSaveAssigneeChangeLog() {
        User oldAssignee = new User();
        oldAssignee.setId(20L);
        oldAssignee.setUsername("bob");
        User newAssignee = new User();
        newAssignee.setId(30L);
        newAssignee.setUsername("carol");

        when(userRepository.findById(10L)).thenReturn(Optional.of(actor));
        when(userRepository.findById(20L)).thenReturn(Optional.of(oldAssignee));
        when(userRepository.findById(30L)).thenReturn(Optional.of(newAssignee));

        taskLogService.recordAssigneeUpdated(10L, teamTask, 20L, 30L);

        TaskLog log = savedLog();
        assertEquals(OperationType.ASSIGNEE_UPDATED, log.getOperationType());
        assertEquals(TargetType.TASK_ASSIGNEE, log.getTargetType());
        assertEquals(ScopeType.TEAM, log.getScopeType());
        assertEquals(100L, log.getTeamId());
        assertTrue(log.getOldValue().contains("bob"));
        assertTrue(log.getNewValue().contains("carol"));
    }

    @Test
    @DisplayName("记录新增任务依赖日志")
    void recordDependencyAdded_ShouldSaveDependencyAddedLog() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(actor));

        taskLogService.recordDependencyAdded(10L, teamTask, 99L);

        TaskLog log = savedLog();
        assertEquals(OperationType.DEPENDENCY_ADDED, log.getOperationType());
        assertEquals(TargetType.TASK_DEPENDENCY, log.getTargetType());
        assertEquals(ScopeType.TEAM, log.getScopeType());
        assertEquals(100L, log.getTeamId());
        assertEquals(99L, log.getRelatedTaskId());
        assertNull(log.getOldValue());
        assertEquals("99", log.getNewValue());
    }

    @Test
    @DisplayName("记录删除任务依赖日志")
    void recordDependencyRemoved_ShouldSaveDependencyRemovedLog() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(actor));

        taskLogService.recordDependencyRemoved(10L, teamTask, 99L);

        TaskLog log = savedLog();
        assertEquals(OperationType.DEPENDENCY_REMOVED, log.getOperationType());
        assertEquals(TargetType.TASK_DEPENDENCY, log.getTargetType());
        assertEquals(99L, log.getRelatedTaskId());
        assertEquals("99", log.getOldValue());
        assertNull(log.getNewValue());
    }

    @Test
    @DisplayName("记录团队任务删除日志")
    void recordTaskDeleted_TeamTask_ShouldSaveDeletedLogWithTaskSnapshot() {
        when(userRepository.findById(10L)).thenReturn(Optional.of(actor));

        taskLogService.recordTaskDeleted(10L, teamTask);

        TaskLog log = savedLog();
        assertEquals(2L, log.getTaskId());
        assertEquals("Team Task", log.getTaskTitleSnapshot());
        assertEquals(OperationType.TASK_DELETED, log.getOperationType());
        assertEquals(TargetType.TEAM_TASK, log.getTargetType());
        assertEquals(ScopeType.TEAM, log.getScopeType());
        assertEquals(100L, log.getTeamId());
        assertEquals("Team Task", log.getOldValue());
        assertNull(log.getNewValue());
    }

    private TaskLog savedLog() {
        ArgumentCaptor<TaskLog> captor = ArgumentCaptor.forClass(TaskLog.class);
        verify(taskLogRepository).save(captor.capture());
        return captor.getValue();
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
}
