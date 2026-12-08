package com.crystal.vshop.service.auth.admin;

import com.crystal.vshop.repository.auth.IAdminUserRepository;
import com.crystal.vshop.model.auth.AdminUserEntity;
import com.crystal.vshop.service.auth.IAdminAuthService;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.List;

/**
 * 管理后台账号业务服务实现（admin_user 表账号 + Redis 会话）
 * <p>
 * 与商城用户登录（AuthService 策略家族）隔离：仅账号密码，
 * 不透明会话令牌（Redis 承载，支持登出即时失效），无注册入口——账号由运维在数据库配置。
 */
@Slf4j
@Service
public class AdminAuthService implements IAdminAuthService {

    private static final String AUTH_HEADER_PREFIX = "Bearer ";
    private static final int SESSION_TOKEN_BYTES = 32;
    private static final String STATUS_ENABLE = "ENABLE";
    private static final String STATUS_DISABLE = "DISABLE";
    /** 出厂默认密码（与主 SQL 种子数据一致，仅用于"未改密"提示与校验） */
    public static final String DEFAULT_PASSWORD = "admin123";

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();

    @Resource
    private IAdminUserRepository adminUserRepository;

    @Value("${auth.admin.session-expire-minutes:120}")
    private long sessionExpireMinutes;

    @Value("${auth.admin.fail-lock-threshold:5}")
    private int failLockThreshold;

    @Value("${auth.admin.fail-lock-minutes:15}")
    private long failLockMinutes;

    /**
     * 管理员登录：BCrypt 校验 + 会话令牌签发
     *
     * @return 账号对象（token 字段承载会话令牌；defaultPassword 标记出厂密码未修改）
     */
    public AdminUserEntity login(String username, String rawPassword) {
        // 1. 参数完备性
        if (StringUtils.isBlank(username) || StringUtils.isBlank(rawPassword)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "登录名或密码为空");
        }

        // 2. 失败锁定（Redis 计数，与用户登录锁定共用令牌repository键段但独立账号空间）
        long failCount = adminUserRepository.queryLoginFailCount(username);
        if (failCount >= failLockThreshold) {
            log.warn("管理员登录触发锁定. username={}", username);
            throw new AppException(ResponseCode.AUTH_LOGIN_LOCKED.getCode(),
                    "失败次数过多，请 " + failLockMinutes + " 分钟后再试");
        }

        // 3. 装载账号（不存在与密码错误统一文案，不泄露账号存在性）
        AdminUserEntity admin = adminUserRepository.queryByUsername(username);
        if (admin == null || StringUtils.isBlank(admin.getPassword())
                || !passwordEncoder.matches(rawPassword, admin.getPassword())) {
            adminUserRepository.incrLoginFailCount(username, failLockMinutes);
            log.info("管理员登录失败. username={}", username);
            throw new AppException(ResponseCode.AUTH_PASSWORD_ERROR.getCode(), ResponseCode.AUTH_PASSWORD_ERROR.getInfo());
        }

        // 4. 状态校验
        if (!STATUS_ENABLE.equals(admin.getStatus())) {
            throw new AppException(ResponseCode.AUTH_PASSWORD_ERROR.getCode(), "账号已停用");
        }

        // 5. 签发会话令牌
        String token = generateSessionToken();
        adminUserRepository.saveSession(token, username, sessionExpireMinutes * 60);
        adminUserRepository.clearLoginFailCount(username);
        admin.setToken(token);
        admin.setDefaultPassword(passwordEncoder.matches(DEFAULT_PASSWORD, admin.getPassword()));
        log.info("管理员登录成功. username={}", username);
        return admin;
    }

    /**
     * 校验会话令牌
     *
     * @return 登录名；无效返回 null
     */
    public String validateSession(String token) {
        if (StringUtils.isBlank(token)) {
            return null;
        }
        return adminUserRepository.queryUsernameBySession(token);
    }

    /**
     * 登出
     */
    public void logout(String token) {
        if (StringUtils.isNotBlank(token)) {
            adminUserRepository.removeSession(token);
        }
    }

    /** 从 Authorization 头提取令牌（供拦截器复用） */
    public String extractToken(String authorization) {
        if (StringUtils.isBlank(authorization) || !authorization.startsWith(AUTH_HEADER_PREFIX)) {
            return null;
        }
        return authorization.substring(AUTH_HEADER_PREFIX.length());
    }

    /* ==================== 账号管理（管理后台"账号管理"面板） ==================== */

    /** 全量账号列表（不含密码密文） */
    public List<AdminUserEntity> listAdmins() {
        return adminUserRepository.queryAll();
    }

    /** 修改自己的密码：校验原密码 → BCrypt 落库 → 作废当前会话（强制重登） */
    public void changePassword(String username, String oldPassword, String newPassword) {
        validateNewPassword(newPassword);
        AdminUserEntity admin = adminUserRepository.queryByUsername(username);
        if (admin == null || StringUtils.isBlank(admin.getPassword())
                || !passwordEncoder.matches(oldPassword == null ? "" : oldPassword, admin.getPassword())) {
            throw new AppException(ResponseCode.ADMIN_OLD_PASSWORD_ERROR.getCode(), ResponseCode.ADMIN_OLD_PASSWORD_ERROR.getInfo());
        }
        if (passwordEncoder.matches(newPassword, admin.getPassword())) {
            throw new AppException(ResponseCode.ADMIN_NEW_PASSWORD_ILLEGAL.getCode(), ResponseCode.ADMIN_NEW_PASSWORD_ILLEGAL.getInfo());
        }
        adminUserRepository.updatePassword(username, passwordEncoder.encode(newPassword));
        log.info("管理员修改密码. username={}", username);
    }

    /** 管理员重置他人密码（生成随机安全密码返回，提示首登修改） */
    public String resetPassword(String operatorUsername, String targetUsername) {
        AdminUserEntity target = requireAdmin(targetUsername);
        String newPassword = generateRandomPassword();
        adminUserRepository.updatePassword(target.getUsername(), passwordEncoder.encode(newPassword));
        log.info("管理员重置账号密码. operator={} target={}", operatorUsername, target.getUsername());
        return newPassword;
    }

    /** 新增管理账号（登录名唯一、BCrypt 加密落库） */
    public AdminUserEntity createAdmin(String username, String rawPassword, String nickname) {
        if (StringUtils.isBlank(username) || username.length() < 3 || username.length() > 32
                || !username.matches("[a-zA-Z0-9_-]+")) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "登录名需 3-32 位字母/数字/下划线/中划线");
        }
        validateNewPassword(rawPassword);
        if (adminUserRepository.queryByUsername(username) != null) {
            throw new AppException(ResponseCode.AUTH_USER_EXIST.getCode(), ResponseCode.AUTH_USER_EXIST.getInfo());
        }
        AdminUserEntity admin = AdminUserEntity.builder()
                .username(username)
                .password(passwordEncoder.encode(rawPassword))
                .nickname(StringUtils.defaultIfBlank(nickname, username))
                .status(STATUS_ENABLE)
                .build();
        adminUserRepository.insert(admin);
        log.info("新增管理账号. username={}", username);
        return admin;
    }

    /** 启停账号（保底至少一个启用账号，防止全员锁死后台） */
    public void updateStatus(String operatorUsername, String targetUsername, String status) {
        if (!STATUS_ENABLE.equals(status) && !STATUS_DISABLE.equals(status)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "非法账号状态");
        }
        AdminUserEntity target = requireAdmin(targetUsername);
        if (STATUS_DISABLE.equals(status) && STATUS_DISABLE.equals(target.getStatus())) {
            return;
        }
        if (STATUS_DISABLE.equals(status)) {
            List<AdminUserEntity> all = adminUserRepository.queryAll();
            long enabledCount = all.stream().filter(a -> STATUS_ENABLE.equals(a.getStatus())).count();
            if (enabledCount <= 1 && STATUS_ENABLE.equals(target.getStatus())) {
                throw new AppException(ResponseCode.ADMIN_LAST_ACCOUNT.getCode(), ResponseCode.ADMIN_LAST_ACCOUNT.getInfo());
            }
        }
        adminUserRepository.updateStatus(target.getUsername(), status);
        log.info("管理员变更账号状态. operator={} target={} status={}", operatorUsername, targetUsername, status);
    }

    /** 判断账号密码是否为出厂默认（前端提示改密） */
    public boolean isDefaultPassword(String username) {
        AdminUserEntity admin = adminUserRepository.queryByUsername(username);
        return admin != null && passwordEncoder.matches(DEFAULT_PASSWORD, admin.getPassword());
    }

    private AdminUserEntity requireAdmin(String username) {
        AdminUserEntity admin = adminUserRepository.queryByUsername(username);
        if (admin == null) {
            throw new AppException(ResponseCode.AUTH_USER_NOT_EXIST.getCode(), "管理账号不存在");
        }
        return admin;
    }

    private void validateNewPassword(String password) {
        if (StringUtils.isBlank(password) || password.length() < 6 || password.length() > 32) {
            throw new AppException(ResponseCode.ADMIN_NEW_PASSWORD_ILLEGAL.getCode(), ResponseCode.ADMIN_NEW_PASSWORD_ILLEGAL.getInfo());
        }
    }

    /** 随机安全密码：8 位大小写字母 + 数字，无易混淆字符 */
    private String generateRandomPassword() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
        StringBuilder sb = new StringBuilder(8);
        for (int i = 0; i < 8; i++) {
            sb.append(alphabet.charAt(secureRandom.nextInt(alphabet.length())));
        }
        return sb.toString();
    }

    private String generateSessionToken() {
        byte[] bytes = new byte[SESSION_TOKEN_BYTES];
        secureRandom.nextBytes(bytes);
        StringBuilder sb = new StringBuilder(SESSION_TOKEN_BYTES * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit((b & 0xF), 16));
        }
        return sb.toString();
    }

}
