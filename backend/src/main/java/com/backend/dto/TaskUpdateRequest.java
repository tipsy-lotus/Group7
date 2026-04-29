package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.Task.TaskPriority;
import com.backend.entity.Task.TaskStatus;
import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.Size;
import lombok.Data;

// 任务功能：更新任务请求
@Data
public class TaskUpdateRequest {

    @Size(max = 100, message = "标题长度不能超过100个字符")
    private String title;

    private String description;

    private TaskStatus status;

    private TaskPriority priority;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline;

    private Long assigneeId;
}
