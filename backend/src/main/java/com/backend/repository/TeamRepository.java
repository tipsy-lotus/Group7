package com.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.backend.entity.Team;

/**
 * 团队数据访问层
 */
@Repository
public interface TeamRepository extends JpaRepository<Team, Long> {

    /**
     * 根据团队名称查找团队
     *
     * @param name 团队名称
     * @return 团队（可能为空）
     */
    Optional<Team> findByName(String name);

    /**
     * 根据拥有者ID查找团队列表
     *
     * @param ownerId 拥有者用户ID
     * @return 团队列表
     */
    List<Team> findByOwnerId(Long ownerId);

    /**
     * 检查团队名称是否存在
     *
     * @param name 团队名称
     * @return 是否存在
     */
    boolean existsByName(String name);
}