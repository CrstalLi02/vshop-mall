package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.auth.IAuthTokenRepository;
import com.crystal.vshop.integration.redis.IRedisService;
import jakarta.annotation.Resource;
import org.apache.commons.codec.digest.DigestUtils;
import org.springframework.stereotype.Repository;

import java.util.concurrent.TimeUnit;

/**
 * 认证令牌repository 实现（登录态/刷新白名单/短信验证码/失败计数/扫码票据五类数据全部由 Redis 承载）
 * <p>
 * 经 IRedisService 统一封装（底层 Redisson）；令牌以 MD5 摘要作 Key 片段
 * （避免超长 JWT 直接进 Key），Value 存 userId。
 */
@Repository
public class AuthTokenRepository implements IAuthTokenRepository {

    /** 短信验证码 */
    private static final String KEY_SMS_CODE = "auth:sms:code:%s";

    /** 短信发送频控（60 秒） */
    private static final String KEY_SMS_LIMIT = "auth:sms:limit:%s";

    /** 邮箱验证码 */
    private static final String KEY_EMAIL_CODE = "auth:email:code:%s";

    /** 邮箱验证码发送频控（60 秒） */
    private static final String KEY_EMAIL_LIMIT = "auth:email:limit:%s";

    /** 登录失败计数 */
    private static final String KEY_LOGIN_FAIL = "auth:login:fail:%s";

    /** 扫码登录票据 */
    private static final String KEY_QR_TICKET = "auth:qr:%s";

    @Resource
    private IRedisService redisService;

    // ---------------- 令牌登录态 ----------------

    @Override
    public void saveAccessToken(String userId, String accessToken, long expireMinutes) {
        // Key 不含 userId 前缀：登出/校验时无 userId 上下文也能定位
        redisService.setValue(accessTokenKey(accessToken), userId, TimeUnit.MINUTES.toMillis(expireMinutes));
    }

    @Override
    public String queryUserIdByAccessToken(String accessToken) {
        return redisService.getValue(accessTokenKey(accessToken));
    }

    @Override
    public void removeAccessToken(String userId, String accessToken) {
        redisService.remove(accessTokenKey(accessToken));
    }

    @Override
    public void saveRefreshToken(String userId, String refreshToken, long expireDays) {
        redisService.setValue(refreshTokenKey(refreshToken), userId, TimeUnit.DAYS.toMillis(expireDays));
    }

    @Override
    public String queryUserIdByRefreshToken(String refreshToken) {
        return redisService.getValue(refreshTokenKey(refreshToken));
    }

    @Override
    public void removeRefreshToken(String userId, String refreshToken) {
        redisService.remove(refreshTokenKey(refreshToken));
    }

    // ---------------- 登录失败计数 ----------------

    @Override
    public long incrLoginFailCount(String attemptKey, long lockMinutes) {
        String key = String.format(KEY_LOGIN_FAIL, attemptKey);
        long count = redisService.incr(key);
        if (count == 1) {
            // 首次失败设置窗口 TTL，窗口内累计
            redisService.expire(key, lockMinutes, TimeUnit.MINUTES);
        }
        return count;
    }

    @Override
    public void clearLoginFailCount(String attemptKey) {
        redisService.remove(String.format(KEY_LOGIN_FAIL, attemptKey));
    }

    @Override
    public long queryLoginFailCount(String attemptKey) {
        String value = redisService.getValue(String.format(KEY_LOGIN_FAIL, attemptKey));
        return value == null ? 0 : Long.parseLong(value);
    }

    // ---------------- 短信验证码 ----------------

    @Override
    public boolean tryAcquireSmsSendLimit(String phone) {
        Boolean ok = redisService.setNx(String.format(KEY_SMS_LIMIT, phone), 60, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(ok);
    }

    @Override
    public void saveSmsCode(String phone, String code, long expireSeconds) {
        redisService.setValue(String.format(KEY_SMS_CODE, phone), code, TimeUnit.SECONDS.toMillis(expireSeconds));
    }

    @Override
    public String querySmsCode(String phone) {
        return redisService.getValue(String.format(KEY_SMS_CODE, phone));
    }

    // ---------------- 邮箱验证码 ----------------

    @Override
    public boolean tryAcquireEmailSendLimit(String email) {
        Boolean ok = redisService.setNx(String.format(KEY_EMAIL_LIMIT, email), 60, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(ok);
    }

    @Override
    public void saveEmailCode(String email, String code, long expireSeconds) {
        redisService.setValue(String.format(KEY_EMAIL_CODE, email), code, TimeUnit.SECONDS.toMillis(expireSeconds));
    }

    @Override
    public String queryEmailCode(String email) {
        return redisService.getValue(String.format(KEY_EMAIL_CODE, email));
    }

    @Override
    public void removeEmailCode(String email) {
        redisService.remove(String.format(KEY_EMAIL_CODE, email));
    }

    // ---------------- 扫码票据 ----------------

    @Override
    public void saveQrTicket(String ticket, String value, long expireSeconds) {
        redisService.setValue(String.format(KEY_QR_TICKET, ticket), value, TimeUnit.SECONDS.toMillis(expireSeconds));
    }

    @Override
    public String queryQrTicket(String ticket) {
        return redisService.getValue(String.format(KEY_QR_TICKET, ticket));
    }

    @Override
    public void confirmQrTicket(String ticket, String userId) {
        // 保留原 TTL 剩余时间：读剩余时长后按原时长覆盖 value
        String key = String.format(KEY_QR_TICKET, ticket);
        long remainSeconds = redisService.getExpire(key, TimeUnit.SECONDS);
        if (remainSeconds > 0) {
            redisService.setValue(key, userId, TimeUnit.SECONDS.toMillis(remainSeconds));
        } else {
            redisService.setValue(key, userId);
        }
    }

    // ---------------- 内部支撑 ----------------

    /**
     * 访问令牌 Key：无 userId 前缀（登出/校验时无 userId 上下文也能定位）
     */
    private String accessTokenKey(String accessToken) {
        return "auth:token:access:" + DigestUtils.md5Hex(accessToken);
    }

    private String refreshTokenKey(String refreshToken) {
        return "auth:token:refresh:" + DigestUtils.md5Hex(refreshToken);
    }

}
