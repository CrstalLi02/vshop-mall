package com.crystal.vshop.controller;

import com.crystal.vshop.dto.AuthLoginRequestDTO;
import com.crystal.vshop.common.response.Response;
import com.crystal.vshop.model.auth.AdminUserEntity;
import com.crystal.vshop.service.auth.IAdminAuthService;
import com.crystal.vshop.common.enums.ResponseCode;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.crystal.vshop.controller.interceptor.AdminTokenInterceptor;
import java.util.List;
import java.util.Map;

/**
 * 管理端登录入站适配器（admin_user 表账号，与商城用户登录隔离）
 * <p>
 * admin-login 免登录（登录前置）；admin-me / admin-logout 由 AdminTokenInterceptor 校验管理会话。
 */
@Slf4j
@RestController
@CrossOrigin
@RequestMapping("/api/v1/auth")
public class AdminAuthController {

    @Resource
    private IAdminAuthService adminAuthService;

    /**
     * 管理员登录（账号密码，数据库 admin_user 配置）
     * <p>
     * 调试：POST /api/v1/auth/admin-login {"username":"admin","password":"admin123"}
     * <p>
     * data.defaultPassword=true 表示仍在使用出厂密码（admin123），前端提示尽快修改。
     */
    @PostMapping("/admin-login")
    public Response<Map<String, Object>> adminLogin(@RequestBody AuthLoginRequestDTO requestDTO) {
        try {
            AdminUserEntity admin = adminAuthService.login(requestDTO.getUsername(), requestDTO.getPassword());
            return Response.<Map<String, Object>>builder()
                    .code(ResponseCode.SUCCESS.getCode())
                    .info(ResponseCode.SUCCESS.getInfo())
                    .data(Map.of(
                            "accessToken", admin.getToken(),
                            "username", admin.getUsername(),
                            "nickname", admin.getNickname() == null ? admin.getUsername() : admin.getNickname(),
                            "defaultPassword", admin.isDefaultPassword()))
                    .build();
        } catch (Exception e) {
            log.info("管理员登录失败. username={}", requestDTO.getUsername());
            return buildErrorResponse(e);
        }
    }

    /**
     * 当前管理会话信息（前端登录门恢复用）
     */
    @GetMapping("/admin-me")
    public Response<Map<String, Object>> adminMe(HttpServletRequest request) {
        String username = (String) request.getAttribute(AdminTokenInterceptor.ATTR_ADMIN_USERNAME);
        boolean defaultPwd = username != null && adminAuthService.isDefaultPassword(username);
        return Response.<Map<String, Object>>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(Map.of("username", username == null ? "" : username,
                        "defaultPassword", defaultPwd))
                .build();
    }

    /**
     * 管理员登出（会话即时失效）
     */
    @PostMapping("/admin-logout")
    public Response<Boolean> adminLogout(HttpServletRequest request) {
        String token = adminAuthService.extractToken(request.getHeader("Authorization"));
        adminAuthService.logout(token);
        return Response.<Boolean>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(Boolean.TRUE)
                .build();
    }

    /* ==================== 账号管理（均需管理会话） ==================== */

    /** 账号列表（不含密码密文） */
    @GetMapping("/admin-list")
    public Response<List<Map<String, Object>>> adminList() {
        List<Map<String, Object>> list = adminAuthService.listAdmins().stream()
                .map(a -> Map.<String, Object>of(
                        "username", a.getUsername(),
                        "nickname", a.getNickname() == null ? "" : a.getNickname(),
                        "status", a.getStatus(),
                        "defaultPassword", adminAuthService.isDefaultPassword(a.getUsername()),
                        "createTime", a.getCreateTime() == null ? "" : a.getCreateTime().toString()))
                .toList();
        return Response.<List<Map<String, Object>>>builder()
                .code(ResponseCode.SUCCESS.getCode()).info(ResponseCode.SUCCESS.getInfo())
                .data(list).build();
    }

    /** 修改自己的密码（校验原密码；成功后当前会话作废需重登） */
    @PostMapping("/admin-password")
    public Response<Boolean> adminChangePassword(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String username = (String) request.getAttribute(AdminTokenInterceptor.ATTR_ADMIN_USERNAME);
            adminAuthService.changePassword(username, body.get("oldPassword"), body.get("newPassword"));
            String token = adminAuthService.extractToken(request.getHeader("Authorization"));
            if (token != null) {
                adminAuthService.logout(token);
            }
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode()).info("密码已修改，请重新登录").data(Boolean.TRUE).build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /** 新增管理账号 */
    @PostMapping("/admin-create")
    public Response<Boolean> adminCreate(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String operator = (String) request.getAttribute(AdminTokenInterceptor.ATTR_ADMIN_USERNAME);
            adminAuthService.createAdmin(body.get("username"), body.get("password"), body.get("nickname"));
            log.info("管理端新增账号. operator={}", operator);
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode()).info(ResponseCode.SUCCESS.getInfo()).data(Boolean.TRUE).build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /** 启停管理账号 */
    @PostMapping("/admin-status")
    public Response<Boolean> adminStatus(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String operator = (String) request.getAttribute(AdminTokenInterceptor.ATTR_ADMIN_USERNAME);
            adminAuthService.updateStatus(operator, body.get("username"), body.get("status"));
            return Response.<Boolean>builder()
                    .code(ResponseCode.SUCCESS.getCode()).info(ResponseCode.SUCCESS.getInfo()).data(Boolean.TRUE).build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    /** 重置账号密码（随机安全密码，返回一次） */
    @PostMapping("/admin-reset")
    public Response<String> adminReset(@RequestBody Map<String, String> body, HttpServletRequest request) {
        try {
            String operator = (String) request.getAttribute(AdminTokenInterceptor.ATTR_ADMIN_USERNAME);
            String newPassword = adminAuthService.resetPassword(operator, body.get("username"));
            return Response.<String>builder()
                    .code(ResponseCode.SUCCESS.getCode()).info("密码已重置").data(newPassword).build();
        } catch (Exception e) {
            return buildErrorResponse(e);
        }
    }

    private <T> Response<T> buildErrorResponse(Exception e) {
        if (e instanceof com.crystal.vshop.common.exception.AppException appException) {
            return Response.<T>builder()
                    .code(appException.getCode())
                    .info(appException.getInfo())
                    .build();
        }
        log.error("管理端登录接口异常", e);
        return Response.<T>builder()
                .code(ResponseCode.UN_ERROR.getCode())
                .info(ResponseCode.UN_ERROR.getInfo())
                .build();
    }

}
