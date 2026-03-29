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
}
