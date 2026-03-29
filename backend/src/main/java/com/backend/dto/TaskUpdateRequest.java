package com.backend.dto;

import java.time.LocalDateTime;

import lombok.*;
import com.backend.entity.Task.TaskStatus;
import com.backend.entity.Task.TaskPriority;

// 个人任务功能：更新任务请求
@Data
public class TaskUpdateRequest {
    private String title;
    private String description;
    private TaskStatus status;
    private TaskPriority priority;
    private LocalDateTime deadline;
}
