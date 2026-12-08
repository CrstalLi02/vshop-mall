package com.crystal.vshop.service.auth;

import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.model.auth.QrLoginTicketEntity;
import com.crystal.vshop.model.auth.RegisterCommandEntity;
import com.crystal.vshop.model.auth.UserEntity;

/**
 * 认证业务服务接口
 * <p>
 * 轻量能力（注册/发码/用户信息）由 trigger 直接调用；登录主流程
 * 由 flow 层 wrench 策略树编排，仅经由本接口的 verifyIdentity 进入策略路由。
 */
public interface IAuthService {

    /**
     * 身份校验（统一登录入口）：按 loginType 路由登录策略，校验凭据
     *
     * @return 用户模型
     */
    UserModel verifyIdentity(LoginCommandEntity command);

    /**
     * 注册用户（用户名唯一校验 + BCrypt 加密 + 创建）
     *
     * @return 业务用户ID
     */
    String register(RegisterCommandEntity command);

    /**
     * 发送短信验证码（60s 频控，验证码 Redis 5 分钟有效）
     */
    void sendSmsCode(String phone);

    /**
     * 发送邮箱验证码（标准邮件模板 EMAIL_CODE 场景；60s 频控，验证码 Redis 5 分钟有效）
     */
    void sendEmailCode(String email);

    /**
     * 校验邮箱验证码（一次性消费：比对后即删，防重放）
     *
     * @param email 邮箱
     * @param code  用户提交的验证码
     */
    void verifyEmailCode(String email, String code);

    /**
     * 查询用户安全视图（剥离凭据）
     */
    UserEntity userInfo(String userId);

    /**
     * 签发双令牌（校验凭据通过后调用）
     */
    AuthTokenEntity issueToken(UserModel user);

    /**
     * 构建社交授权跳转地址（开放平台扫码 / 公众号网页授权需先引导用户授权）
     *
     * @param platform    社交平台标识（social_wechat_open / social_wechat_mp）
     * @param redirectUri 授权完成后的回调地址
     * @return 授权跳转地址；平台未配置返回 null
     */
    String buildSocialAuthorizeUrl(String platform, String redirectUri);

    /**
     * 绑定社交账号（登录态）：授权码换 openId 后建立 user_social_binding 绑定关系，
     * platform + open_id 唯一约束幂等（重复绑定放行）。
     *
     * @param userId     当前登录用户（AuthContext 下发，不可由请求参数伪造）
     * @param platform   社交平台标识（social_wechat_open / social_wechat_mp 等）
     * @param socialCode 社交授权码（mock 环境约定 mock:{openId}）
     */
    void bindSocial(String userId, String platform, String socialCode);

    /**
     * 创建扫码登录二维码（票据写入 Redis 状态机 WAITING，5 分钟有效；
     * 经公众号带参二维码能力生成 scene=ticket 的临时二维码）
     *
     * @return 票据 + 二维码链接（PC 前端渲染二维码，凭 ticket 轮询登录）
     */
    QrLoginTicketEntity createQrLoginTicket();

    /**
     * 扫码确认（微信门户事件回调）：scene 票据 → 确认用户写入票据状态机
     * <p>
     * openId 已绑定（social_wechat_mp）直接确认；未绑定自动注册并建立绑定
     * （扫码即登录，测试号联调无绑定引导页）；票据过期静默忽略。
     *
     * @param sceneStr 场景值（扫码登录票据）
     * @param openId   扫码用户公众号 openId
     */
    void confirmQrScan(String sceneStr, String openId);

    /**
     * 刷新令牌（旋转续期：旧 refresh 作废，签发新令牌对）
     */
    AuthTokenEntity refreshToken(String refreshToken);

    /**
     * 登出（删除当前访问令牌登录态与刷新令牌白名单）
     */
    void logout(String accessToken);

    /**
     * 校验访问令牌（拦截器调用）：验签 + 过期 + Redis 登录态
     *
     * @return 业务用户ID；无效抛 AppException（TOKEN_EXPIRED / TOKEN_INVALID）
     */
    String validateAccessToken(String accessToken);

}
