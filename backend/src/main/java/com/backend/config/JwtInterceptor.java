package com.backend.config;

import com.backend.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

// 拦截器，在请求进入controller模块之前，验证其是否携带合法的JWT token

@Component
public class JwtInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    public JwtInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    // 验证函数
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        // OPTIONS请求直接放行，避免跨域预检请求被拦截导致前端无法访问接口
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 读取请求头
        String authHeader = request.getHeader("Authorization");

        // 判断是否为空
        if (authHeader == null || authHeader.isBlank()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            // 手动构造错误返回信息，下同
            response.getWriter().write("{\"code\":401,\"message\":\"未提供Token\",\"data\":null}");
            return false;
        }

        // 判断是否以"Bearer "开头
        if (!authHeader.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"Token格式错误\",\"data\":null}");
            return false;
        }

        // 提取token
        String token = authHeader.substring(7);

        // 调用JwtUtil校验token
        if (!jwtUtil.isTokenValid(token) || jwtUtil.isTokenExpired(token)) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":401,\"message\":\"Token无效或已过期\",\"data\":null}");
            return false;
        }

        // 解析用户id，放入request，供controller使用
        Long userId = jwtUtil.getUserIdFromToken(token);
        request.setAttribute("userId", userId);

        return true;
    }
}
