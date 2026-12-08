package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.auth.IAdminUserRepository;
import com.crystal.vshop.model.auth.AdminUserEntity;
import com.crystal.vshop.mapper.AdminUserMapper;
import com.crystal.vshop.entity.AdminUserPO;
import com.crystal.vshop.integration.redis.IRedisService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 管理后台账号repository 实现（admin_user 表 + Redis 会话/失败计数）
 * <p>
 * 会话 Key：auth:admin:session:{token} → username；失败计数：auth:admin:login:fail:{username}。
 * 复用 IRedisService 通用能力层（工程约定：不单独建场景 RedisDAO）。
 */
@Slf4j
@Repository
public class AdminUserRepository implements IAdminUserRepository {

    /** 管理会话令牌 */
    private static final String KEY_ADMIN_SESSION = "auth:admin:session:%s";

    /** 管理员登录失败计数 */
    private static final String KEY_ADMIN_LOGIN_FAIL = "auth:admin:login:fail:%s";

    @Resource
    private AdminUserMapper adminUserMapper;

    @Resource
    private IRedisService redisService;

    @Override
    public AdminUserEntity queryByUsername(String username) {
        AdminUserPO po = adminUserMapper.queryByUsername(username);
        if (po == null) {
            return null;
        }
        return AdminUserEntity.builder()
                .id(po.getId())
                .username(po.getUsername())
                .password(po.getPassword())
                .nickname(po.getNickname())
                .status(po.getStatus())
                .build();
    }

    @Override
    public void saveSession(String token, String username, long expireSeconds) {
        redisService.setValue(sessionKey(token), username, TimeUnit.SECONDS.toMillis(expireSeconds));
    }

    @Override
    public List<AdminUserEntity> queryAll() {
        return adminUserMapper.queryAll().stream()
                .map(po -> AdminUserEntity.builder()
                        .id(po.getId())
                        .username(po.getUsername())
                        .nickname(po.getNickname())
                        .status(po.getStatus())
                        .createTime(po.getCreateTime())
                        .build())
                .toList();
    }

    @Override
    public void insert(AdminUserEntity admin) {
        adminUserMapper.insert(AdminUserPO.builder()
                .username(admin.getUsername())
                .password(admin.getPassword())
                .nickname(admin.getNickname())
                .status(admin.getStatus())
                .build());
    }

    @Override
    public void updatePassword(String username, String bcryptPassword) {
        adminUserMapper.updatePassword(username, bcryptPassword);
    }

    @Override
    public void updateStatus(String username, String status) {
        adminUserMapper.updateStatus(username, status);
    }

    @Override
    public String queryUsernameBySession(String token) {
        return redisService.getValue(sessionKey(token));
    }

    @Override
    public void removeSession(String token) {
        redisService.remove(sessionKey(token));
    }

    @Override
    public long incrLoginFailCount(String username, long lockMinutes) {
        String key = String.format(KEY_ADMIN_LOGIN_FAIL, username);
        long count = redisService.incr(key);
        if (count == 1) {
            redisService.expire(key, lockMinutes, TimeUnit.MINUTES);
        }
        return count;
    }

    @Override
    public void clearLoginFailCount(String username) {
        redisService.remove(String.format(KEY_ADMIN_LOGIN_FAIL, username));
    }

    @Override
    public long queryLoginFailCount(String username) {
        // Redisson 存取以 String 承载，避免泛型直取 Long 的类型转换异常
        Object count = redisService.getValue(String.format(KEY_ADMIN_LOGIN_FAIL, username));
        return count == null ? 0L : Long.parseLong(String.valueOf(count));
    }

    private String sessionKey(String token) {
        return String.format(KEY_ADMIN_SESSION, token);
    }

}
