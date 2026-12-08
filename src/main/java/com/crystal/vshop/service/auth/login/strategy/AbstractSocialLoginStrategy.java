package com.crystal.vshop.service.auth.login.strategy;

import com.crystal.vshop.integration.auth.ISocialAuthAdapter;
import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.model.auth.vo.UserStatusEnumVO;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.security.SecureRandom;

/**
 * 社交登录策略抽象基类（模板方法二级收口）
 * <p>
 * 各社交平台（GitHub/开放平台扫码/公众号网页授权）的公共流程：
 * 授权码 → ISocialAuthAdapter 换平台唯一标识 → 查绑定用户；
 * 未绑定自动注册并绑定（授权即登录，同扫码登录 confirmQrScan 的自动注册模式）。
 * 平台差异全部下沉到 infrastructure 适配层网关，本层只按 platform() 路由。
 * 新增社交平台 = 一个子类（声明 platform 与 loginType），零流程改动。
 */
@Slf4j
public abstract class AbstractSocialLoginStrategy extends AbstractLoginStrategy {

    @Resource
    protected ISocialAuthAdapter socialAuthAdapter;

    private static final int USER_ID_LENGTH = 12;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    protected UserModel doVerify(LoginCommandEntity command) {
        // 1. 参数完备性
        if (StringUtils.isBlank(command.getSocialCode())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "社交授权码为空");
        }

        // 2. 授权码换平台唯一标识（适配层隔离 OAuth 细节）
        String openId = socialAuthAdapter.exchangeOpenId(platform(), command.getSocialCode());
        if (StringUtils.isBlank(openId)) {
            recordFail(command, null, "社交授权失败");
            throw new AppException(ResponseCode.AUTH_SOCIAL_AUTH_FAIL.getCode(), ResponseCode.AUTH_SOCIAL_AUTH_FAIL.getInfo());
        }

        // 3. 查绑定用户；未绑定自动注册并绑定（社交授权即登录）
        UserModel user = userRepository.queryBySocialOpenId(platform(), openId);
        if (user == null) {
            log.info("社交用户首次登录，自动注册. platform={} openId={}", platform(), openId);
            user = autoRegisterAndBind(openId);
        }

        recordSuccess(command, user);
        return user;
    }

    @Override
    protected String attemptKey(LoginCommandEntity command) {
        return StringUtils.defaultString(command.getSocialCode());
    }

    /**
     * 首次社交登录自动开通账号并绑定（授权即登录）
     * <p>
     * 用户名取 openId 摘要保证唯一（platform 前缀隔离）；密码随机
     * （社交登录无密码凭据，可后续改密）；昵称「平台名_标识尾号」。
     * 与扫码登录 confirmQrScan 的自动注册模式保持一致。
     */
    private UserModel autoRegisterAndBind(String openId) {
        String username = usernamePrefix() + sha1Hex(openId).substring(0, 12);
        UserModel created = UserModel.builder()
                .userId(generateUserId())
                .username(username)
                .password(passwordEncoder.encode(java.util.UUID.randomUUID().toString()))
                .nickname(platformLabel() + "用户_" + StringUtils.right(openId, 4))
                .status(UserStatusEnumVO.NORMAL)
                .build();
        userRepository.createUser(created);
        userRepository.bindSocialAccount(created.getUserId(), platform(), openId);
        log.info("社交用户注册并绑定完成. platform={} userId={} username={}", platform(), created.getUserId(), username);
        return created;
    }

    /**
     * 自动注册用户名前缀（platform 前缀隔离命名空间）
     */
    private String usernamePrefix() {
        return switch (platform()) {
            case "social_github" -> "gh_";
            case "social_wechat_mp", "social_wechat_open" -> "wx_";
            default -> platform().replace("social_", "") + "_";
        };
    }

    /**
     * 平台展示名（自动注册昵称用）
     */
    private String platformLabel() {
        return switch (platform()) {
            case "social_github" -> "GitHub";
            case "social_wechat_mp", "social_wechat_open" -> "微信";
            default -> platform().replace("social_", "");
        };
    }

    /** 12 位随机业务用户ID（数字字母），同 AuthService.generateUserId */
    private String generateUserId() {
        String chars = "0123456789abcdefghijklmnopqrstuvwxyz";
        StringBuilder sb = new StringBuilder(USER_ID_LENGTH);
        for (int i = 0; i < USER_ID_LENGTH; i++) {
            sb.append(chars.charAt(secureRandom.nextInt(chars.length())));
        }
        return sb.toString();
    }

    /** openId 摘要（用户名唯一后缀），同 AuthService.sha1Hex */
    private String sha1Hex(String value) {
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

    /**
     * 本策略对应的社交平台标识（与 LoginTypeEnumVO.code 同源）
     */
    protected abstract String platform();

}
