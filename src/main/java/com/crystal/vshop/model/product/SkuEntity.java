package com.crystal.vshop.model.product;

import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SKU 对象 —— 最小售卖单元
 * <p>
 * 承载定价（单位：分）与库存，deliveryType 决定发货策略路由。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SkuEntity {

    /** 自增主键 */
    private Long id;

    /** 所属商品 ID */
    private Long productId;

    /** 规格名称 */
    private String skuName;

    /** 售价（单位：分） */
    private Integer price;

    /** 市场价（单位：分，可空） */
    private Integer marketPrice;

    /** 库存 */
    private Integer stock;

    /** 累计销量 */
    private Integer sales;

    /** 发货类型（DeliveryTypeEnumVO.code） */
    private String deliveryType;

    /** SKU 级扩展信息 JSON（对接策略自解释，发货侧按渠道协议消费） */
    private String extJson;

    public DeliveryTypeEnumVO deliveryType() {
        return DeliveryTypeEnumVO.matches(deliveryType);
    }

}
