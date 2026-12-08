package com.crystal.vshop.integration.gateway.wechat;

import com.crystal.vshop.integration.gateway.social.SocialChannelGateway;
import lombok.extern.slf4j.Slf4j;
import me.zhyd.oauth.config.AuthConfig;
import me.zhyd.oauth.model.AuthCallback;
import me.zhyd.oauth.model.AuthResponse;
import me.zhyd.oauth.model.AuthUser;
import me.zhyd.oauth.request.AuthRequest;
import me.zhyd.oauth.request.AuthWeChatMpRequest;
import me.zhyd.oauth.utils.AuthStateUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 微信公众号网页授权渠道网关（social_wechat_mp，H5 snsapi_userinfo）
 * <p>
 * 激活条件：auth.wechat.mp.provider=wx。基于 JustAuth（对齐 ruoyi 同款技术选型）：
 * 公众号内打开 H5 → buildAuthorizeUrl 生成授权页地址 → 用户同意后回调携带授权码
 * → exchangeOpenId 换 openId。
 * 凭据环境变量：WECHAT_MP_APP_ID / WECHAT_MP_APP_SECRET。
 * <p>
 * 说明：JustAuth 的 AuthConfig 构建后不可变，且回调地址逐请求可能不同，
 * 故保留凭据、按需重建轻量 AuthRequest。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "auth.wechat.mp.provider", havingValue = "wx")
public class WechatMpChannelGateway implements SocialChannelGateway {

    private static final String PLATFORM = "social_wechat_mp";

    private final String appId;
    private final String appSecret;

    public WechatMpChannelGateway(@Value("${auth.wechat.mp.app-id}") String appId,
                                  @Value("${auth.wechat.mp.app-secret}") String appSecret) {
        this.appId = appId;
        this.appSecret = appSecret;
        log.info("[微信公众号] 渠道网关已激活（网页授权 snsapi_userinfo）. appId={}", appId);
    }

    @Override
    public String platform() {
        return PLATFORM;
    }

    @Override
    public String exchangeOpenId(String socialCode) {
        try {
            AuthResponse<AuthUser> response = buildRequest(null).login(AuthCallback.builder()
                    .code(socialCode)
                    .state("")
                    .build());
            if (response.getData() == null) {
                log.error("[微信公众号] 授权码换取失败. code={} msg={}", socialCode, response.getMsg());
                return null;
            }
            log.info("[微信公众号] 网页授权成功. openId={}", response.getData().getUuid());
            return response.getData().getUuid();
        } catch (Exception e) {
            log.error("[微信公众号] 授权调用异常", e);
            return null;
        }
    }

    @Override
    public String buildAuthorizeUrl(String redirectUri) {
        try {
            String authorizeUrl = buildRequest(redirectUri).authorize(AuthStateUtils.createState());
            log.info("[微信公众号] 生成网页授权地址. redirectUri={}", redirectUri);
            return authorizeUrl;
        } catch (Exception e) {
            log.error("[微信公众号] 生成授权地址异常", e);
            return null;
        }
    }

    private AuthRequest buildRequest(String redirectUri) {
        AuthConfig.AuthConfigBuilder builder = AuthConfig.builder()
                .clientId(appId)
                .clientSecret(appSecret);
        if (StringUtils.isNotBlank(redirectUri)) {
            builder.redirectUri(redirectUri);
        }
        return new AuthWeChatMpRequest(builder.build());
    }

}
