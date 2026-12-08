package com.crystal.vshop.integration.auth;

/**
 * 社交平台授权适配层（domain 定义、infrastructure 实现）
 * <p>
 * 隔离各社交平台的 OAuth 协议差异（微信小程序 code2Session、公众号网页授权等），
 * 业务只关心"授权码 → 平台内唯一标识"这一契约。
 */
public interface ISocialAuthAdapter {

    /**
     * 通过社交平台授权码换取平台内唯一标识
     *
     * @param platform   平台标识（social_wechat / social_wechat_open / social_wechat_mp）
     * @param socialCode 授权码
     * @return 平台内唯一标识（openId），授权失败返回 null
     */
    String exchangeOpenId(String platform, String socialCode);

    /**
     * 构建授权跳转地址（开放平台扫码 / 公众号网页授权场景，前端先取 URL 引导用户授权）
     *
     * @param platform    平台标识
     * @param redirectUri 授权完成后的回调地址
     * @return 授权跳转地址；平台未配置或无需预取 URL（如小程序）返回 null
     */
    String buildAuthorizeUrl(String platform, String redirectUri);

}
