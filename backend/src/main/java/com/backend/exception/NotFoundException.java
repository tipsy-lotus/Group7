package com.backend.exception;

// 处理资源不存在的异常
// 错误码为404

/*
 * 用户不存在
 * 任务不存在
 */

public class NotFoundException extends BusinessException {

    public NotFoundException(String message) {
        super(404, message);
    }
}
