package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

/**
 * 订单子单持久化对象（trade_order_item）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeOrderItemPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 订单 ID */
    private Long orderId;

    /** SKU ID */
    private Long skuId;

    /** SKU 名称快照 */
    private String skuName;

    /** 购买数量 */
    private Integer count;

    /** 下单时单价快照（分） */
    private Integer unitPrice;

    /** 子单优惠分摊金额（分） */
    private Integer discountPrice;

    /** 子单应付金额（分） */
    private Integer payPrice;

    /** SKU 扩展信息快照（EMAIL 邮件模板等） */
    private String extJson;

}
