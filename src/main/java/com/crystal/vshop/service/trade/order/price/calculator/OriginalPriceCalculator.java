package com.crystal.vshop.service.trade.order.price.calculator;

import com.crystal.vshop.service.trade.order.price.PriceCalculateContext;
import com.crystal.vshop.service.trade.order.price.PriceCalculator;
import org.springframework.stereotype.Component;

/**
 * 原价装配计算器（责任链第一环，ORDER = 10）
 */
@Component
public class OriginalPriceCalculator implements PriceCalculator {

    @Override
    public int order() {
        return ORDER_ORIGINAL;
    }

    @Override
    public void calculate(PriceCalculateContext context) {
        int total = context.getUnitPrice() * context.getCount();
        context.setTotalPrice(total);
        context.setDiscountPrice(0);
        context.setPayPrice(total);
    }

}
