package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.Task.TaskPriority;
import com.backend.entity.Task.TaskStatus;

import lombok.*;

// 个人任务功能：任务响应
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskResponse {
    private Long id;
    private String title;
    private String description;
    private TaskStatus status;
    private TaskPriority priority;
    private LocalDateTime deadline;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
