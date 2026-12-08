package com.crystal.vshop.service.trade.order.price;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 价格计算上下文（责任链透传累加对象）
 * <p>
 * 每个计算器读取原价/上游优惠，写入自己的优惠金额，最终 payPrice 即应付额。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PriceCalculateContext {

    /** 下单用户（会员折扣路由依据） */
    private String userId;

    /** 用户券 ID（可选，传入即尝试用券；校验失败抛异常拒绝下单） */
    private Long userCouponId;

    /** SKU 单价快照（单位：分） */
    private Integer unitPrice;

    /** 购买数量 */
    private Integer count;

    /** 商品总价（原价 × 数量，由原价计算器装配，单位：分） */
    private Integer totalPrice;

    /** 优惠总额（责任链累加，单位：分） */
    private Integer discountPrice;

    /** 应付总额（计算链产出，单位：分） */
    private Integer payPrice;

    /** 优惠明细描述（审计/展示用，链上追加） */
    private String discountDetail;

    /** 优惠券 ID（券计算器装配，优惠快照落单用） */
    private Long couponId;

    /** 券抵扣金额（单位：分，优惠快照落单用） */
    private Integer couponAmount;

}
