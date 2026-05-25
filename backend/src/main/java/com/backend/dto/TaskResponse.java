package com.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.backend.entity.Task;
import com.backend.entity.Task.TaskPriority;
import com.backend.entity.Task.TaskStatus;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskResponse {

    private Long id;
    private String title;
    private String description;
    private TaskStatus status;
    private TaskPriority priority;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deadline;

    private Long userId;
    private Long teamId;
    private Long assigneeId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    private List<TaskDependencyResponse> predecessors;
    private List<TaskDependencyResponse> successors;
    private Boolean blockedByUnfinishedDependencies;

    public TaskResponse(Task task) {
        this.id = task.getId();
        this.title = task.getTitle();
        this.description = task.getDescription();
        this.status = task.getStatus();
        this.priority = task.getPriority();
        this.deadline = task.getDeadline();
        this.userId = task.getUserId();
        this.teamId = task.getTeamId();
        this.assigneeId = task.getAssigneeId();
        this.createdAt = task.getCreatedAt();
        this.updatedAt = task.getUpdatedAt();
    }

    public TaskResponse(
            Task task,
            List<TaskDependencyResponse> predecessors,
            List<TaskDependencyResponse> successors,
            Boolean blockedByUnfinishedDependencies) {
        this(task);
        this.predecessors = predecessors;
        this.successors = successors;
        this.blockedByUnfinishedDependencies = blockedByUnfinishedDependencies;
    }
}
