package com.backend.service.impl;

import java.lang.reflect.Field;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import com.backend.dto.LoginResponse;
import com.backend.entity.User;
import com.backend.exception.BadRequestException;
import com.backend.exception.BusinessException;
import com.backend.exception.ConflictException;
import com.backend.exception.UnauthorizedException;
import com.backend.repository.UserRepository;
import com.backend.service.AuthService;
import com.backend.util.JwtUtil;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public void register(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BadRequestException("用户名和密码不能为空");
        }

        // 1. 校验用户名
        if (!username.matches("^[a-zA-Z0-9_]{4,20}$")) {
            throw new BadRequestException("用户名格式错误，只能包含字母、数字、下划线，长度4-20");
        }

        // 2. 校验密码
        if (!password.matches("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{6,}$")) {
            throw new BadRequestException("密码必须包含字母和数字且不少于6位");
        }

        // 3. 查重
        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("用户名已存在");
        }

        // 4. 加密
        String hashed = passwordEncoder.encode(password);

        // 5. 保存
        User user = new User(username, hashed);
        userRepository.save(user);
    }

    @Override
    public LoginResponse login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BadRequestException("用户名和密码不能为空");
        }

        // 1. 查用户
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("用户名或密码错误"));

        // 2. 校验密码
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new UnauthorizedException("用户名或密码错误");
        }

        // 3. 生成JWT
        String token = jwtUtil.generateToken(user.getId());

        // 4. 返回结果
        LoginResponse response = new LoginResponse();
        try {
            Field tokenField = LoginResponse.class.getDeclaredField("token");
            tokenField.setAccessible(true);
            tokenField.set(response, token);

            Field userIdField = LoginResponse.class.getDeclaredField("userId");
            userIdField.setAccessible(true);
            userIdField.set(response, user.getId());

            Field usernameField = LoginResponse.class.getDeclaredField("username");
            usernameField.setAccessible(true);
            usernameField.set(response, user.getUsername());
        } catch (ReflectiveOperationException e) {
            throw new BusinessException(500, "构建登录响应失败");
        }
        return response;
    }
}