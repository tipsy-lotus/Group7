package com.backend.dto;

import lombok.*;

// 登录注册功能：登录响应
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private Long userId;
    private String username;
}
