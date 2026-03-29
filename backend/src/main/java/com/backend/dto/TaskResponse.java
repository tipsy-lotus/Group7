package com.backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDateTime;

import com.backend.entity.Task.TaskPriority;
import com.backend.entity.Task.TaskStatus;

import lombok.*;

// 个人任务功能：任务响应
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskResponse {
    private Long userId;
    private String title;
    private String description;
    private TaskStatus status;
    private TaskPriority priority;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
