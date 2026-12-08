package com.crystal.vshop.integration.gateway.social;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 社交渠道路由器（gateway 内部路由能力，组合模式）
 * <p>
 * 按 platform 路由到已装配的真实渠道网关（Spring List 注入自动收集）；
 * 平台未配置真实网关时回落 {@link MockSocialAuthGateway}（mock:{openId} 约定），
 * 保证 dev 环境零配置可用、生产按配置逐渠道启用。
 * <p>
 * 职责边界：只做 gateway 层内部渠道路由，不感知service 层 port 接口；
 * 业务适配由 {@code adapter.port.social.DefaultSocialAuthAdapter} 委托本路由器完成
 * （同 repository 适配 dao 的分层方式）。
 */
@Slf4j
@Component
public class SocialAuthGatewayRouter {

    /** platform → 真实渠道网关 */
    private final Map<String, SocialChannelGateway> channelMap;

    private final MockSocialAuthGateway mockGateway;

    public SocialAuthGatewayRouter(List<SocialChannelGateway> channels, MockSocialAuthGateway mockGateway) {
        this.mockGateway = mockGateway;
        this.channelMap = channels.stream()
                .collect(Collectors.toMap(SocialChannelGateway::platform, Function.identity()));
        log.info("社交渠道路由器装配完成. realChannels={} fallback=Mock", channelMap.keySet());
    }

    /**
     * 授权码换平台内唯一标识（openId），按渠道路由，未配置回落 Mock
     */
    public String exchangeOpenId(String platform, String socialCode) {
        SocialChannelGateway gateway = channelMap.get(platform);
        if (gateway != null) {
            return gateway.exchangeOpenId(socialCode);
        }
        return mockGateway.exchangeOpenId(platform, socialCode);
    }

    /**
     * 构建授权跳转地址，按渠道路由，未配置回落 Mock
     */
    public String buildAuthorizeUrl(String platform, String redirectUri) {
        SocialChannelGateway gateway = channelMap.get(platform);
        if (gateway != null) {
            return gateway.buildAuthorizeUrl(redirectUri);
        }
        return mockGateway.buildAuthorizeUrl(platform, redirectUri);
    }

}
