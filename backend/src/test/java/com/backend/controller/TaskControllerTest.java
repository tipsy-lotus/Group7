package com.backend.controller;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.config.JwtInterceptor;
import com.backend.dto.AddTaskDependencyRequest;
import com.backend.dto.TaskCreateRequest;
import com.backend.dto.TaskDependencyResponse;
import com.backend.dto.TaskResponse;
import com.backend.dto.TaskUpdateRequest;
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

    

    /**
     * 成功获取任务详情
     */
    @Test
    @DisplayName("GET /tasks/{id} - 正常获取，状态码 200，返回任务数据")
    void getTaskById_Success_ShouldReturnTask() throws Exception {
        Long taskId = 100L;
        TaskResponse response = new TaskResponse();
        response.setId(taskId);
        response.setTitle("Test Task");
        response.setPredecessors(java.util.List.of(
                new TaskDependencyResponse(99L, "Pre Task", TaskStatus.DONE, null)));
        response.setSuccessors(java.util.List.of(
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

    /**
     * 任务不存在 → 404
     */
    @Test
    @DisplayName("GET /tasks/{id} - 任务不存在，返回 404")
    void getTaskById_NotFound_ShouldReturn404() throws Exception {
        Long taskId = 999L;

        when(taskService.getTaskById(userId, taskId))
                .thenThrow(new NotFoundException("任务不存在"));

        mockMvc.perform(get("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("任务不存在"));
    }

    /**
     * 非团队成员访问团队任务 → 403
     */
    @Test
    @DisplayName("GET /tasks/{id} - 非团队成员访问团队任务，返回 403")
    void getTaskById_NonTeamMember_ShouldReturn403() throws Exception {
        Long taskId = 100L;

        when(taskService.getTaskById(userId, taskId))
                .thenThrow(new ForbiddenException("非团队成员无法访问团队任务"));

        mockMvc.perform(get("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("非团队成员无法访问团队任务"));
    }

    /**
     * 创建个人任务成功
     */
    @Test
    @DisplayName("POST /tasks - 创建个人任务成功，状态码 200")
    void createTask_PersonalTask_ShouldReturnCreated() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest();
        request.setTitle("New Personal Task");
        request.setDeadline(LocalDateTime.now().plusDays(7));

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
                .andExpect(jsonPath("$.data.id").value(200L));
    }

    /**
     * Member 创建团队任务 → 403
     */
    @Test
    @DisplayName("POST /tasks - Member 创建团队任务，返回 403")
    void createTask_MemberCreateTeamTask_ShouldReturn403() throws Exception {
        TaskCreateRequest request = new TaskCreateRequest();
        request.setTitle("Team Task");
        request.setTeamId(10L);
        request.setDeadline(LocalDateTime.now().plusDays(7));

        when(taskService.createTask(eq(userId), any(TaskCreateRequest.class)))
                .thenThrow(new ForbiddenException("只有拥有者或管理员才能执行此操作"));

        mockMvc.perform(post("/api/tasks")
                        .requestAttr("userId", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("只有拥有者或管理员才能执行此操作"));
    }

    /**
     * Admin 更新团队任务全部信息 → 200
     */
    @Test
    @DisplayName("PUT /tasks/{id} - Admin 更新团队任务全部信息，状态码 200")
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

    /**
     * Member 试图修改团队任务的标题 → 403
     */
    @Test
    @DisplayName("PUT /tasks/{id} - Member 试图修改标题，返回 403")
    void updateTask_MemberTryToUpdateTitle_ShouldReturn403() throws Exception {
        Long taskId = 100L;

        TaskUpdateRequest request = new TaskUpdateRequest();
        request.setTitle("Hacked Title");

        when(taskService.updateTask(eq(userId), eq(taskId), any(TaskUpdateRequest.class)))
                .thenThrow(new ForbiddenException("团队成员只能修改任务状态"));

        mockMvc.perform(put("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("团队成员只能修改任务状态"));
    }

    /**
     * 个人任务：创建者删除 → 200
     */
    @Test
    @DisplayName("DELETE /tasks/{id} - 个人任务创建者删除，状态码 200")
    void deleteTask_PersonalTaskOwner_ShouldReturn200() throws Exception {
        Long taskId = 100L;

        doNothing().when(taskService).deleteTask(userId, taskId);

        mockMvc.perform(delete("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("删除成功"))
                .andExpect(jsonPath("$.data").isEmpty());

        verify(taskService, times(1)).deleteTask(userId, taskId);
    }

    /**
     * Member 删除团队任务 → 403
     */
    @Test
    @DisplayName("DELETE /tasks/{id} - Member 删除团队任务，返回 403")
    void deleteTask_MemberDeleteTeamTask_ShouldReturn403() throws Exception {
        Long taskId = 100L;

        doThrow(new ForbiddenException("只有拥有者或管理员才能执行此操作"))
                .when(taskService).deleteTask(userId, taskId);

        mockMvc.perform(delete("/api/tasks/{id}", taskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value(403))
                .andExpect(jsonPath("$.message").value("只有拥有者或管理员才能执行此操作"));
    }

    @Test
    @DisplayName("POST /tasks/{id}/dependencies - 新增依赖关系成功")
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
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("依赖关系添加成功"));
    }

    @Test
    @DisplayName("DELETE /tasks/{id}/dependencies/{dependsOnTaskId} - 删除依赖关系成功")
    void deleteTaskDependency_ShouldReturnSuccess() throws Exception {
        Long taskId = 100L;
        Long dependsOnTaskId = 99L;

        doNothing().when(taskService).deleteTaskDependency(userId, taskId, dependsOnTaskId);

        mockMvc.perform(delete("/api/tasks/{id}/dependencies/{dependsOnTaskId}", taskId, dependsOnTaskId)
                        .requestAttr("userId", userId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").value("依赖关系删除成功"));
    }
 }
