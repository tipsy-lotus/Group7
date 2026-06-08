package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.TaskLog;
import com.backend.entity.TaskLog.ScopeType;
import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class DeletedTaskLogResponse {

    private Long taskId;
    private String taskTitle;
    private Long actorId;
    private String actorName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime deletedAt;

    private String changeSummary;
    private ScopeType scopeType;
    private Long teamId;

    public DeletedTaskLogResponse(TaskLog log) {
        this.taskId = log.getTaskId();
        this.taskTitle = log.getTaskTitleSnapshot();
        this.actorId = log.getActorUserId();
        this.actorName = log.getActorUsernameSnapshot() != null
                ? log.getActorUsernameSnapshot()
                : "用户#" + log.getActorUserId();
        this.deletedAt = log.getCreatedAt();
        this.changeSummary = log.getSummary();
        this.scopeType = log.getScopeType();
        this.teamId = log.getTeamId();
    }
}
