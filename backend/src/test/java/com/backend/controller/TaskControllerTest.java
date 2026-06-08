package com.backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.backend.config.JwtInterceptor;
import com.backend.dto.AddTaskDependencyRequest;
import com.backend.dto.TaskCreateRequest;
import com.backend.dto.TaskDependencyResponse;
import com.backend.dto.TaskPageResponse;
import com.backend.dto.TaskResponse;
import com.backend.dto.TaskUpdateRequest;
import com.backend.entity.Task;
import com.backend.entity.Task.TaskPriority;
import com.backend.entity.Task.TaskStatus;
import com.backend.exception.ForbiddenException;
import com.backend.exception.NotFoundException;
import com.backend.service.TaskService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private JwtInterceptor jwtInterceptor;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final Long userId = 1L;
    private LocalDateTime futureDeadline;

    @BeforeEach
    void setUp() throws Exception {
        futureDeadline = LocalDateTime.now().plusDays(7);
        when(jwtInterceptor.preHandle(any(), any(), any())).thenReturn(true);
    }

    @Test
    @DisplayName("GET /tasks/{id} returns task detail")
    void getTaskById_Success_ShouldReturnTask() throws Exception {
        Long taskId = 100L;
        TaskResponse response = new TaskResponse();
        response.setId(taskId);
        response.setTitle("Test Task");
        response.setPredecessors(List.of(
                new TaskDependencyResponse(99L, "Pre Task", TaskStatus.DONE, null)));
        response.setSuccessors(List.of(
                new TaskDependencyResponse(101L, "Next Task", TaskStatus.TODO, null)));

        when(taskService.getTaskById(userId, taskId)).thenReturn(response);

        mockMvc.perform(get("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value(taskId))
                .andExpect(jsonPath("$.data.title").value("Test Task"))
                .andExpect(jsonPath("$.data.predecessors[0].taskId").value(99L))
                .andExpect(jsonPath("$.data.successors[0].taskId").value(101L));

        verify(taskService, times(1)).getTaskById(userId, taskId);
    }

    @Test
    @DisplayName("GET /tasks/{id} returns 404 when task does not exist")
    void getTaskById_NotFound_ShouldReturn404() throws Exception {
        Long taskId = 999L;

        when(taskService.getTaskById(userId, taskId))
                .thenThrow(new NotFoundException("Task not found"));

        mockMvc.perform(get("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("Task not found"));
    }

    @Test
    @DisplayName("GET /tasks/{id} returns 403 for non-team member")
    void getTaskById_NonTeamMember_ShouldReturn403() throws Exception {
        Long taskId = 100L;

        when(taskService.getTaskById(userId, taskId))
                .thenThrow(new ForbiddenException("No permission to access team task"));

        mockMvc.perform(get("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("No permission to access team task"));
    }

    @Test
    @DisplayName("Lab1 regression - create personal task successfully")
    void createTask_PersonalTask_ShouldReturnCreated() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest();
        request.setTitle("New Personal Task");
        request.setDeadline(futureDeadline);

        TaskResponse response = new TaskResponse();
        response.setId(200L);
        response.setTitle("New Personal Task");

        when(taskService.createTask(eq(userId), any(TaskCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/tasks")
                        .requestAttr("userId", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value(200L))
                .andExpect(jsonPath("$.data.title").value("New Personal Task"));

        verify(taskService, times(1)).createTask(eq(userId), any(TaskCreateRequest.class));
    }

    @Test
    @DisplayName("Lab1 regression - list personal tasks successfully")
    void listTasks_PersonalTasks_ShouldReturnTaskPage() throws Exception {
        Task task = new Task();
        task.setId(200L);
        task.setUserId(userId);
        task.setTitle("New Personal Task");
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.MEDIUM);
        task.setDeadline(futureDeadline);

        TaskResponse taskResponse = new TaskResponse();
        taskResponse.setId(200L);
        taskResponse.setTitle("New Personal Task");
        taskResponse.setStatus(TaskStatus.TODO);
        taskResponse.setPriority(TaskPriority.MEDIUM);
        taskResponse.setUserId(userId);
        taskResponse.setTeamId(null);
        taskResponse.setDeadline(futureDeadline);

        TaskPageResponse response = new TaskPageResponse(
                new PageImpl<>(List.of(task), PageRequest.of(0, 10), 1),
                List.of(taskResponse));

        when(taskService.listTasks(eq(userId), eq(1), eq(10), any(), any(), any(), any()))
                .thenReturn(response);

        mockMvc.perform(get("/api/tasks")
                        .requestAttr("userId", userId)
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(10))
                .andExpect(jsonPath("$.data.tasks[0].id").value(200L))
                .andExpect(jsonPath("$.data.tasks[0].title").value("New Personal Task"))
                .andExpect(jsonPath("$.data.tasks[0].status").value("TODO"));

        verify(taskService, times(1)).listTasks(userId, 1, 10, null, null, null, null);
    }

    @Test
    @DisplayName("POST /tasks returns 403 when member creates team task")
    void createTask_MemberCreateTeamTask_ShouldReturn403() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest();
        request.setTitle("Team Task");
        request.setTeamId(10L);
        request.setDeadline(futureDeadline);

        when(taskService.createTask(eq(userId), any(TaskCreateRequest.class)))
                .thenThrow(new ForbiddenException("Only owner or admin can operate"));

        mockMvc.perform(post("/api/tasks")
                        .requestAttr("userId", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("Only owner or admin can operate"));
    }

    @Test
    @DisplayName("PUT /tasks/{id} updates team task fields")
    void updateTask_AdminUpdateFullTeamTask_ShouldReturnUpdated() throws Exception {
        Long taskId = 100L;

        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setTitle("Updated Title");

        TaskResponse response = new TaskResponse();
        response.setId(taskId);
        response.setTitle("Updated Title");

        when(taskService.updateTask(eq(userId), eq(taskId), any(TaskUpdateRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.title").value("Updated Title"));
    }

    @Test
    @DisplayName("Lab1 regression - update personal task successfully")
    void updateTask_PersonalTask_ShouldReturnUpdated() throws Exception {
        Long taskId = 200L;

        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setTitle("Updated Personal Task");
        request.setStatus(TaskStatus.DOING);
        request.setPriority(TaskPriority.HIGH);

        TaskResponse response = new TaskResponse();
        response.setId(taskId);
        response.setTitle("Updated Personal Task");
        response.setStatus(TaskStatus.DOING);
        response.setPriority(TaskPriority.HIGH);
        response.setUserId(userId);
        response.setTeamId(null);

        when(taskService.updateTask(eq(userId), eq(taskId), any(TaskUpdateRequest.class))).thenReturn(response);

        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.id").value(taskId))
                .andExpect(jsonPath("$.data.title").value("Updated Personal Task"))
                .andExpect(jsonPath("$.data.status").value("DOING"))
                .andExpect(jsonPath("$.data.priority").value("HIGH"))
                .andExpect(jsonPath("$.data.teamId").isEmpty());

        verify(taskService, times(1)).updateTask(eq(userId), eq(taskId), any(TaskUpdateRequest.class));
    }

    @Test
    @DisplayName("PUT /tasks/{id} returns 403 when member updates title")
    void updateTask_MemberTryToUpdateTitle_ShouldReturn403() throws Exception {
        Long taskId = 100L;

        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setTitle("Hacked Title");

        when(taskService.updateTask(eq(userId), eq(taskId), any(TaskUpdateRequest.class)))
                .thenThrow(new ForbiddenException("Member can only update task status"));

        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("Member can only update task status"));
    }

    @Test
    @DisplayName("Lab1 regression - personal task owner deletes task")
    void deleteTask_PersonalTaskOwner_ShouldReturn200() throws Exception {
        Long taskId = 100L;

        doNothing().when(taskService).deleteTask(userId, taskId);

        mockMvc.perform(delete("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(taskService, times(1)).deleteTask(userId, taskId);
    }

    @Test
    @DisplayName("DELETE /tasks/{id} returns 403 when member deletes team task")
    void deleteTask_MemberDeleteTeamTask_ShouldReturn403() throws Exception {
        Long taskId = 100L;

        doThrow(new ForbiddenException("Only owner or admin can operate"))
                .when(taskService).deleteTask(userId, taskId);

        mockMvc.perform(delete("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("Only owner or admin can operate"));
    }

    @Test
    @DisplayName("POST /tasks/{id}/dependencies adds dependency")
    void addTaskDependency_ShouldReturnSuccess() throws Exception {
        Long taskId = 100L;
        AddTaskDependencyRequest request = new AddTaskDependencyRequest();
        request.setDependsOnTaskId(99L);

        doNothing().when(taskService).addTaskDependency(userId, taskId, 99L);

        mockMvc.perform(post("/api/tasks/{id}/dependencies", taskId)
                        .requestAttr("userId", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    @DisplayName("DELETE /tasks/{id}/dependencies/{dependsOnTaskId} removes dependency")
    void deleteTaskDependency_ShouldReturnSuccess() throws Exception {
        Long taskId = 100L;
        Long dependsOnTaskId = 99L;

        doNothing().when(taskService).deleteTaskDependency(userId, taskId, dependsOnTaskId);

        mockMvc.perform(delete("/api/tasks/{id}/dependencies/{dependsOnTaskId}", taskId, dependsOnTaskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }
}
