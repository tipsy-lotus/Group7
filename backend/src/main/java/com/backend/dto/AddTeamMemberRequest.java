package com.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

/**
 * 团队功能：添加团队成员请求
 * 
 * 通过用户名搜索添加成员（精确匹配）
 */
@Data
public class AddTeamMemberRequest {

    /**
     * 用户名（精确检索）
     * - 必填
     * - 4-20 位，只允许字母、数字、下划线
     * - 精确匹配，需要输入完整用户名
     */
    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9_]{4,20}$", message = "用户名格式错误，只能包含字母、数字和下划线，长度 4-20")
    private String username;
}
