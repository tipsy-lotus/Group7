package com.backend.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.backend.repository.UserRepository;
import com.backend.service.AuthService;
import com.backend.entity.User;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;
    private UserRepository userRepository;

    @Override
    public void register(String username, String password) {
        // 1. 校验用户名
        if (!username.matches("^[a-zA-Z0-9_]{4,20}$")) {
            throw new RuntimeException("用户名格式错误，只能包含字母、数字、下划线，长度4-20");
        }

        // 2. 校验密码
        if (!password.matches("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{6,}$")) {
            throw new RuntimeException("密码必须包含字母和数字且不少于6位");
        }

        // 3. 查重
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("用户名已存在");
        }

        // 4. 加密
        String hashed = passwordEncoder.encode(password);

        // 5. 保存
        User user = new User(username, hashed);
        userRepository.save(user);
    }

    @Override
    public LoginResponse login(String username, String password) {
        // Implementation for user login
        return null;
    }
}