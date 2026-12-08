package com.crystal.vshop.service.auth.login.strategy;

import com.crystal.vshop.model.auth.vo.LoginTypeEnumVO;
import org.springframework.stereotype.Component;

/**
 * 微信小程序登录策略（code2Session）
 * <p>
 * 平台标识 social_wechat；授权码由小程序端 wx.login() 获取后直传。
 */
@Component
public class SocialLoginStrategy extends AbstractSocialLoginStrategy {

    private static final String PLATFORM_WECHAT_MINI = "social_wechat";

    @Override
    public LoginTypeEnumVO loginType() {
        return LoginTypeEnumVO.SOCIAL_WECHAT;
    }

    @Override
    protected String platform() {
        return PLATFORM_WECHAT_MINI;
    }

}
