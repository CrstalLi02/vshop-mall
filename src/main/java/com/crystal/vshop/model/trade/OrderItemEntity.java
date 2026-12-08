package com.crystal.vshop.model.trade;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 订单子单对象（SKU 快照）
 * <p>
 * P1 单 SKU 下单，子单记录下单时单价快照；优惠分摊字段预留 P2 扩展。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderItemEntity {

    /** SKU ID */
    private Long skuId;

    /** SKU 名称快照 */
    private String skuName;

    /** 所属商品名称（查询侧回填，非下单快照；订单列表/详情展示用） */
    private String productName;

    /** 购买数量 */
    private Integer count;

    /** 下单时单价快照（单位：分） */
    private Integer unitPrice;

    /** 子单优惠分摊金额（单位：分，P2 扩展） */
    private Integer discountPrice;

    /** 子单应付金额（单位：分） */
    private Integer payPrice;

    /** SKU 扩展信息快照（EMAIL 商品承载邮件模板 mailSubject/mailContent，下单时从 sku 快照） */
    private String extJson;

}
