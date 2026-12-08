package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 商品视图对象（agent 域客服查询专用，跨域 port 出参）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductViewEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 商品 ID */
    private Long productId;

    /** 商品名称 */
    private String productName;

    /** 商品描述 */
    private String description;

    /** 交付类型描述（虚拟兑换码/权益开通/物流/渠道 API） */
    private String deliveryType;

    /** SKU 明细 */
    private List<Sku> skus;

    /**
     * SKU 视图
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Sku implements Serializable {

        private static final long serialVersionUID = 1L;

        /** SKU ID */
        private Long skuId;

        /** SKU 名称 */
        private String skuName;

        /** 售价（单位：分） */
        private Integer price;

        /** 划线价（单位：分） */
        private Integer marketPrice;

        /** 库存 */
        private Integer stock;

        /** 累计销量 */
        private Integer sales;

    }

}
