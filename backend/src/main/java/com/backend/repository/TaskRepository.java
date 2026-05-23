package com.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.backend.entity.Task;
import com.backend.entity.Task.TaskPriority;
import com.backend.entity.Task.TaskStatus;

@Repository
/**
 * 任务数据访问层
 */
public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    // ==================== 个人任务查询（Lab1 原有） ====================

    /**
     * 根据用户ID查找该用户的所有任务
     * 
     * @param userId 用户ID
     * @return 任务列表
     */
    List<Task> findByUserId(Long userId);

    /**
     * 根据用户ID和状态查找任务
     * 
     * @param userId 用户ID
     * @param status 任务状态
     * @return 任务列表
     */
    List<Task> findByUserIdAndStatus(Long userId, TaskStatus status);

    /**
     * 根据用户ID和优先级查找任务
     * 
     * @param userId   用户ID
     * @param priority 优先级
     * @return 任务列表
     */
    List<Task> findByUserIdAndPriority(Long userId, TaskPriority priority);

    // ==================== 团队任务查询（Lab2 新增） ====================

    /**
     * 根据团队ID查找该团队的所有任务
     * 
     * @param teamId 团队ID
     * @return 任务列表
     */
    List<Task> findByTeamId(Long teamId);

    /**
     * 根据团队ID和状态查找任务
     * 
     * @param teamId 团队ID
     * @param status 任务状态
     * @return 任务列表
     */
    List<Task> findByTeamIdAndStatus(Long teamId, TaskStatus status);

    /**
     * 根据团队ID和优先级查找任务
     * 
     * @param teamId   团队ID
     * @param priority 优先级
     * @return 任务列表
     */
    List<Task> findByTeamIdAndPriority(Long teamId, TaskPriority priority);

    /**
     * 根据被分配执行的用户ID查找任务
     * 用于"展示被分配给自己的团队任务"
     * 
     * @param assigneeId 被分配执行的用户ID
     * @return 任务列表
     */
    List<Task> findByAssigneeId(Long assigneeId);

    /**
     * 根据团队ID和被分配执行的用户ID查找任务
     * 用于"展示某团队中分配给我的任务"
     * 
     * @param teamId     团队ID
     * @param assigneeId 被分配执行的用户ID
     * @return 任务列表
     */
    List<Task> findByTeamIdAndAssigneeId(Long teamId, Long assigneeId);

    // ==================== 统计与删除 ====================

    /**
     * 根据团队ID统计任务数量
     * 
     * @param teamId 团队ID
     * @return 任务数量
     */
    long countByTeamId(Long teamId);

    /**
     * 删除指定团队的所有任务
     * 用于删除团队时级联清理
     * 
     * @param teamId 团队ID
     */
    void deleteByTeamId(Long teamId);

    // ==================== 任务依赖变动相关（Lab3 新增） ====================
    /**
     * 查询某个团队中指定负责人尚未完成的任务
     * <p>
     * 用于成员离开或被移出团队前，判断其是否仍有未完成任务。
     * </p>
     *
     * @param teamId     团队ID
     * @param assigneeId 负责人用户ID
     * @param status     需要排除的任务状态，通常为DONE
     * @return 未完成任务列表
     */
    List<Task> findByTeamIdAndAssigneeIdAndStatusNot(Long teamId, Long assigneeId, TaskStatus status);

    /**
     * 将某个团队中指定成员负责的未完成任务设置为未分配
     * <p>
     * 用于成员离开或被移出团队后，清理其仍负责的未完成任务。
     * </p>
     *
     * @param teamId 团队ID
     * @param userId 离开或被移出的用户ID
     * @return 被更新的任务数量
     */
    @Modifying
    @Query("""
            update Task t
            set t.assigneeId = null
            where t.teamId = :teamId
              and t.assigneeId = :userId
              and t.status <> com.backend.entity.Task.TaskStatus.DONE
            """)
    int unassignUnfinishedTasks(@Param("teamId") Long teamId, @Param("userId") Long userId);
}