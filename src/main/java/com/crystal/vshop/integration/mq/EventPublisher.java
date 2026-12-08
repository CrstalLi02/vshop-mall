package com.crystal.vshop.integration.mq;

import com.alibaba.fastjson.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 消息发送（参考 group-buy-market EventPublisher）
 * <p>
 * 统一收口 RabbitMQ 投递：持久化消息 + 统一交换机；
 * 激活条件 xfg.trade.mq.enabled=true（未启用 MQ 的环境不装配，发送侧同步兜底）。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.mq.enabled", havingValue = "true")
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${trade.mq.exchange}")
    private String exchangeName;

    public EventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(String routingKey, Object message) {
        try {
            String messageJson = message instanceof String s ? s : JSON.toJSONString(message);
            rabbitTemplate.convertAndSend(exchangeName, routingKey, messageJson, m -> {
                // 持久化消息配置
                m.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                return m;
            });
            log.info("发送MQ消息成功. exchange={} routingKey={} message={}", exchangeName, routingKey, messageJson);
        } catch (Exception e) {
            log.error("发送MQ消息失败. routingKey={} message:{}", routingKey, message, e);
            throw e;
        }
    }

}
