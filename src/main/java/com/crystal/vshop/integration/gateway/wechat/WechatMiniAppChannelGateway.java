package com.crystal.vshop.integration.gateway.wechat;

import cn.binarywang.wx.miniapp.api.WxMaService;
import cn.binarywang.wx.miniapp.api.impl.WxMaServiceImpl;
import cn.binarywang.wx.miniapp.bean.WxMaJscode2SessionResult;
import cn.binarywang.wx.miniapp.config.impl.WxMaDefaultConfigImpl;
import com.crystal.vshop.integration.gateway.social.SocialChannelGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 微信小程序渠道网关（social_wechat，code2Session）
 * <p>
 * 激活条件：auth.wechat.mini-app.provider=wx；小程序端 wx.login() 获取授权码直传。
 * 凭据环境变量：WECHAT_MINI_APP_ID / WECHAT_MINI_APP_SECRET。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "auth.wechat.mini-app.provider", havingValue = "wx")
public class WechatMiniAppChannelGateway implements SocialChannelGateway {

    private static final String PLATFORM = "social_wechat";

    private final WxMaService wxMaService;

    public WechatMiniAppChannelGateway(@Value("${auth.wechat.mini-app.app-id}") String appId,
                                       @Value("${auth.wechat.mini-app.app-secret}") String appSecret) {
        WxMaDefaultConfigImpl config = new WxMaDefaultConfigImpl();
        config.setAppid(appId);
        config.setSecret(appSecret);
        this.wxMaService = new WxMaServiceImpl();
        this.wxMaService.setWxMaConfig(config);
        log.info("[微信小程序] 渠道网关已激活. appId={}", appId);
    }

    @Override
    public String platform() {
        return PLATFORM;
    }

    @Override
    public String exchangeOpenId(String socialCode) {
        try {
            WxMaJscode2SessionResult session = wxMaService.getUserService().getSessionInfo(socialCode);
            log.info("[微信小程序] code2Session 成功. openId={}", session.getOpenid());
            return session.getOpenid();
        } catch (Exception e) {
            log.error("[微信小程序] code2Session 失败", e);
            return null;
        }
    }

    @Override
    public String buildAuthorizeUrl(String redirectUri) {
        // 小程序授权码由 wx.login() 原生获取，无需预取授权地址
        return null;
    }

}
