package com.backend.dto;

import com.backend.entity.Task.TaskStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskDependencyResponse {
    private Long taskId;
    private String title;
    private TaskStatus status;
    private Long teamId;
}