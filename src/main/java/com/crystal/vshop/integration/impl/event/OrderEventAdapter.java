package com.crystal.vshop.integration.impl.event;

import com.crystal.vshop.integration.trade.IOrderEventAdapter;
import com.crystal.vshop.integration.mq.EventPublisher;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 交易事件端口实现（业务 port 只在 integration 实现，委托 EventPublisher——同 repository 适配 dao）
 * <p>
 * MQ 未启用（EventPublisher 未装配）或投递异常时返回 false，由调用方同步兜底，
 * 保证支付回调链路在无 MQ 环境下依然可用（最终一致由定时任务补偿）。
 */
@Slf4j
@Component
public class OrderEventAdapter implements IOrderEventAdapter {

    /** 事件发布器（MQ 未启用时不装配，经 ObjectProvider 容错获取） */
    private final ObjectProvider<EventPublisher> eventPublisherProvider;

    @Value("${trade.mq.topic-pay-success.routing-key:trade.pay.success}")
    private String paySuccessRoutingKey;

    public OrderEventAdapter(ObjectProvider<EventPublisher> eventPublisherProvider) {
        this.eventPublisherProvider = eventPublisherProvider;
    }

    @Override
    public boolean publishPaySuccess(String orderNo, String merchantOrderId, String userId) {
        EventPublisher publisher = eventPublisherProvider.getIfAvailable();
        if (publisher == null) {
            log.info("MQ 未启用，跳过支付成功事件发布. orderNo={}", orderNo);
            return false;
        }
        try {
            Map<String, String> message = new LinkedHashMap<>();
            message.put("orderNo", orderNo);
            message.put("merchantOrderId", merchantOrderId);
            message.put("userId", userId);
            publisher.publish(paySuccessRoutingKey, message);
            return true;
        } catch (Exception e) {
            log.error("支付成功事件发布失败（转同步兜底）. orderNo={}", orderNo, e);
            return false;
        }
    }

}
