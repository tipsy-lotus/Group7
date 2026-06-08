package com.backend.controller;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.backend.common.Result;
import com.backend.dto.DeletedTaskLogResponse;
import com.backend.dto.TaskLogResponse;
import com.backend.service.TaskLogQueryService;

import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

/**
 * 任务日志控制器。
 */
@RestController
@RequestMapping("/api/task-logs")
@RequiredArgsConstructor
@Validated
public class TaskLogController {

    private final TaskLogQueryService taskLogQueryService;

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
        return Result.success(taskLogQueryService.getTaskLogs(userId, id));
    }

    /**
     * 查看当前用户可见的已删除任务删除记录。
     *
     * @param userId 当前用户ID（通过JWT拦截器注入）
     * @param teamId 团队ID（可选）
     * @return 删除记录列表，按时间倒序排列
     */
    @GetMapping("/deleted-tasks")
    public Result<List<DeletedTaskLogResponse>> listDeletedTaskLogs(
            @RequestAttribute("userId") Long userId,
            @RequestParam(required = false) @Min(value = 1, message = "团队ID必须大于0") Long teamId) {
        return Result.success(taskLogQueryService.listDeletedTaskLogs(userId, teamId));
    }

    /**
     * 查看已删除任务的历史操作日志。
     *
     * @param userId 当前用户ID（通过JWT拦截器注入）
     * @param taskId 已删除任务ID
     * @return 历史操作日志，按时间倒序排列
     */
    @GetMapping("/deleted-tasks/{taskId}")
    public Result<List<TaskLogResponse>> getDeletedTaskLogs(
            @RequestAttribute("userId") Long userId,
            @PathVariable @Min(value = 1, message = "任务ID必须大于0") Long taskId) {
        return Result.success(taskLogQueryService.getDeletedTaskLogs(userId, taskId));
    }
}
