package com.crystal.vshop.service.trade.delivery.handler;

import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.service.trade.delivery.DeliveryHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * 实物物流发货策略（模拟运单）
 * <p>
 * 当前为模拟实现：生成模拟运单号完成发货闭环（SF 起始样式，联调/演示可用）。
 * 物流域沉淀后经 ILogisticsAdapter 适配层对接真实快递下单，本策略位保持稳定。
 */
@Slf4j
@Component
public class ExpressDeliveryHandler implements DeliveryHandler {

    /** 运单号随机段长度 */
    private static final int WAYBILL_RANDOM_LEN = 8;

    private final SecureRandom secureRandom = new SecureRandom();

    @Override
    public boolean match(DeliveryTypeEnumVO deliveryType) {
        return deliveryType == DeliveryTypeEnumVO.EXPRESS;
    }

    @Override
    public String deliver(OrderModel order) {
        String waybillNo = "SF" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + randomHex(WAYBILL_RANDOM_LEN);
        log.info("实物发货完成（模拟运单）. orderId={} waybillNo={}", order.getId(), waybillNo);
        return waybillNo;
    }

    private String randomHex(int len) {
        StringBuilder sb = new StringBuilder(len);
        for (int i = 0; i < len; i++) {
            sb.append("0123456789abcdef".charAt(secureRandom.nextInt(16)));
        }
        return sb.toString();
    }

}
