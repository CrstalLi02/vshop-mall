package com.crystal.vshop.integration.auth;

/**
 * 微信公众号门户端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 公众号带参二维码扫码登录能力出口：临时二维码创建与回调验签，
 * 由 infrastructure/integration 委托 WechatMpPortalGateway 封装实现
 * （access_token 经 Redis 缓存，qrcode/create 走微信开放接口）。
 */
public interface IWechatPortalAdapter {

    /**
     * 创建带参临时二维码（QR_STR_SCENE，scene 即扫码登录票据）
     *
     * @param sceneStr      场景值（扫码登录票据 ticket）
     * @param expireSeconds 有效期秒数（与票据 TTL 对齐）
     * @return 二维码跳转链接（weixin.qq.com/q/...，前端渲染二维码图片）；创建失败抛出
     */
    String createTempQrCode(String sceneStr, int expireSeconds);

    /**
     * 公众号回调请求验签（GET echostr 确认）：sha1(sort(token, timestamp, nonce))
     *
     * @return 验签是否通过
     */
    boolean verifySignature(String signature, String timestamp, String nonce);

}
