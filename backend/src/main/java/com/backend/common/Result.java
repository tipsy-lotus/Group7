package com.backend.common;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor

// 按接口文档格式定义统一返回类

public class Result<T> {

    // 状态码
    private Integer code;
    /*
     * - 400：请求参数错误
     * - 401：未认证或 Token 无效
     * - 403：无权限（如操作他人任务）
     * - 404：资源不存在
     * - 409：冲突（如用户名已存在）
     * - 500：服务器内部错误
     */

    // 消息
    private String message;

    // 数据
    private T data;

    // 成功
    public static <T> Result<T> success(T data) {
        return new Result<>(0, "success", data);
    }

    public static <T> Result<T> success(String message, T data) {
        return new Result<>(0, message, data);
    }

    // 失败
    public static <T> Result<T> error(Integer code, String message) {
        return new Result<>(code, message, null);
    }
}
