package com.backend.service;

public interface AuthService {
    void register(String username, String password);
    LoginResponse login(String username, String password);
}