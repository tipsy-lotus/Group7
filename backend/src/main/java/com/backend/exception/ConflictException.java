package com.backend.exception;

// 处理冲突异常
// 错误码为409

/*
 * 用户名已存在
 * 任务名称已存在
 */

public class ConflictException extends BusinessException {

    public ConflictException(String message) {
        super(409, message);
    }
}
