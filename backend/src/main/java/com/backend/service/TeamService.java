package com.backend.service;

import com.backend.dto.TeamResponse;

/**
 * 团队管理业务接口
 */
public interface TeamService {

    /**
     * 创建团队
     * 
     * 步骤：
     * 1. 参数校验
     * 2. 检查团队名称是否重复
     * 3. 检查用户是否存在
     * 4. 保存团队
     * 5. 将创建者添加为Owner
     * 
     * @param userId      创建者用户ID（自动成为Owner）
     * @param teamName    团队名称
     * @param description 团队描述（可选）
     * @return 新建的团队信息
     * @throws com.backend.exception.BadRequestException 参数不合法
     * @throws com.backend.exception.ConflictException   团队名称已存在
     * @throws com.backend.exception.NotFoundException   用户不存在
     */
    TeamResponse createTeam(Long userId, String teamName, String description);
}
