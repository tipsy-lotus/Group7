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

import com.backend.service.TaskService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;

import com.backend.dto.TaskCreateRequest;
import com.backend.dto.TaskPageResponse;
import com.backend.dto.TaskUpdateRequest;
import com.backend.dto.TaskResponse;
import lombok.RequiredArgsConstructor;
import com.backend.common.Result;


@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Validated
public class TaskController {
    private final TaskService taskService;

    // 查看任务列表
    @GetMapping
    public Result<TaskPageResponse> listTasks(
            @RequestAttribute("userId") Long userId,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "页码必须大于0") int page,     // 默认页码为 1
            @RequestParam(defaultValue = "10") @Min(value = 1, message = "每页条数必须大于0") int size,    // 默认每页 10 条
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String priority,
            @RequestParam(required = false) String sort) {  // 默认为 null
        TaskPageResponse result = taskService.listTasks(userId, page, size, status, priority, sort);
        return Result.success(result);
    }

    // 查看单个任务详情
    @GetMapping("/{id}")
    public Result<TaskResponse> getTask(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long id) {
        TaskResponse task = taskService.getTaskById(userId, id);
        return Result.success(task);
    }

    // 创建任务
    @PostMapping
    public Result<TaskResponse> createTask(
            @RequestAttribute("userId") Long userId,
            @Valid @RequestBody TaskCreateRequest request) {
        TaskResponse task = taskService.createTask(userId, request);
        return Result.success("创建成功", task);
    }

    // 删除任务
    @DeleteMapping("/{id}")
    public Result<Void> deleteTask(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long id) {
        taskService.deleteTask(userId, id);
        return Result.success("删除成功", null);
    }

    // 更新任务
    @PutMapping("/{id}")
    public Result<TaskResponse> updateTask(
            @RequestAttribute("userId") Long userId,
            @PathVariable Long id,
            @Valid @RequestBody TaskUpdateRequest request) {
        TaskResponse updatedTask = taskService.updateTask(userId, id, request);
        return Result.success("更新成功", updatedTask);
    }

}
