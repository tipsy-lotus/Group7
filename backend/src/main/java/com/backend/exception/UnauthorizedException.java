package com.backend.exception;

// 处理未登录、登录和认证失败的异常
// 错误码为401

/*
 * 用户名或密码错误
 * token无效或过期
 */

public class UnauthorizedException extends BusinessException {

    public UnauthorizedException(String message) {
        super(401, message);
    }
}
