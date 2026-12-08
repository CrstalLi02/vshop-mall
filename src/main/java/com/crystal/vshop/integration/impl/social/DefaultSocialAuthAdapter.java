package com.crystal.vshop.integration.impl.social;

import com.crystal.vshop.integration.auth.ISocialAuthAdapter;
import com.crystal.vshop.integration.gateway.social.SocialAuthGatewayRouter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 社交授权业务适配器（ISocialAuthAdapter 唯一实现）
 * <p>
 * 分层方式与 repository 适配 dao 一致：本类只做业务 port → gateway 路由能力的委托适配，
 * 渠道路由与 Mock 回落逻辑全部收口在 {@link SocialAuthGatewayRouter}。
 * 常驻装配：Router 内部按配置自动路由真实渠道/回落 Mock。
 */
@Slf4j
@Component
public class DefaultSocialAuthAdapter implements ISocialAuthAdapter {

    private final SocialAuthGatewayRouter socialAuthGatewayRouter;

    public DefaultSocialAuthAdapter(SocialAuthGatewayRouter socialAuthGatewayRouter) {
        this.socialAuthGatewayRouter = socialAuthGatewayRouter;
    }

    @Override
    public String exchangeOpenId(String platform, String socialCode) {
        return socialAuthGatewayRouter.exchangeOpenId(platform, socialCode);
    }

    @Override
    public String buildAuthorizeUrl(String platform, String redirectUri) {
        return socialAuthGatewayRouter.buildAuthorizeUrl(platform, redirectUri);
    }

}
