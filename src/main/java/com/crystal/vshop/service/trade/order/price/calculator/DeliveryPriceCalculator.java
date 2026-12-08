package com.crystal.vshop.service.trade.order.price.calculator;

import com.crystal.vshop.service.trade.order.price.PriceCalculateContext;
import com.crystal.vshop.service.trade.order.price.PriceCalculator;
import org.springframework.stereotype.Component;

/**
 * 运费计算器（ORDER = 50）
 * <p>
 * 当前场景全部为虚拟商品（运费恒 0）；物流域沉淀后按收货地址计算。
 */
@Component
public class DeliveryPriceCalculator implements PriceCalculator {

    @Override
    public int order() {
        return ORDER_DELIVERY;
    }

    @Override
    public void calculate(PriceCalculateContext context) {
        // 虚拟商品免运费；物流模板沉淀后按地址计费
    }

}
