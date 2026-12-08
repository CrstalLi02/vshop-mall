package com.crystal.vshop.listener;

import com.crystal.vshop.service.flow.IDeliveryFlowService;
import com.crystal.vshop.model.trade.DeliveryCommandEntity;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 支付成功事件监听（参考 group-buy-market TeamSuccessTopicListener）
 * <p>
 * 消费支付成功消息触发发货（flow 层发货树，幂等可重入）；
 * 消费失败自动重试 + 定时任务补偿（已支付未发货扫描）保证最终一致。
 */
@Slf4j
@Component
public class PaySuccessTopicListener {

    @Resource
    private IDeliveryFlowService deliveryFlowService;

    @RabbitListener(
            bindings = @QueueBinding(
                    value = @Queue(value = "${trade.mq.topic-pay-success.queue}"),
                    exchange = @Exchange(value = "${trade.mq.exchange}", type = ExchangeTypes.TOPIC),
                    key = "${trade.mq.topic-pay-success.routing-key}"
            ),
            autoStartup = "${trade.mq.enabled:false}"
    )
    public void listener(String message) {
        log.info("接收消息（支付成功，触发发货）:{}", message);
        try {
            JSONObject payload = JSON.parseObject(message);
            String orderNo = payload.getString("orderNo");
            deliveryFlowService.deliver(DeliveryCommandEntity.builder().orderNo(orderNo).build());
        } catch (Exception e) {
            log.error("支付成功消息消费失败（定时任务补偿兜底）. message={}", message, e);
            throw e;
        }
    }

}
