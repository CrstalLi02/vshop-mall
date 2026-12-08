package com.crystal.vshop.service.trade.delivery.handler;

import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.integration.trade.IChannelApiDeliveryAdapter;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.OrderItemEntity;
import com.crystal.vshop.service.trade.delivery.DeliveryHandler;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * API 渠道交付发货策略（drawio 虚拟商城「任意商品加入售卖」渠道维度）
 * <p>
 * delivery_type=channel_api 的 SKU 由此策略交付：经 IChannelApiDeliveryAdapter
 * 按 skuId 路由 product_channel 渠道配置（url/app_id/app_token），
 * 调外部 API 完成交付，渠道响应内容作为发货产物；
 * 失败抛 AppException 由编排层感知（发货补偿任务 + 通知重试任务兜底重试）。
 */
@Slf4j
@Component
public class ChannelApiDeliveryHandler implements DeliveryHandler {

    @Resource
    private IChannelApiDeliveryAdapter channelApiDeliveryAdapter;

    @Override
    public boolean match(DeliveryTypeEnumVO deliveryType) {
        return deliveryType == DeliveryTypeEnumVO.CHANNEL_API;
    }

    @Override
    public String deliver(OrderModel order) {
        OrderItemEntity item = order.getItems().get(0);
        log.info("API 渠道交付开始. orderNo={} skuId={} userId={}",
                order.getOrderNo(), item.getSkuId(), order.getUserId());
        try {
            String content = channelApiDeliveryAdapter.deliver(item.getSkuId(), order.getOrderNo(), order.getUserId());
            log.info("API 渠道交付成功. orderNo={} skuId={}", order.getOrderNo(), item.getSkuId());
            return content;
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("API 渠道交付失败. orderNo={} skuId={}", order.getOrderNo(), item.getSkuId(), e);
            throw new AppException("2109", "API 渠道交付失败：" + e.getMessage());
        }
    }

}
