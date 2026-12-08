package com.crystal.vshop.service.auth;

import com.crystal.vshop.model.auth.AdminUserEntity;

import java.util.List;

/**
 * 管理后台账号业务服务接口（admin_user 表账号 + Redis 会话）
 * <p>
 * 与商城用户登录（IAuthService 策略家族）隔离：仅账号密码，
 * 不透明会话令牌（Redis 承载，支持登出即时失效），无注册入口——账号由运维在数据库配置。
 * 实现见 {@link com.crystal.vshop.service.auth.admin.AdminAuthService}。
 */
public interface IAdminAuthService {

    /**
     * 管理员登录：BCrypt 校验 + 会话令牌签发
     *
     * @return 账号对象（token 字段承载会话令牌；defaultPassword 标记出厂密码未修改）
     */
    AdminUserEntity login(String username, String rawPassword);

    /**
     * 校验会话令牌
     *
     * @return 登录名；无效返回 null
     */
    String validateSession(String token);

    /**
     * 登出（作废会话令牌）
     */
    void logout(String token);

    /** 从 Authorization 头提取令牌（供拦截器复用） */
    String extractToken(String authorization);

    /** 全量账号列表（不含密码密文） */
    List<AdminUserEntity> listAdmins();

    /** 修改自己的密码：校验原密码 → BCrypt 落库 → 作废当前会话（强制重登） */
    void changePassword(String username, String oldPassword, String newPassword);

    /** 管理员重置他人密码（生成随机安全密码返回，提示首登修改） */
    String resetPassword(String operatorUsername, String targetUsername);

    /** 新增管理账号（登录名唯一、BCrypt 加密落库） */
    AdminUserEntity createAdmin(String username, String rawPassword, String nickname);

    /** 启停账号（保底至少一个启用账号，防止全员锁死后台） */
    void updateStatus(String operatorUsername, String targetUsername, String status);

    /** 判断账号密码是否为出厂默认（前端提示改密） */
    boolean isDefaultPassword(String username);

}
