package com.crystal.vshop.service.auth.login.strategy;

import com.crystal.vshop.model.auth.vo.LoginTypeEnumVO;
import org.springframework.stereotype.Component;

/**
 * 微信开放平台扫码登录策略（PC 网站应用，snsapi_login）
 * <p>
 * 平台标识 social_wechat_open；前端先经 buildAuthorizeUrl 获取微信官方
 * 扫码页地址，用户扫码确认后回调携带授权码。
 */
@Component
public class SocialOpenLoginStrategy extends AbstractSocialLoginStrategy {

    private static final String PLATFORM_WECHAT_OPEN = "social_wechat_open";

    @Override
    public LoginTypeEnumVO loginType() {
        return LoginTypeEnumVO.SOCIAL_WECHAT_OPEN;
    }

    @Override
    protected String platform() {
        return PLATFORM_WECHAT_OPEN;
    }

}
