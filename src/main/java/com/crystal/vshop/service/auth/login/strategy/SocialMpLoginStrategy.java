package com.crystal.vshop.service.auth.login.strategy;

import com.crystal.vshop.model.auth.vo.LoginTypeEnumVO;
import org.springframework.stereotype.Component;

/**
 * 微信公众号网页授权登录策略（H5，snsapi_userinfo）
 * <p>
 * 平台标识 social_wechat_mp；公众号内打开 H5 先经 buildAuthorizeUrl
 * 获取授权页地址，用户同意后回调携带授权码。
 */
@Component
public class SocialMpLoginStrategy extends AbstractSocialLoginStrategy {

    private static final String PLATFORM_WECHAT_MP = "social_wechat_mp";

    @Override
    public LoginTypeEnumVO loginType() {
        return LoginTypeEnumVO.SOCIAL_WECHAT_MP;
    }

    @Override
    protected String platform() {
        return PLATFORM_WECHAT_MP;
    }

}
