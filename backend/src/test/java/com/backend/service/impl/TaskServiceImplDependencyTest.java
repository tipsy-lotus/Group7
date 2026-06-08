package com.backend.service.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.backend.dto.TaskUpdateRequest;
import com.backend.entity.Task;
import com.backend.entity.Task.TaskStatus;
import com.backend.entity.TaskDependency;
import com.backend.exception.BadRequestException;
import com.backend.exception.ConflictException;
import com.backend.exception.ForbiddenException;
import com.backend.exception.NotFoundException;
import com.backend.repository.TaskDependencyRepository;
import com.backend.repository.TaskRepository;
import com.backend.repository.TeamMemberRepository;
import com.backend.repository.TeamRepository;
import com.backend.service.TaskLogService;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplDependencyTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private TaskDependencyRepository taskDependencyRepository;

    @Mock
    private TeamRepository teamRepository;

    @Mock
    private TeamMemberRepository teamMemberRepository;

    @Mock
    private TaskLogService taskLogService;

    @InjectMocks
    private TaskServiceImpl taskService;

    private Task currentTask;
    private Task predecessorTask;

    @BeforeEach
    void setUp() {
        currentTask = personalTask(1L, 10L, "Current");
        predecessorTask = personalTask(2L, 10L, "Predecessor");
    }

    @Test
    @DisplayName("个人任务不能依赖团队任务")
    void addTaskDependency_PersonalDependsOnTeamTask_ShouldThrowBadRequest() {
        Task teamTask = personalTask(2L, 20L, "Team Task");
        teamTask.setTeamId(100L);

        when(taskRepository.findById(1L)).thenReturn(Optional.of(currentTask));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(teamTask));

        assertThrows(BadRequestException.class, () -> taskService.addTaskDependency(10L, 1L, 2L));
        verify(taskDependencyRepository, never()).save(any(TaskDependency.class));
    }

    @Test
    @DisplayName("存在未完成前置任务时不能更新为DONE")
    void updateTask_WithUnfinishedPredecessor_ShouldRejectDone() {
        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setStatus(TaskStatus.DONE);

        when(taskRepository.findById(1L)).thenReturn(Optional.of(currentTask));
        when(taskDependencyRepository.existsUnfinishedPredecessor(1L)).thenReturn(true);

        assertThrows(BadRequestException.class, () -> taskService.updateTask(10L, 1L, request));
        verify(taskRepository, never()).save(any(Task.class));
    }

    @Test
    @DisplayName("删除任务时删除相关依赖边但不级联删除后继任务")
    void deleteTask_ShouldRemoveRelatedDependencyEdgesOnly() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(currentTask));

        taskService.deleteTask(10L, 1L);

        verify(taskLogService).recordTaskDeleted(10L, currentTask);
        verify(taskDependencyRepository).deleteByTaskId(1L);
        verify(taskDependencyRepository).deleteByDependsOnTaskId(1L);
        verify(taskRepository).delete(currentTask);
    }

    @Test
    @DisplayName("删除被依赖任务但无权限时失败且不清理依赖边")
    void deleteDependedTask_WithoutPermission_ShouldThrowForbidden() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(currentTask));

        assertThrows(ForbiddenException.class, () -> taskService.deleteTask(99L, 1L));

        verify(taskDependencyRepository, never()).deleteByTaskId(1L);
        verify(taskDependencyRepository, never()).deleteByDependsOnTaskId(1L);
        verify(taskRepository, never()).delete(any(Task.class));
    }

    @Test
    @DisplayName("删除不存在的依赖关系返回404")
    void deleteTaskDependency_NotExists_ShouldThrowNotFound() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(currentTask));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(predecessorTask));
        when(taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(1L, 2L)).thenReturn(false);

        assertThrows(NotFoundException.class, () -> taskService.deleteTaskDependency(10L, 1L, 2L));
    }

    @Test
    @DisplayName("新增个人任务依赖成功时保存依赖并记录日志")
    void addTaskDependency_PersonalTasks_ShouldSaveDependencyAndRecordLog() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(currentTask));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(predecessorTask));
        when(taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(1L, 2L)).thenReturn(false);
        when(taskDependencyRepository.findByTaskId(2L)).thenReturn(List.of());

        taskService.addTaskDependency(10L, 1L, 2L);

        verify(taskDependencyRepository).save(any(TaskDependency.class));
        verify(taskLogService).recordDependencyAdded(10L, currentTask, 2L);
    }

    @Test
    @DisplayName("重复新增同一依赖时返回冲突错误")
    void addTaskDependency_DuplicateDependency_ShouldThrowConflict() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(currentTask));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(predecessorTask));
        when(taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(1L, 2L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> taskService.addTaskDependency(10L, 1L, 2L));

        verify(taskDependencyRepository, never()).save(any(TaskDependency.class));
        verify(taskLogService, never()).recordDependencyAdded(any(), any(), any());
    }

    @Test
    @DisplayName("任务不能依赖自身")
    void addTaskDependency_SelfDependency_ShouldThrowBadRequest() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(currentTask));

        assertThrows(BadRequestException.class, () -> taskService.addTaskDependency(10L, 1L, 1L));

        verify(taskDependencyRepository, never()).save(any(TaskDependency.class));
        verify(taskLogService, never()).recordDependencyAdded(any(), any(), any());
    }

    @Test
    @DisplayName("新增依赖导致循环依赖时返回错误")
    void addTaskDependency_CircularDependency_ShouldThrowBadRequest() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(currentTask));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(predecessorTask));
        when(taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(1L, 2L)).thenReturn(false);
        when(taskDependencyRepository.findByTaskId(2L)).thenReturn(List.of(new TaskDependency(2L, 1L)));

        assertThrows(BadRequestException.class, () -> taskService.addTaskDependency(10L, 1L, 2L));

        verify(taskDependencyRepository, never()).save(any(TaskDependency.class));
        verify(taskLogService, never()).recordDependencyAdded(any(), any(), any());
    }

    @Test
    @DisplayName("删除已存在依赖成功时删除关系并记录日志")
    void deleteTaskDependency_Exists_ShouldDeleteDependencyAndRecordLog() {
        when(taskRepository.findById(1L)).thenReturn(Optional.of(currentTask));
        when(taskRepository.findById(2L)).thenReturn(Optional.of(predecessorTask));
        when(taskDependencyRepository.existsByTaskIdAndDependsOnTaskId(1L, 2L)).thenReturn(true);

        taskService.deleteTaskDependency(10L, 1L, 2L);

        verify(taskDependencyRepository).deleteByTaskIdAndDependsOnTaskId(1L, 2L);
        verify(taskLogService).recordDependencyRemoved(10L, currentTask, 2L);
    }

    private Task personalTask(Long id, Long userId, String title) {
        Task task = new Task();
        task.setId(id);
        task.setUserId(userId);
        task.setTitle(title);
        task.setStatus(TaskStatus.TODO);
        task.setDeadline(LocalDateTime.now().plusDays(7));
        return task;
    }
}
