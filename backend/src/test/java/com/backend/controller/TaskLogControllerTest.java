package com.backend.controller;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.backend.config.JwtInterceptor;
import com.backend.dto.DeletedTaskLogResponse;
import com.backend.dto.TaskLogResponse;
import com.backend.entity.TaskLog.OperationType;
import com.backend.entity.TaskLog.ScopeType;
import com.backend.entity.TaskLog.TargetType;
import com.backend.exception.ForbiddenException;
import com.backend.service.TaskLogQueryService;

@WebMvcTest(TaskLogController.class)
class TaskLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskLogQueryService taskLogQueryService;

    @MockitoBean
    private JwtInterceptor jwtInterceptor;

    private final Long userId = 10L;

    @BeforeEach
    void setUp() throws Exception {
        when(jwtInterceptor.preHandle(any(), any(), any())).thenReturn(true);
    }

    @Test
    @DisplayName("GET /task-logs/{id}/logs returns task operation logs")
    void getTaskLogs_ShouldReturnLogs() throws Exception {
        TaskLogResponse response = new TaskLogResponse(
                1L,
                100L,
                userId,
                "alice",
                OperationType.STATUS_UPDATED,
                TargetType.TASK_STATUS,
                LocalDateTime.now(),
                "TODO -> DONE",
                ScopeType.PERSONAL,
                null);

        when(taskLogQueryService.getTaskLogs(userId, 100L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/task-logs/{id}/logs", 100L)
                        .requestAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].taskId").value(100L))
                .andExpect(jsonPath("$.data[0].operationType").value("STATUS_UPDATED"))
                .andExpect(jsonPath("$.data[0].objectType").value("TASK_STATUS"))
                .andExpect(jsonPath("$.data[0].scopeType").value("PERSONAL"));
    }

    @Test
    @DisplayName("GET /task-logs/deleted-tasks returns visible deleted task records")
    void listDeletedTaskLogs_ShouldReturnDeletedTaskRecords() throws Exception {
        DeletedTaskLogResponse response = new DeletedTaskLogResponse();
        response.setTaskId(200L);
        response.setTaskTitle("Deleted Task");
        response.setActorId(userId);
        response.setActorName("alice");
        response.setDeletedAt(LocalDateTime.now());
        response.setChangeSummary("Deleted Task");
        response.setScopeType(ScopeType.TEAM);
        response.setTeamId(300L);

        when(taskLogQueryService.listDeletedTaskLogs(userId, 300L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/task-logs/deleted-tasks")
                        .requestAttr("userId", userId)
                        .param("teamId", "300"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].taskId").value(200L))
                .andExpect(jsonPath("$.data[0].taskTitle").value("Deleted Task"))
                .andExpect(jsonPath("$.data[0].teamId").value(300L));
    }

    @Test
    @DisplayName("GET /task-logs/deleted-tasks/{taskId} returns deleted task history logs")
    void getDeletedTaskLogs_ShouldReturnDeletedTaskHistory() throws Exception {
        TaskLogResponse response = new TaskLogResponse(
                2L,
                200L,
                userId,
                "alice",
                OperationType.TASK_DELETED,
                TargetType.PERSONAL_TASK,
                LocalDateTime.now(),
                "Deleted Task",
                ScopeType.PERSONAL,
                null);

        when(taskLogQueryService.getDeletedTaskLogs(userId, 200L)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/task-logs/deleted-tasks/{taskId}", 200L)
                        .requestAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data[0].taskId").value(200L))
                .andExpect(jsonPath("$.data[0].operationType").value("TASK_DELETED"));
    }

    @Test
    @DisplayName("GET /task-logs/{id}/logs returns 403 when user has no permission")
    void getTaskLogs_NoPermission_ShouldReturn403() throws Exception {
        when(taskLogQueryService.getTaskLogs(userId, 100L))
                .thenThrow(new ForbiddenException("No permission to view task logs"));

        mockMvc.perform(get("/api/task-logs/{id}/logs", 100L)
                        .requestAttr("userId", userId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("No permission to view task logs"));
    }
}
