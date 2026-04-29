package com.backend.dto;

import com.backend.entity.TeamMember.Role;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

// 团队功能：更新团队成员角色请求
@Data
public class UpdateTeamMemberRoleRequest {

    @NotNull(message = "角色不能为空")
    private Role role;
}
