package com.backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import com.backend.service.AuthService;
import com.backend.dto.LoginResponse;
import com.backend.dto.RegisterRequest;
import com.backend.dto.LoginRequest;
import com.backend.common.Result;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    // 注册
    @PostMapping("/register")
    public Result<Void> register(@RequestBody RegisterRequest req) {
        authService.register(req.getUsername(), req.getPassword());
        return Result.<Void>success("注册成功", null);
    }

    // 登录
    @PostMapping("/login")
    public Result<LoginResponse> login(@RequestBody LoginRequest req) {
        LoginResponse res = authService.login(req.getUsername(), req.getPassword());
        return Result.success("登录成功", res);
    }
}
