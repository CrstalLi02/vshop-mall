package com.crystal.vshop.service.auth.login.strategy;

import com.crystal.vshop.model.auth.vo.LoginTypeEnumVO;
import org.springframework.stereotype.Component;

/**
 * GitHub OAuth 登录策略（PC 网站应用，github.com/login/oauth/authorize）
 * <p>
 * 平台标识 social_github；流程与微信开放平台扫码同构：前端先经
 * buildAuthorizeUrl（/api/v1/auth/social-auth-url?platform=social_github）
 * 获取 GitHub 授权页地址，用户确认后回调携带授权码（code）登录。
 * 平台差异（授权 URL 组装、access_token 交换、用户唯一标识）全部下沉
 * 到 infrastructure 适配层网关 GithubChannelGateway。
 */
@Component
public class SocialGithubLoginStrategy extends AbstractSocialLoginStrategy {

    private static final String PLATFORM_GITHUB = "social_github";

    @Override
    public LoginTypeEnumVO loginType() {
        return LoginTypeEnumVO.SOCIAL_GITHUB;
    }

    @Override
    protected String platform() {
        return PLATFORM_GITHUB;
    }

}
