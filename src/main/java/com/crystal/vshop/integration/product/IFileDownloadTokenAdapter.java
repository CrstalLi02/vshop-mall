package com.crystal.vshop.integration.product;

import com.crystal.vshop.model.product.FileTokenEntity;

/**
 * 下载令牌适配层端口（domain 定义，infrastructure 实现）
 * <p>
 * 下载保护的核心：交付时生成随机令牌（Redis 承载，7 天 TTL）并组装完整下载 URL，
 * 令牌随交付邮件送达——邮件链接免登录，令牌即凭证；令牌不可枚举，下载端点白名单放行。
 */
public interface IFileDownloadTokenAdapter {

    /**
     * 生成交付文件下载 URL（含随机令牌）
     *
     * @param fileNo  交付物文件业务号（SKU ext_json 快照）
     * @param orderNo 交付订单号（令牌绑定订单，下载时校验状态）
     * @return 完整下载 URL（{base}/api/v1/trade/download/{token}）
     */
    String generateDownloadUrl(String fileNo, String orderNo);

    /**
     * 解析令牌（下载链路校验）
     *
     * @param token 下载令牌
     * @return 令牌载荷（fileNo + orderNo）；无效/过期返回 null
     */
    FileTokenEntity resolveToken(String token);

}
