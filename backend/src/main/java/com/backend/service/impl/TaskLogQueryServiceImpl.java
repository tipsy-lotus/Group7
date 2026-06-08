package com.backend.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import com.backend.dto.DeletedTaskLogResponse;
import com.backend.dto.TaskLogResponse;
import com.backend.entity.Task;
import com.backend.entity.TaskLog;
import com.backend.entity.TaskLog.OperationType;
import com.backend.entity.TaskLog.ScopeType;
import com.backend.entity.Team;
import com.backend.entity.Team.TeamStatus;
import com.backend.entity.TeamMember;
import com.backend.entity.TeamMember.MemberStatus;
import com.backend.exception.ConflictException;
import com.backend.exception.ForbiddenException;
import com.backend.exception.NotFoundException;
import com.backend.repository.TaskLogRepository;
import com.backend.repository.TaskRepository;
import com.backend.repository.TeamMemberRepository;
import com.backend.repository.TeamRepository;
import com.backend.service.TaskLogQueryService;

import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;

@Service
@Validated
@RequiredArgsConstructor
public class TaskLogQueryServiceImpl implements TaskLogQueryService {

    private final TaskLogRepository taskLogRepository;
    private final TaskRepository taskRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;

    /**
     * 查看指定未删除任务的操作日志。
     * @param userId 当前用户ID
     * @param taskId 任务ID
     * @return 任务操作日志列表，按时间倒序排列
     */
    @Override
    @Transactional(readOnly = true)
    public List<TaskLogResponse> getTaskLogs(@NotNull Long userId, @NotNull Long taskId) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> taskLogRepository.existsByTaskId(taskId)
                        ? new NotFoundException("任务已删除，无法通过任务详情查看日志")
                        : new NotFoundException("任务不存在"));

        checkActiveTaskReadPermission(userId, task);

        return taskLogRepository.findByTaskIdOrderByCreatedAtDesc(taskId).stream()
                .map(TaskLogResponse::new)
                .toList();
    }

    /**
     * 查看当前用户可见的已删除任务删除记录。
     * （前端发现已删除任务ID的入口；点击某一项后，再用taskId查看完整历史日志。）
     * @param userId 当前用户ID
     * @param teamId 团队ID（可选）
     * @return 删除记录列表，按时间倒序排列
     */
    @Override
    @Transactional(readOnly = true)
    public List<DeletedTaskLogResponse> listDeletedTaskLogs(@NotNull Long userId, @Nullable Long teamId) {
        // 团队范围内的已删除任务日志
        if (teamId != null) {
            checkActiveTeamMember(teamId, userId);
            return taskLogRepository
                    .findByOperationTypeAndTeamIdOrderByCreatedAtDesc(OperationType.TASK_DELETED, teamId)
                    .stream()
                    .map(DeletedTaskLogResponse::new)
                    .toList();
        }
        // 个人范围内+团队范围内的已删除任务日志
        List<TaskLog> visibleLogs = new ArrayList<>();
        visibleLogs.addAll(taskLogRepository
                .findByOperationTypeAndActorUserIdAndScopeTypeOrderByCreatedAtDesc(
                        OperationType.TASK_DELETED,
                        userId,
                        ScopeType.PERSONAL));

        List<Long> activeTeamIds = teamMemberRepository.findByUserIdAndStatus(userId, MemberStatus.ACTIVE)
                .stream()
                .map(TeamMember::getTeamId)
                .filter(this::isActiveTeam)
                .toList();
        if (!activeTeamIds.isEmpty()) {
            visibleLogs.addAll(taskLogRepository
                    .findByOperationTypeAndTeamIdInOrderByCreatedAtDesc(OperationType.TASK_DELETED, activeTeamIds));
        }

        return visibleLogs.stream()
                .sorted(Comparator.comparing(TaskLog::getCreatedAt).reversed())
                .map(DeletedTaskLogResponse::new)
                .toList();
    }

    /**
     * 查看已删除任务的历史操作日志。
     * @param userId 当前用户ID
     * @param taskId 已删除任务ID
     * @return 历史操作日志列表，按时间倒序排列
     */
    @Override
    @Transactional(readOnly = true)
    public List<TaskLogResponse> getDeletedTaskLogs(@NotNull Long userId, @NotNull Long taskId) {
        if (taskRepository.existsById(taskId)) {
            throw new ConflictException("任务未删除，请通过任务详情查看日志");
        }

        List<TaskLog> logs = taskLogRepository.findByTaskIdOrderByCreatedAtDesc(taskId);
        if (logs.isEmpty()) {
            throw new NotFoundException("任务日志不存在");
        }

        checkDeletedTaskLogPermission(userId, logs);

        return logs.stream()
                .map(TaskLogResponse::new)
                .toList();
    }

    // 私有方法
    private void checkDeletedTaskLogPermission(@NotNull Long userId, @NotNull List<TaskLog> logs) {
        TaskLog firstLog = logs.get(0);
        if (firstLog.getScopeType() == ScopeType.PERSONAL) {
            boolean isPersonalTaskOwner = logs.stream()
                    .anyMatch(log -> userId.equals(log.getActorUserId()));
            if (!isPersonalTaskOwner) {
                throw new ForbiddenException("没有权限查看该已删除个人任务日志");
            }
            return;
        }

        Long teamId = firstLog.getTeamId();
        if (teamId == null) {
            throw new NotFoundException("日志所属团队不存在");
        }

        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("团队不存在"));
        if (team.getStatus() == TeamStatus.DISBANDED) {
            throw new ConflictException("团队已解散，无法查看该团队任务日志");
        }

        teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("当前用户已不是该团队的有效成员"));
    }

    private void checkActiveTaskReadPermission(@NotNull Long userId, @NotNull Task task) {
        if (task.getTeamId() == null) {
            if (!userId.equals(task.getUserId())) {
                throw new ForbiddenException("没有权限访问该个人任务");
            }
            return;
        }
        checkActiveTeamMember(task.getTeamId(), userId);
    }

    private void checkActiveTeamMember(@NotNull Long teamId, @NotNull Long userId) {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new NotFoundException("团队不存在"));
        if (team.getStatus() == TeamStatus.DISBANDED) {
            throw new ConflictException("团队已解散，无法查看该团队任务日志");
        }
        teamMemberRepository.findByTeamIdAndUserIdAndStatus(teamId, userId, MemberStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("当前用户已不是该团队的有效成员"));
    }

    private boolean isActiveTeam(@NotNull Long teamId) {
        return teamRepository.findById(teamId)
                .map(team -> team.getStatus() == TeamStatus.ACTIVE)
                .orElse(false);
    }
}
