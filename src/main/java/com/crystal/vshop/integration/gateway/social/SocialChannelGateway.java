package com.crystal.vshop.integration.gateway.social;

/**
 * 社交渠道网关（infrastructure 内部 SPI，由 {@code SocialAuthGatewayRouter} 路由）
 * <p>
 * 每个实现类承接一个社交平台（platform 与 LoginTypeEnumVO.code 同源），
 * 渠道技术细节（SDK/OAuth 协议）收口在实现类内部。
 * 按配置条件装配：未配置的渠道不注册，Router 自动回落 Mock 约定。
 */
public interface SocialChannelGateway {

    /**
     * 本网关承接的社交平台标识（social_wechat / social_wechat_open / social_wechat_mp）
     */
    String platform();

    /**
     * 授权码换平台内唯一标识（openId）
     *
     * @return openId；授权失败返回 null
     */
    String exchangeOpenId(String socialCode);

    /**
     * 构建授权跳转地址（开放平台扫码/公众号网页授权需先引导用户）
     *
     * @return 授权地址；无需预取（如小程序）返回 null
     */
    String buildAuthorizeUrl(String redirectUri);

}
