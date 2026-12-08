package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品详情/分页响应
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductDetailResponseDTO {

    /** 商品 ID */
    private Long productId;

    /** 商品名称 */
    private String productName;

    /** 商品描述 */
    private String description;

    /** 发货类型 */
    private String deliveryType;

    /** 状态 */
    private String status;

    /** 销售平台渠道（一级渠道值） */
    private String saleChannel;

    /** 是否支持退款（false=虚拟商品售出即消耗不支持退款） */
    private Boolean refundable;

    /** 退款时限（支付后 N 天内可申请，0=不限） */
    private Integer refundDays;

    /** 退款方式：auto 自动退款 / audit 管理员审批 */
    private String refundMode;

    /** SKU 列表 */
    private List<SkuItemDTO> skus;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SkuItemDTO {

        /** SKU ID */
        private Long skuId;

        /** 规格名称 */
        private String skuName;

        /** 售价（分） */
        private Integer price;

        /** 市场价（分） */
        private Integer marketPrice;

        /** 库存 */
        private Integer stock;

        /** 销量 */
        private Integer sales;

    }

}
