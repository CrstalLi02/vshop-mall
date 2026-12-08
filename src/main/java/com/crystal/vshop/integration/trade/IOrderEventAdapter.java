package com.crystal.vshop.integration.trade;

/**
 * 交易事件发布端口（domain 定义，infrastructure 实现——MQ 细节不出service 层）
 * <p>
 * 支付成功事件经 MQ 异步触发发货（参考 group-buy-market NotifyTypeEnumVO.MQ 通知模式）；
 * 实现侧未启用 MQ 或投递失败时返回 false，调用方同步兜底，保证链路最终一致。
 */
public interface IOrderEventAdapter {

    /**
     * 发布订单支付成功事件
     *
     * @param orderNo         订单号（消费侧触发发货的唯一定位键）
     * @param merchantOrderId 商户单号
     * @param userId          用户 ID
     * @return true=已投递 MQ；false=未投递（MQ 未启用/发送失败，调用方需同步兜底）
     */
    boolean publishPaySuccess(String orderNo, String merchantOrderId, String userId);

}
