package com.crystal.vshop.integration.trade;

/**
 * API 渠道交付端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 外部渠道 API 交付能力出口：按 SKU 读取 product_channel 渠道配置，
 * 携带凭据调外部 API 完成交付（开通/出码/权益发放），返回交付产物内容。
 * 由 infrastructure/integration/delivery 实现外部 HTTP 调用细节。
 */
public interface IChannelApiDeliveryAdapter {

    /**
     * 调用外部渠道 API 完成交付
     *
     * @param skuId   商品 SKU（路由渠道配置）
     * @param orderNo 订单号（幂等/对账凭据）
     * @param userId  用户（渠道侧开通对象）
     * @return 交付产物内容（渠道侧返回的凭证/账号/开通结果）
     */
    String deliver(Long skuId, String orderNo, String userId);

}
