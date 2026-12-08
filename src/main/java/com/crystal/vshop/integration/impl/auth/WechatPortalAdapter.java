package com.crystal.vshop.integration.impl.auth;

import com.crystal.vshop.integration.auth.IWechatPortalAdapter;
import com.crystal.vshop.integration.gateway.wechat.WechatMpPortalGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 微信公众号门户端口实现（业务 port 只在 integration 实现——同 repository 适配 dao）
 * <p>
 * 纯委托 WechatMpPortalGateway 封装的公众号带参二维码/验签能力，不含业务逻辑；
 * 常驻装配（凭据未配置时调用报错，不影响启动）。
 */
@Slf4j
@Component
public class WechatPortalAdapter implements IWechatPortalAdapter {

    @Resource
    private WechatMpPortalGateway wechatMpPortalGateway;

    @Override
    public String createTempQrCode(String sceneStr, int expireSeconds) {
        return wechatMpPortalGateway.createTempQrCode(sceneStr, expireSeconds);
    }

    @Override
    public boolean verifySignature(String signature, String timestamp, String nonce) {
        return wechatMpPortalGateway.verifySignature(signature, timestamp, nonce);
    }
}
