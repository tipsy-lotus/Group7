package com.backend.dto;

import com.backend.entity.TeamMember.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// 团队功能：获取我的团队列表响应
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MyTeamResponse {
    private Long teamId;
    private String teamName;
    private Role role;
}
