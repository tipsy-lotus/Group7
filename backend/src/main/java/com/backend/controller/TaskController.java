package com.backend.controller;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.backend.common.Result;
import com.backend.dto.AddTaskDependencyRequest;
import com.backend.dto.TaskCreateRequest;
import com.backend.dto.TaskLogResponse;
import com.backend.dto.TaskPageResponse;
import com.backend.dto.TaskResponse;
import com.backend.dto.TaskUpdateRequest;
import com.backend.service.TaskService;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/**
 * 任务控制器，处理与任务相关的 API 请求。
 * <p>
 * 包括任务的增删改查等操作。
 * </p>
 */
@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Validated
public class TaskController {

    private final TaskService taskService;

    /**
     * 获取任务列表。
     *
     * @param userId   当前用户ID（通过JWT拦截器注入）
     * @param page     页码，默认1，必须大于0
     * @param size     每页条数，默认10，必须大于0
     * @param status   任务状态（可选）
     * @param priority 任务优先级（可选）
     * @param sort     排序方式（可选）
     * @param teamId   团队ID（可选）
     * @return 任务分页响应结果
     */
    @GetMapping
    public Result<TaskPageResponse> listTasks(
            @RequestAttribute("userId") Long userId,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于0") int page,
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数必须大于0") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) @Min(value = 1, message = "团队ID必须大于0") Long teamId) {
        return Result.success(taskService.listTasks(userId, page, size, status, priority, sort, teamId));
    }

    /**
     * 获取单个任务详情。
     *
     * @param userId 当前用户ID（通过JWT拦截器注入）
     * @param id     任务ID
     * @return 任务详情响应结果
     */
    @GetMapping("/{id}")
    public Result<TaskResponse> getTask(
            @RequestAttribute("userId") Long userId,
            @PathVariable @Min(value = 1, message = "任务ID必须大于0") Long id) {
        return Result.success(taskService.getTaskById(userId, id));
    }

    /**
     * 获取指定任务的操作日志。
     *
     * @param userId 当前用户ID（通过JWT拦截器注入）
     * @param id     任务ID
     * @return 任务操作日志，按时间倒序排列
     */
    @GetMapping("/{id}/logs")
    public Result<List<TaskLogResponse>> getTaskLogs(
            @RequestAttribute("userId") Long userId,
            @PathVariable @Min(value = 1, message = "任务ID必须大于0") Long id) {
        return Result.success(taskService.getTaskLogs(userId, id));
    }

    /**
     * 创建新任务。
     *
     * @param userId  当前用户ID（通过JWT拦截器注入）
     * @param request 任务创建请求体
     * @return 创建成功的任务详情
     */
    @PostMapping
    public Result<TaskResponse> createTask(
            @RequestAttribute("userId") Long userId,
            @Valid @RequestBody TaskCreateRequest request) {
        TaskResponse task = taskService.createTask(userId, request);
        return Result.success("创建成功", task);
    }

    /**
     * 删除指定任务。
     *
     * @param userId 当前用户ID（通过JWT拦截器注入）
     * @param id     任务ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> deleteTask(
            @RequestAttribute("userId") Long userId,
            @PathVariable @Min(value = 1, message = "任务ID必须大于0") Long id) {
        taskService.deleteTask(userId, id);
        return Result.success("删除成功", null);
    }

    /**
     * 更新指定任务。
     *
     * @param userId  当前用户ID（通过JWT拦截器注入）
     * @param id      任务ID
     * @param request 任务更新请求体
     * @return 更新后的任务详情
     */
    @PutMapping("/{id}")
    public Result<TaskResponse> updateTask(
            @RequestAttribute("userId") Long userId,
            @PathVariable @Min(value = 1, message = "任务ID必须大于0") Long id,
            @Valid @RequestBody TaskUpdateRequest request) {
        TaskResponse updatedTask = taskService.updateTask(userId, id, request);
        return Result.success("更新成功", updatedTask);
    }

    /**
     * 为指定任务新增前置依赖。
     * @param userId 当前用户ID（通过JWT拦截器注入）
     * @param id 任务ID
     * @param request 前置依赖添加请求体
     * @return 操作结果
     */
    @PostMapping("/{id}/dependencies")
    public Result<Void> addTaskDependency(
            @RequestAttribute("userId") Long userId,
            @PathVariable @Min(value = 1, message = "任务ID必须大于0") Long id,
            @Valid @RequestBody AddTaskDependencyRequest request) {
        taskService.addTaskDependency(userId, id, request.getDependsOnTaskId());
        return Result.success("依赖关系添加成功", null);
    }

    /**
     * 删除指定任务的前置依赖。
     * @param userId 当前用户ID（通过JWT拦截器注入）
     * @param id 任务ID
     * @param dependsOnTaskId 前置任务ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}/dependencies/{dependsOnTaskId}")
    public Result<Void> deleteTaskDependency(
            @RequestAttribute("userId") Long userId,
            @PathVariable @Min(value = 1, message = "任务ID必须大于0") Long id,
            @PathVariable @Min(value = 1, message = "前置任务ID必须大于0") Long dependsOnTaskId) {
        taskService.deleteTaskDependency(userId, id, dependsOnTaskId);
        return Result.success("依赖关系删除成功", null);
    }

}
