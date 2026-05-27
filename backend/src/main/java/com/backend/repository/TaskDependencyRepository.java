package com.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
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
     * 检查某个任务是否被其他任务依赖
     * <p>
     * 用于删除任务前判断该任务是否仍作为其他任务的前置任务。
     * </p>
     *
     * @param dependsOnTaskId 前置任务ID
     * @return 是否存在后继依赖
     */
    boolean existsByDependsOnTaskId(Long dependsOnTaskId);

    /**
     * 检查某个任务是否存在未完成的前置任务
     * <p>
     * 用于限制任务不能在前置任务未完成时被修改为DONE状态。
     * </p>
     *
     * @param taskId 当前任务ID（后继任务）
     * @return 是否存在未完成前置任务
     */
    @Query("""
            select count(td) > 0
            from TaskDependency td
            join Task t on td.dependsOnTaskId = t.id
            where td.taskId = :taskId
              and t.status <> com.backend.entity.Task.TaskStatus.DONE
            """)
    boolean existsUnfinishedPredecessor(@Param("taskId") Long taskId);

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