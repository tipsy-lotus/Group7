package com.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.backend.entity.TaskDependency;

/**
 * 任务依赖关系数据访问层
 */
@Repository
public interface TaskDependencyRepository extends JpaRepository<TaskDependency, Long> {

    /**
     * 根据当前任务ID查询其所有前置依赖关系
     *
     * @param taskId 当前任务ID（后继任务）
     * @return 当前任务依赖的前置任务关系列表
     */
    List<TaskDependency> findByTaskId(Long taskId);

    /**
     * 根据前置任务ID查询所有依赖该任务的后继任务关系
     *
     * @param dependsOnTaskId 前置任务ID
     * @return 依赖该前置任务的后继任务关系列表
     */
    List<TaskDependency> findByDependsOnTaskId(Long dependsOnTaskId);

    /**
     * 检查指定任务依赖关系是否已经存在
     *
     * @param taskId          当前任务ID（后继任务）
     * @param dependsOnTaskId 前置任务ID
     * @return 是否存在该依赖关系
     */
    boolean existsByTaskIdAndDependsOnTaskId(Long taskId, Long dependsOnTaskId);

    /**
     * 删除指定的任务依赖关系
     *
     * @param taskId          当前任务ID（后继任务）
     * @param dependsOnTaskId 前置任务ID
     */
    void deleteByTaskIdAndDependsOnTaskId(Long taskId, Long dependsOnTaskId);

    /**
     * 删除某个任务作为后继任务时的所有依赖关系
     * <p>
     * 即删除“该任务依赖了哪些前置任务”的关系。
     * </p>
     *
     * @param taskId 当前任务ID（后继任务）
     */
    void deleteByTaskId(Long taskId);

    /**
     * 删除某个任务作为前置任务时的所有依赖关系
     * <p>
     * 即删除“有哪些任务依赖了该任务”的关系。
     * </p>
     *
     * @param dependsOnTaskId 前置任务ID
     */
    void deleteByDependsOnTaskId(Long dependsOnTaskId);
}