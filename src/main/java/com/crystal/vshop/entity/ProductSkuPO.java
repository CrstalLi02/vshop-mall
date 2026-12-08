package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * SKU 持久化对象（product_sku）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductSkuPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 所属商品 ID */
    private Long productId;

    /** 规格名称 */
    private String skuName;

    /** 售价（单位：分） */
    private Integer price;

    /** 市场价（单位：分） */
    private Integer marketPrice;

    /** 库存 */
    private Integer stock;

    /** 累计销量 */
    private Integer sales;

    /** 发货类型（SKU 可覆盖商品默认值） */
    private String deliveryType;

    /** SKU 级扩展信息 JSON（对接策略自解释，发货按渠道协议消费） */
    private String extJson;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
