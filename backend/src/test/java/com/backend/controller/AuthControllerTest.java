package com.backend.controller;

import com.backend.config.JwtInterceptor;
import com.backend.dto.LoginRequest;
import com.backend.dto.LoginResponse;
import com.backend.dto.RegisterRequest;
import com.backend.exception.ConflictException;
import com.backend.exception.UnauthorizedException;
import com.backend.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtInterceptor jwtInterceptor;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("Lab1回归 - 用户注册成功")
    void register_WithValidRequest_ShouldReturnSuccess() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("lab4_user01");
        request.setPassword("abc123456");

        doNothing().when(authService).register(eq("lab4_user01"), eq("abc123456"));

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    @DisplayName("Lab1回归 - 重复用户名注册失败")
    void register_WithDuplicateUsername_ShouldReturn409() throws Exception {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("lab4_user01");
        request.setPassword("abc123456");

        doThrow(new ConflictException("用户名已存在"))
                .when(authService).register(eq("lab4_user01"), eq("abc123456"));

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("用户名已存在"));
    }

    @Test
    @DisplayName("Lab1回归 - 用户登录成功并返回Token")
    void login_WithValidCredentials_ShouldReturnToken() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsername("lab4_user01");
        request.setPassword("abc123456");

        LoginResponse response = new LoginResponse("mock-token", 1L, "lab4_user01");

        when(authService.login(eq("lab4_user01"), eq("abc123456")))
                .thenReturn(response);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.token").value("mock-token"))
                .andExpect(jsonPath("$.data.userId").value(1))
                .andExpect(jsonPath("$.data.username").value("lab4_user01"));
    }

    @Test
    @DisplayName("Lab1回归 - 密码错误登录失败")
    void login_WithWrongPassword_ShouldReturn401() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setUsername("lab4_user01");
        request.setPassword("wrong123");

        when(authService.login(eq("lab4_user01"), eq("wrong123")))
                .thenThrow(new UnauthorizedException("用户名或密码错误"));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("用户名或密码错误"));
    }
}