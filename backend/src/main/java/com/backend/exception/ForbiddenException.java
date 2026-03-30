package com.backend.exception;

// 处理权限不足的异常
// 错误码为403

/*
 * 无权访问别人的任务
 * 无权修改别人的任务
 * 无权删除别人的任务
 */

public class ForbiddenException extends BusinessException {

    public ForbiddenException(String message) {
        super(403, message);
    }
}
