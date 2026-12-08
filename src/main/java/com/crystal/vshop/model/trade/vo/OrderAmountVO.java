package com.crystal.vshop.model.trade.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 订单金额VO（单位：分，杜绝浮点）
 * <p>
 * P1 最小集为金额三元组：totalPrice - discountPrice = payPrice；
 * 优惠券/运费等后续计算器在此对象上继续累加，子单分摊 P2 再补。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderAmountVO {

    /** 商品总价（原价 × 数量，单位：分） */
    private Integer totalPrice;

    /** 优惠总额（单位：分） */
    private Integer discountPrice;

    /** 应付总额（单位：分） */
    private Integer payPrice;

    /** 优惠券 ID（优惠快照；未用券为 null） */
    private Long couponId;

    /** 券抵扣金额（单位：分；未用券为 0） */
    private Integer couponAmount;

}
