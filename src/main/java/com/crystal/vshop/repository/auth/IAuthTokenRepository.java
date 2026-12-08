package com.crystal.vshop.repository.auth;

/**
 * 认证令牌repository 接口（domain 定义、infrastructure 实现；Redis 登录态承载）
 */
public interface IAuthTokenRepository {

    /**
     * 保存访问令牌登录态（支持多端在线）
     *
     * @param userId        业务用户ID
     * @param accessToken   访问令牌
     * @param expireMinutes 有效期（分钟）
     */
    void saveAccessToken(String userId, String accessToken, long expireMinutes);

    /**
     * 保存刷新令牌白名单
     *
     * @param userId      业务用户ID
     * @param refreshToken 刷新令牌
     * @param expireDays  有效期（天）
     */
    void saveRefreshToken(String userId, String refreshToken, long expireDays);

    /**
     * 查询访问令牌对应的登录用户
     *
     * @return 业务用户ID；无登录态（未登录/已登出/被踢下线）返回 null
     */
    String queryUserIdByAccessToken(String accessToken);

    /**
     * 查询刷新令牌对应的用户
     *
     * @return 业务用户ID；不在白名单返回 null
     */
    String queryUserIdByRefreshToken(String refreshToken);

    /**
     * 删除访问令牌登录态（登出/踢下线）
     */
    void removeAccessToken(String userId, String accessToken);

    /**
     * 删除刷新令牌（旋转续期：旧值作废）
     */
    void removeRefreshToken(String userId, String refreshToken);

    /**
     * 登录失败计数 +1（Redis incr，超出阈值由业务服务判断）
     *
     * @param username   尝试标识（登录名/手机号）
     * @param lockMinutes 计数窗口与锁定时长（分钟）
     * @return 当前累计失败次数
     */
    long incrLoginFailCount(String username, long lockMinutes);

    /**
     * 清零登录失败计数（登录成功后调用）
     */
    void clearLoginFailCount(String username);

    /**
     * 查询当前累计失败次数
     */
    long queryLoginFailCount(String username);

    /**
     * 保存短信验证码
     *
     * @param phone   手机号
     * @param code    验证码
     * @param expireSeconds 有效期（秒）
     */
    void saveSmsCode(String phone, String code, long expireSeconds);

    /**
     * 查询短信验证码
     *
     * @return 验证码；已过期返回 null
     */
    String querySmsCode(String phone);

    /**
     * 短信发送频控（60 秒内仅允许发送一条）
     *
     * @return true = 本次允许发送（占位成功）；false = 触发频控
     */
    boolean tryAcquireSmsSendLimit(String phone);

    /**
     * 邮箱验证码发送频控（60 秒窗口，setNx 抢占）
     *
     * @return true = 本次允许发送（占位成功）；false = 触发频控
     */
    boolean tryAcquireEmailSendLimit(String email);

    /**
     * 保存邮箱验证码（Redis TTL）
     */
    void saveEmailCode(String email, String code, long expireSeconds);

    /**
     * 查询邮箱验证码
     *
     * @return 验证码；已过期返回 null
     */
    String queryEmailCode(String email);

    /**
     * 删除邮箱验证码（一次性消费，防重放）
     */
    void removeEmailCode(String email);

    /**
     * 保存扫码登录票据状态
     *
     * @param ticket  票据
     * @param value   状态值（WAITING / userId）
     * @param expireSeconds 有效期（秒）
     */
    void saveQrTicket(String ticket, String value, long expireSeconds);

    /**
     * 查询扫码票据状态
     *
     * @return WAITING（待扫）/ userId（已确认）/ null（过期或不存在）
     */
    String queryQrTicket(String ticket);

    /**
     * 确认扫码（写入确认用户，供电脑端轮询领取）
     */
    void confirmQrTicket(String ticket, String userId);

}
