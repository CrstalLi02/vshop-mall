package com.crystal.vshop.service.trade.order.price.calculator;

import com.crystal.vshop.integration.trade.IMemberDiscountAdapter;
import com.crystal.vshop.service.trade.order.price.PriceCalculateContext;
import com.crystal.vshop.service.trade.order.price.PriceCalculator;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

/**
 * 会员折扣计算器（ORDER = 20）
 * <p>
 * 会员身份经 IMemberDiscountAdapter 适配层查询（当前外部集成统一无折扣）；
 * 后续 member 域沉淀后仅替换 Port 实现。
 */
@Component
public class MemberDiscountCalculator implements PriceCalculator {

    @Resource
    private IMemberDiscountAdapter memberDiscountAdapter;

    @Override
    public int order() {
        return ORDER_MEMBER_DISCOUNT;
    }

    @Override
    public void calculate(PriceCalculateContext context) {
        int rate = memberDiscountAdapter.discountRate(context.getUserId());
        if (rate >= 100) {
            return;
        }
        int discount = context.getPayPrice() - context.getPayPrice() * rate / 100;
        if (discount <= 0) {
            return;
        }
        context.setDiscountPrice(context.getDiscountPrice() + discount);
        context.setPayPrice(context.getPayPrice() - discount);
        context.setDiscountDetail(append(context.getDiscountDetail(), "会员折扣-" + discount + "分"));
    }

    private String append(String detail, String segment) {
        return detail == null ? segment : detail + "；" + segment;
    }

}
