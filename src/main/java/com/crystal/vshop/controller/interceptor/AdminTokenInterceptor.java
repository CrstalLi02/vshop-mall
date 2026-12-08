package com.crystal.vshop.controller.interceptor;

import com.crystal.vshop.service.auth.IAdminAuthService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理端令牌拦截器（管理后台专用鉴权）
 * <p>
 * 与用户拦截器（AuthTokenInterceptor）分层：管理接口仅接受 admin_user 会话令牌
 * （Redis 承载），普通商城用户令牌一律 401——管理操作与用户身份完全隔离。
 * 校验通过后 username 写入请求属性（adminUsername）供 Controller 取用。
 */
@Slf4j
@Component
public class AdminTokenInterceptor implements HandlerInterceptor {

    private static final String AUTH_HEADER = "Authorization";

    public static final String ATTR_ADMIN_USERNAME = "adminUsername";

    @Resource
    private IAdminAuthService adminAuthService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 特例：/product/page 游客可逛（all=false），仅管理侧全量查询（all=true）要求管理会话
        if ("/api/v1/product/page".equals(request.getRequestURI())
                && !"true".equals(request.getParameter("all"))) {
            return true;
        }

        String token = adminAuthService.extractToken(request.getHeader(AUTH_HEADER));
        String username = adminAuthService.validateSession(token);
        if (username == null) {
            writeUnauthorized(response);
            return false;
        }
        request.setAttribute(ATTR_ADMIN_USERNAME, username);
        log.debug("管理端鉴权通过. admin={} uri={}", username, request.getRequestURI());
        return true;
    }

    private void writeUnauthorized(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        try {
            response.getWriter().write("{\"code\":\"1008\",\"info\":\"管理员登录状态无效\",\"data\":null}");
        } catch (Exception e) {
            log.error("写管理端 401 响应失败", e);
        }
    }

}
