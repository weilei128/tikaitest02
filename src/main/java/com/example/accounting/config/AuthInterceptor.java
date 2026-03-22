package com.example.accounting.config;

import com.example.accounting.common.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

@Slf4j
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final String USER_ID_HEADER = "X-User-Id";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String userId = request.getHeader(USER_ID_HEADER);

        if (userId == null || userId.isEmpty()) {
            log.warn("请求缺少用户认证信息: {}", request.getRequestURI());
            throw new BusinessException(401, "用户未登录，请在请求头中添加 X-User-Id");
        }

        try {
            Long uid = Long.parseLong(userId);
            request.setAttribute("userId", uid);
            return true;
        } catch (NumberFormatException e) {
            throw new BusinessException(400, "无效的用户ID格式");
        }
    }
}
