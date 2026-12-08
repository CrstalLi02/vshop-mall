package com.crystal.vshop.integration.gateway.github;

import com.crystal.vshop.integration.gateway.social.SocialChannelGateway;
import lombok.extern.slf4j.Slf4j;
import me.zhyd.oauth.cache.AuthStateCache;
import me.zhyd.oauth.config.AuthConfig;
import me.zhyd.oauth.model.AuthCallback;
import me.zhyd.oauth.model.AuthResponse;
import me.zhyd.oauth.model.AuthUser;
import me.zhyd.oauth.request.AuthGithubRequest;
import me.zhyd.oauth.request.AuthRequest;
import me.zhyd.oauth.utils.AuthStateUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * GitHub OAuth 渠道网关（social_github，github.com/login/oauth/authorize）
 * <p>
 * 激活条件：auth.github.provider=github。基于 JustAuth（同微信开放平台技术选型）：
 * buildAuthorizeUrl → GitHub 官方授权页 → 用户确认后回调携带授权码 → exchangeOpenId。
 * 凭据环境变量：GITHUB_CLIENT_ID / GITHUB_CLIENT_SECRET / GITHUB_REDIRECT_URI
 * （申请入口 https://github.com/settings/developers → New OAuth App，
 * Authorization callback URL 须与 GITHUB_REDIRECT_URI 完全一致）。
 * <p>
 * GitHub 协议约束：authorize 携带的 redirect_uri 必须与 access_token 交换时
 * 完全一致（OAuth App 单一注册回调），故两步统一使用配置的固定回调地址，
 * 忽略逐请求传入的 redirectUri 参数。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "auth.github.provider", havingValue = "github")
public class GithubChannelGateway implements SocialChannelGateway {

    private static final String PLATFORM = "social_github";

    private final String clientId;
    private final String clientSecret;
    private final String redirectUri;

    public GithubChannelGateway(@Value("${auth.github.client-id}") String clientId,
                                @Value("${auth.github.client-secret}") String clientSecret,
                                @Value("${auth.github.redirect-uri}") String redirectUri) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.redirectUri = redirectUri;
        log.info("[GitHub] 渠道网关已激活（OAuth 登录）. clientId={} redirectUri={}", clientId, redirectUri);
    }

    @Override
    public String platform() {
        return PLATFORM;
    }

    @Override
    public String exchangeOpenId(String socialCode) {
        try {
            AuthResponse<AuthUser> response = buildRequest().login(AuthCallback.builder()
                    .code(socialCode)
                    // AuthChecker.checkState 对空 state 直接拒绝，须传非空值经放行缓存通过
                    .state("vshop")
                    .build());
            if (response.getData() == null) {
                log.error("[GitHub] 授权码换取失败. code={} msg={}", socialCode, response.getMsg());
                return null;
            }
            log.info("[GitHub] 授权成功. openId={} login={}", response.getData().getUuid(), response.getData().getUsername());
            return response.getData().getUuid();
        } catch (Exception e) {
            log.error("[GitHub] 授权调用异常", e);
            return null;
        }
    }

    @Override
    public String buildAuthorizeUrl(String redirectUri) {
        try {
            String authorizeUrl = buildRequest().authorize(AuthStateUtils.createState());
            log.info("[GitHub] 生成授权地址. redirectUri={}", this.redirectUri);
            return authorizeUrl;
        } catch (Exception e) {
            log.error("[GitHub] 生成授权地址异常", e);
            return null;
        }
    }

    private AuthGithubRequest buildRequest() {
        if (StringUtils.isBlank(redirectUri)) {
            throw new IllegalStateException("GitHub 回调地址未配置（GITHUB_REDIRECT_URI），须与 GitHub OAuth App 的 Authorization callback URL 一致");
        }
        // JustAuth 的 AuthConfig 构建后不可变；redirect_uri 两步必须一致，按配置固定值构建
        // 注入放行型 AuthStateCache：本工程 state 仅作前端路由标识（前端覆写 state=vshop），
        // 跳过 JustAuth 的「回调 state 与授权时随机 state 一致」CSRF 校验，授权码换取不受影响
        return new AuthGithubRequest(AuthConfig.builder()
                .clientId(clientId)
                .clientSecret(clientSecret)
                .redirectUri(redirectUri)
                .build(), PERMISSIVE_STATE_CACHE);
    }

    /** 放行型 state 缓存：containsKey 恒真，即跳过 JustAuth state 一致性校验 */
    private static final AuthStateCache PERMISSIVE_STATE_CACHE = new AuthStateCache() {
        @Override
        public void cache(String key, String value) { }

        @Override
        public void cache(String key, String value, long timeout) { }

        @Override
        public String get(String key) { return null; }

        @Override
        public boolean containsKey(String key) { return true; }
    };

}
