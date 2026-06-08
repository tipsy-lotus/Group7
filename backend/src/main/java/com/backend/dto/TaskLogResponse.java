package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.TaskLog;
import com.backend.entity.TaskLog.OperationType;
import com.backend.entity.TaskLog.ScopeType;
import com.backend.entity.TaskLog.TargetType;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskLogResponse {

    private Long id;
    private Long taskId;
    private Long actorId;
    private String actorName;
    private OperationType operationType;
    private TargetType objectType;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime operatedAt;

    private String changeSummary;
    private ScopeType scopeType;
    private Long teamId;

    public TaskLogResponse(TaskLog log) {
        this.id = log.getId();
        this.taskId = log.getTaskId();
        this.actorId = log.getActorUserId();
        this.actorName = log.getActorUsernameSnapshot() != null
                ? log.getActorUsernameSnapshot()
                : "用户#" + log.getActorUserId();
        this.operationType = log.getOperationType();
        this.objectType = log.getTargetType();
        this.operatedAt = log.getCreatedAt();
        this.changeSummary = log.getSummary();
        this.scopeType = log.getScopeType();
        this.teamId = log.getTeamId();
    }
}
