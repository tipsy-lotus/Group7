package com.backend.dto;

import lombok.*;

// 登录注册功能：注册
@Data
public class RegisterRequest {
    private String username;
    private String password;
}
