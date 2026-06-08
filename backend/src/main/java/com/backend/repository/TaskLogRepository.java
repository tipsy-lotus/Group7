package com.backend.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.backend.entity.TaskLog;
import com.backend.entity.TaskLog.OperationType;
import com.backend.entity.TaskLog.ScopeType;

/**
 * 任务操作日志数据访问层
 */
@Repository
public interface TaskLogRepository extends JpaRepository<TaskLog, Long> {

    /**
     * 根据任务ID查询全部操作日志，并按操作时间倒序排列
     *
     * @param taskId 任务ID
     * @return 任务操作日志列表
     */
    List<TaskLog> findByTaskIdOrderByCreatedAtDesc(Long taskId);

    /**
     * 判断指定任务ID是否存在历史操作日志
     *
     * @param taskId 任务ID
     * @return 是否存在日志
     */
    boolean existsByTaskId(Long taskId);

    /**
     * 根据任务ID查询最近10条操作日志，并按操作时间倒序排列
     * 主要用于任务详情页展示最近操作记录
     *
     * @param taskId 任务ID
     * @return 最近10条任务操作日志
     */
    List<TaskLog> findTop10ByTaskIdOrderByCreatedAtDesc(Long taskId);

    /**
     * 根据任务ID分页查询操作日志，并按操作时间倒序排列
     *
     * @param taskId   任务ID
     * @param pageable 分页参数
     * @return 分页后的任务操作日志
     */
    Page<TaskLog> findByTaskIdOrderByCreatedAtDesc(
            Long taskId,
            Pageable pageable);

    /**
     * 根据团队ID查询操作日志，并按操作时间倒序排列
     *
     * @param teamId 团队ID
     * @return 团队范围内的操作日志列表
     */
    List<TaskLog> findByTeamIdOrderByCreatedAtDesc(Long teamId);

    /**
     * 根据操作人用户ID查询日志，并按操作时间倒序排列
     *
     * @param actorUserId 操作人用户ID
     * @return 该用户产生的操作日志列表
     */
    List<TaskLog> findByActorUserIdOrderByCreatedAtDesc(Long actorUserId);

    /**
     * 根据任务ID和操作类型查询日志，并按操作时间倒序排列
     *
     * @param taskId        任务ID
     * @param operationType 操作类型
     * @return 符合条件的操作日志列表
     */
    List<TaskLog> findByTaskIdAndOperationTypeOrderByCreatedAtDesc(
            Long taskId,
            OperationType operationType);

    /**
     * 根据操作类型、操作人和任务范围查询日志，并按操作时间倒序排列
     *
     * @param operationType 操作类型
     * @param actorUserId   操作人用户ID
     * @param scopeType     任务所属范围
     * @return 符合条件的操作日志列表
     */
    List<TaskLog> findByOperationTypeAndActorUserIdAndScopeTypeOrderByCreatedAtDesc(
            OperationType operationType,
            Long actorUserId,
            ScopeType scopeType);

    /**
     * 根据操作类型和团队ID列表查询日志，并按操作时间倒序排列
     *
     * @param operationType 操作类型
     * @param teamIds       团队ID列表
     * @return 符合条件的操作日志列表
     */
    List<TaskLog> findByOperationTypeAndTeamIdInOrderByCreatedAtDesc(
            OperationType operationType,
            List<Long> teamIds);

    /**
     * 根据操作类型和团队ID查询日志，并按操作时间倒序排列
     *
     * @param operationType 操作类型
     * @param teamId        团队ID
     * @return 符合条件的操作日志列表
     */
    List<TaskLog> findByOperationTypeAndTeamIdOrderByCreatedAtDesc(
            OperationType operationType,
            Long teamId);

    /**
     * 根据任务所属范围查询日志，并按操作时间倒序排列
     *
     * @param scopeType 所属范围，例如个人任务或团队任务
     * @return 符合条件的操作日志列表
     */
    List<TaskLog> findByScopeTypeOrderByCreatedAtDesc(ScopeType scopeType);

    /**
     * 根据任务ID和团队ID查询日志，并按操作时间倒序排列
     * 可用于团队任务日志查询及权限校验
     *
     * @param taskId 任务ID
     * @param teamId 团队ID
     * @return 符合条件的团队任务日志列表
     */
    List<TaskLog> findByTaskIdAndTeamIdOrderByCreatedAtDesc(
            Long taskId,
            Long teamId);
}