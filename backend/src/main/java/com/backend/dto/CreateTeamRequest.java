package com.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

// 团队功能：创建团队请求
@Data
public class CreateTeamRequest {

    @NotBlank(message = "团队名称不能为空")
    @Size(min = 2, max = 50, message = "团队名称长度必须在 2 到 50 个字符之间")
    private String name;

    @Size(max = 500, message = "团队描述长度不能超过 500 个字符")
    private String description;
}
