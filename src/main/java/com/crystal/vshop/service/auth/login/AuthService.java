package com.crystal.vshop.service.auth.login;

import com.crystal.vshop.integration.auth.ISmsSendAdapter;
import com.crystal.vshop.integration.auth.ISocialAuthAdapter;
import com.crystal.vshop.integration.auth.IWechatPortalAdapter;
import com.crystal.vshop.repository.auth.IAuthTokenRepository;
import com.crystal.vshop.repository.auth.IUserRepository;
import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.AuthTokenEntity;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.model.auth.QrLoginTicketEntity;
import com.crystal.vshop.model.auth.RegisterCommandEntity;
import com.crystal.vshop.model.auth.UserEntity;
import com.crystal.vshop.model.auth.vo.LoginTypeEnumVO;
import com.crystal.vshop.model.auth.vo.UserStatusEnumVO;
import com.crystal.vshop.service.auth.IAuthService;
import com.crystal.vshop.service.auth.login.factory.LoginStrategyFactory;
import com.crystal.vshop.service.auth.token.TokenService;
import com.crystal.vshop.integration.mail.IMailSendAdapter;
import com.crystal.vshop.model.mail.MailMessageEntity;
import com.crystal.vshop.model.mail.vo.MailSceneEnumVO;
import com.crystal.vshop.service.mail.IMailTemplateService;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

/**
 * 认证业务服务实现
 * <p>
 * 登录校验走策略工厂路由（策略模式）；注册/发码/用户信息为轻量业务能力，
 * 不做流程编排。令牌能力统一委托 {@link TokenService}。
 */
@Slf4j
@Service
public class AuthService implements IAuthService {

    /** 业务用户ID长度（随机生成，与自增主键解耦） */
    private static final int USER_ID_LENGTH = 12;

    /** 短信验证码有效期（秒） */
    private static final long SMS_CODE_EXPIRE_SECONDS = 300;

    /** 邮箱验证码有效期（秒，与短信对齐） */
    private static final long EMAIL_CODE_EXPIRE_SECONDS = 300;

    /** 邮箱格式（宽松校验：本地段@域名） */
    private static final String EMAIL_PATTERN = "^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$";

    /** 短信发送频控窗口（秒） */
    private static final long SMS_SEND_LIMIT_SECONDS = 60;

    /** 扫码登录票据有效期（秒，与带参二维码有效期对齐） */
    private static final long QR_TICKET_EXPIRE_SECONDS = 300;

    /** 公众号社交平台标识（扫码确认绑定的 user_social_binding 平台键） */
    private static final String SOCIAL_PLATFORM_WECHAT_MP = "social_wechat_mp";

    private final LoginStrategyFactory loginStrategyFactory;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();

    @Resource
    private IUserRepository userRepository;

    @Resource
    private IAuthTokenRepository authTokenRepository;

    @Resource
    private ISmsSendAdapter smsSendAdapter;

    @Resource
    private ISocialAuthAdapter socialAuthAdapter;

    @Resource
    private IWechatPortalAdapter wechatPortalAdapter;

    @Resource
    private TokenService tokenService;

    @Resource
    private IMailTemplateService mailTemplateService;

    @Resource
    private IMailSendAdapter mailSendAdapter;

    public AuthService(LoginStrategyFactory loginStrategyFactory) {
        this.loginStrategyFactory = loginStrategyFactory;
    }

    @Override
    public UserModel verifyIdentity(LoginCommandEntity command) {
        LoginTypeEnumVO loginType = LoginTypeEnumVO.matches(command.getLoginType());
        if (loginType == null) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "不支持的登录方式：" + command.getLoginType());
        }
        return loginStrategyFactory.apply(loginType, command);
    }

    @Override
    public String register(RegisterCommandEntity command) {
        // 1. 参数完备性
        if (StringUtils.isBlank(command.getUsername()) || StringUtils.isBlank(command.getPassword())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "登录名或密码为空");
        }
        if (command.getPassword().length() < 6) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "密码长度不足 6 位");
        }

        // 2. 用户名唯一校验
        if (userRepository.queryByUsername(command.getUsername()) != null) {
            throw new AppException(ResponseCode.AUTH_USER_EXIST.getCode(), ResponseCode.AUTH_USER_EXIST.getInfo());
        }

        // 3. BCrypt 加密 + 创建
        UserModel user = UserModel.builder()
                .userId(generateUserId())
                .username(command.getUsername())
                .password(passwordEncoder.encode(command.getPassword()))
                .nickname(StringUtils.defaultIfBlank(command.getNickname(), command.getUsername()))
                .phone(StringUtils.trimToNull(command.getPhone()))
                .status(UserStatusEnumVO.NORMAL)
                .build();
        String userId = userRepository.createUser(user);
        log.info("用户注册完成. userId={} username={}", userId, command.getUsername());
        return userId;
    }

    @Override
    public void sendSmsCode(String phone) {
        if (StringUtils.isBlank(phone)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "手机号为空");
        }
        // 60 秒频控
        if (!authTokenRepository.tryAcquireSmsSendLimit(phone)) {
            throw new AppException(ResponseCode.AUTH_SMS_SEND_LIMIT.getCode(), ResponseCode.AUTH_SMS_SEND_LIMIT.getInfo());
        }
        // 6 位数字验证码，Redis 5 分钟有效；实际发送经短信适配层
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        authTokenRepository.saveSmsCode(phone, code, SMS_CODE_EXPIRE_SECONDS);
        smsSendAdapter.sendSmsCode(phone, code);
        log.info("短信验证码发送完成. phone={}", phone);
    }

    @Override
    public void sendEmailCode(String email) {
        if (StringUtils.isBlank(email) || !email.trim().matches(EMAIL_PATTERN)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "邮箱格式不正确");
        }
        String box = email.trim();
        // 60 秒频控（与短信同构，Redis setNx 抢占）
        if (!authTokenRepository.tryAcquireEmailSendLimit(box)) {
            throw new AppException(ResponseCode.AUTH_EMAIL_SEND_LIMIT.getCode(), ResponseCode.AUTH_EMAIL_SEND_LIMIT.getInfo());
        }
        // 6 位数字验证码，Redis 5 分钟有效；发送经标准邮件模板（EMAIL_CODE 场景）+ 邮件网关
        String code = String.format("%06d", secureRandom.nextInt(1_000_000));
        authTokenRepository.saveEmailCode(box, code, EMAIL_CODE_EXPIRE_SECONDS);
        MailMessageEntity message = mailTemplateService.render(
                MailSceneEnumVO.EMAIL_CODE,
                "邮箱验证码（5 分钟内有效）",
                "邮箱验证码",
                "您正在绑定/变更收件邮箱。请使用以下验证码完成校验：\n\n" + code
                        + "\n\n验证码 5 分钟内有效，请勿泄露给他人。",
                java.util.Map.of("有效期", "5 分钟", "用途", "收件邮箱绑定校验"),
                null, null);
        mailSendAdapter.send(box, message.getSubject(), message.getHtml());
        log.info("邮箱验证码发送完成. email={}", box);
    }

    @Override
    public void verifyEmailCode(String email, String code) {
        if (StringUtils.isBlank(email) || StringUtils.isBlank(code)) {
            throw new AppException(ResponseCode.AUTH_EMAIL_CODE_ERROR.getCode(), ResponseCode.AUTH_EMAIL_CODE_ERROR.getInfo());
        }
        String box = email.trim();
        String saved = authTokenRepository.queryEmailCode(box);
        // 一次性消费：无论比对成败都删除（防重放/防爆破重试同一码）
        authTokenRepository.removeEmailCode(box);
        if (saved == null || !saved.equals(code.trim())) {
            throw new AppException(ResponseCode.AUTH_EMAIL_CODE_ERROR.getCode(), ResponseCode.AUTH_EMAIL_CODE_ERROR.getInfo());
        }
        log.info("邮箱验证码校验通过. email={}", box);
    }

    @Override
    public String buildSocialAuthorizeUrl(String platform, String redirectUri) {
        if (StringUtils.isBlank(platform)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "社交平台标识为空");
        }
        String authorizeUrl = socialAuthAdapter.buildAuthorizeUrl(platform, redirectUri);
        if (authorizeUrl == null) {
            log.info("社交平台未配置授权地址. platform={}", platform);
        }
        return authorizeUrl;
    }

    @Override
    public void bindSocial(String userId, String platform, String socialCode) {
        // 1. 参数完备性（userId 由登录态 AuthContext 下发，不可伪造）
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(platform) || StringUtils.isBlank(socialCode)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "绑定参数为空");
        }
        // 2. 授权码换平台唯一标识（适配层隔离 OAuth 细节；mock 环境约定 mock:{openId}）
        String openId = socialAuthAdapter.exchangeOpenId(platform, socialCode);
        if (StringUtils.isBlank(openId)) {
            log.info("社交绑定授权失败. userId={} platform={}", userId, platform);
            throw new AppException(ResponseCode.AUTH_SOCIAL_AUTH_FAIL.getCode(), ResponseCode.AUTH_SOCIAL_AUTH_FAIL.getInfo());
        }
        // 3. 建立绑定关系（platform+open_id 唯一约束，重复绑定幂等放行）
        userRepository.bindSocialAccount(userId, platform, openId);
    }

    @Override
    public QrLoginTicketEntity createQrLoginTicket() {
        // 1. 票据生成 + 状态机初始化（WAITING 待确认，与二维码有效期对齐）
        String ticket = java.util.UUID.randomUUID().toString().replace("-", "");
        authTokenRepository.saveQrTicket(ticket, "WAITING", QR_TICKET_EXPIRE_SECONDS);

        // 2. 公众号带参临时二维码（scene 即 ticket，扫码事件回推确认）
        String qrUrl = wechatPortalAdapter.createTempQrCode(ticket, (int) QR_TICKET_EXPIRE_SECONDS);
        log.info("扫码登录二维码创建. ticket={} qrUrl={}", ticket, qrUrl);
        return QrLoginTicketEntity.builder().ticket(ticket).qrUrl(qrUrl).build();
    }

    @Override
    public void confirmQrScan(String sceneStr, String openId) {
        if (StringUtils.isBlank(sceneStr) || StringUtils.isBlank(openId)) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "扫码确认参数为空");
        }

        // 1. 票据有效性前置检查（过期静默忽略，扫码事件无需回执错误）
        if (StringUtils.isBlank(authTokenRepository.queryQrTicket(sceneStr))) {
            log.info("扫码确认票据过期，忽略. ticket={} openId={}", sceneStr, openId);
            return;
        }

        // 2. openId 定位用户（social_wechat_mp 绑定关系）；未绑定自动注册（扫码即登录）
        UserModel user = userRepository.queryBySocialOpenId(SOCIAL_PLATFORM_WECHAT_MP, openId);
        if (user == null) {
            log.info("扫码用户首次登录，自动注册. openId={}", openId);
            // 用户名取 openId 摘要保证唯一；密码随机（扫码登录无密码凭据，可后续改密）
            String username = "wx_" + sha1Hex(openId).substring(0, 12);
            UserModel created = UserModel.builder()
                    .userId(generateUserId())
                    .username(username)
                    .password(passwordEncoder.encode(java.util.UUID.randomUUID().toString()))
                    .nickname("微信用户_" + StringUtils.right(openId, 4))
                    .status(UserStatusEnumVO.NORMAL)
                    .build();
            userRepository.createUser(created);
            userRepository.bindSocialAccount(created.getUserId(), SOCIAL_PLATFORM_WECHAT_MP, openId);
            user = created;
            log.info("扫码用户注册并绑定完成. userId={} username={}", created.getUserId(), username);
        }

        // 3. 票据确认：PC 轮询 loginType=qrcode 读到 userId 即签发令牌
        authTokenRepository.confirmQrTicket(sceneStr, user.getUserId());
        log.info("扫码确认完成. ticket={} userId={}", sceneStr, user.getUserId());
    }

    private UserModel loadUser(String userId) {
        UserModel user = userRepository.queryByUserId(userId);
        if (user == null) {
            throw new AppException(ResponseCode.AUTH_USER_NOT_EXIST.getCode(), ResponseCode.AUTH_USER_NOT_EXIST.getInfo());
        }
        return user;
    }

    /** openId 摘要（用户名唯一后缀） */    private String sha1Hex(String value) {
        try {
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 摘要异常", e);
        }
    }

    @Override
    public UserEntity userInfo(String userId) {
        UserModel user = userRepository.queryByUserId(userId);
        if (user == null) {
            throw new AppException(ResponseCode.AUTH_TOKEN_INVALID.getCode(), ResponseCode.AUTH_TOKEN_INVALID.getInfo());
        }
        return UserEntity.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .nickname(user.getNickname())
                .phone(maskPhone(user.getPhone()))
                .status(user.getStatus())
                .build();
    }

    @Override
    public AuthTokenEntity issueToken(UserModel user) {
        return tokenService.issueToken(user);
    }

    @Override
    public AuthTokenEntity refreshToken(String refreshToken) {
        return tokenService.refreshToken(refreshToken);
    }

    @Override
    public void logout(String accessToken) {
        tokenService.logout(accessToken);
    }

    @Override
    public String validateAccessToken(String accessToken) {
        return tokenService.validateAccessToken(accessToken);
    }

    // ---------------- 内部支撑 ----------------

    /**
     * 12 位随机业务用户ID（数字字母）
     */
    private String generateUserId() {
        String chars = "0123456789abcdefghijklmnopqrstuvwxyz";
        StringBuilder sb = new StringBuilder(USER_ID_LENGTH);
        for (int i = 0; i < USER_ID_LENGTH; i++) {
            sb.append(chars.charAt(secureRandom.nextInt(chars.length())));
        }
        return sb.toString();
    }

    /**
     * 手机号脱敏：138****8000
     */
    private String maskPhone(String phone) {
        if (StringUtils.isBlank(phone) || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

}
