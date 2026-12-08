package com.crystal.vshop.service.trade.order.price;

/**
 * 价格计算器策略接口（责任链，对齐 ruoyi TradePriceCalculator）
 * <p>
 * ORDER 常量决定执行顺序，Spring List 注入排序执行；
 * 新增优惠 = 新增一个实现类 Bean，不改任何流程代码。
 */
public interface PriceCalculator {

    int ORDER_ORIGINAL = 10;       // 原价装配（先到先得，互斥类优惠应取更小值）
    int ORDER_MEMBER_DISCOUNT = 20; // 会员折扣
    int ORDER_COUPON = 30;          // 优惠券（预留）
    int ORDER_DELIVERY = 50;        // 运费（虚拟=0）

    /**
     * 执行顺序（小的先执行）
     */
    int order();

    /**
     * 计算并写入优惠金额：读取 context 原价，写入 discountPrice 与 payPrice
     */
    void calculate(PriceCalculateContext context);

}
