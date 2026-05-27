package com.backend.service;

import com.backend.dto.LoginResponse;

public interface AuthService {
    void register(String username, String password);

    LoginResponse login(String username, String password);
}
