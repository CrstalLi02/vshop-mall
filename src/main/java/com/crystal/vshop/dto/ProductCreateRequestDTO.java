package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品创建请求（管理侧）
 * <p>
 * 调试：{"productName":"星球年度会员","description":"知识星球一年期会员","deliveryType":"virtual_code",
 *        "skus":[{"skuName":"标准版","price":9900,"marketPrice":19900,"stock":100}]}
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductCreateRequestDTO {

    /** 商品名称 */
    private String productName;

    /** 商品描述 */
    private String description;

    /** 默认发货类型：virtual_code/virtual_rights/email/express */
    private String deliveryType;

    /** SKU 列表 */
    private List<SkuItemDTO> skus;

    /** 是否支持退款（null 默认支持） */
    private Boolean refundable;

    /** 退款时限（支付后 N 天内可退，0=不限，null 默认 7） */
    private Integer refundDays;

    /** 退款方式：auto 自动退款 / audit 管理员审批（null 默认 auto） */
    private String refundMode;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SkuItemDTO {

        /** 规格名称 */
        private String skuName;

        /** 售价（单位：分） */
        private Integer price;

        /** 市场价（单位：分） */
        private Integer marketPrice;

        /** 初始库存 */
        private Integer stock;

        /** 交付物文件业务号（EMAIL 文件商品必填：管理侧上传 product_file 后引用） */
        private String fileNo;

    }

}
