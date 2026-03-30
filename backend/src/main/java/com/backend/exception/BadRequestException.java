package com.backend.exception;

// 处理参数错误、业务规则校验失败
// 错误码为400

/*
 * 用户名格式错误
 * 密码格式错误
 * 截止时间不能是过去
 */

public class BadRequestException extends BusinessException {

    public BadRequestException(String message) {
        super(400, message);
    }
}
