package com.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

// 团队功能：添加团队成员请求
@Data
public class AddTeamMemberRequest {

    @NotNull(message = "用户ID不能为空")
    private Long userId;
}
