package com.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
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
}