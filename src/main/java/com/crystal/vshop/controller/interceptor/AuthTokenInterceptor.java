package com.crystal.vshop.controller.interceptor;

import com.crystal.vshop.service.auth.IAuthService;
import com.crystal.vshop.common.AuthContext;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 认证令牌拦截器（入站鉴权适配）
 * <p>
 * 双保险：JWT 验签/过期（TokenService）→ Redis 登录态（登出/踢下线立即失效）。
 * 校验通过后 userId 写入 AuthContext（ThreadLocal），供 case/service 层做用户隔离；
 * 请求结束 afterCompletion 强制清理，防止线程池复用导致的上下文泄漏。
 */
@Slf4j
@Component
public class AuthTokenInterceptor implements HandlerInterceptor {

    private static final String AUTH_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    @Resource
    private IAuthService authService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String authorization = request.getHeader(AUTH_HEADER);
        if (StringUtils.isBlank(authorization) || !authorization.startsWith(BEARER_PREFIX)) {
            writeUnauthorized(response, "缺少认证令牌");
            return false;
        }

        String accessToken = authorization.substring(BEARER_PREFIX.length());
        try {
            // 验签 + 过期 + Redis 登录态；无效抛 AppException
            String userId = authService.validateAccessToken(accessToken);
            AuthContext.setUserId(userId);
            log.debug("鉴权通过. userId={} uri={}", userId, request.getRequestURI());
            return true;
        } catch (Exception e) {
            writeUnauthorized(response, e.getMessage());
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 强制清理 ThreadLocal，防止线程池复用泄漏
        AuthContext.remove();
    }

    private void writeUnauthorized(HttpServletResponse response, String message) {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        try {
            response.getWriter().write("{\"code\":\"1008\",\"info\":\"" + (message == null ? "登录状态无效" : message) + "\",\"data\":null}");
        } catch (Exception e) {
            log.error("写 401 响应失败", e);
        }
    }

}
