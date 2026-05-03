package com.backend.dto;

import com.backend.entity.TeamMember.Role;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

// 团队功能：获取团队成员列表响应
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TeamMemberResponse {
    private Long userId;
    private String username;
    private Role role;
}
