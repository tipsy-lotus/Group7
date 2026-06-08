package com.backend.service;

import java.util.List;

import org.springframework.lang.Nullable;

import com.backend.dto.DeletedTaskLogResponse;
import com.backend.dto.TaskLogResponse;

import jakarta.validation.constraints.NotNull;

public interface TaskLogQueryService {

    // 查看指定未删除任务的操作日志
    List<TaskLogResponse> getTaskLogs(@NotNull Long userId, @NotNull Long taskId);

    // 查看当前用户可见的已删除任务删除记录
    List<DeletedTaskLogResponse> listDeletedTaskLogs(@NotNull Long userId, @Nullable Long teamId);

    // 查看已删除任务的历史操作日志
    List<TaskLogResponse> getDeletedTaskLogs(@NotNull Long userId, @NotNull Long taskId);
}
