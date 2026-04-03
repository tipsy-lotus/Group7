package com.backend.dto;

import lombok.*;

// 登录注册功能：登录

@Data
public class LoginRequest {
    private String username;
    private String password;
}
