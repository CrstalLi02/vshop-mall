package com.crystal.vshop.model.product;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 销售范围对象（一二级渠道值体系的运行时快照）
 * <p>
 * 一级渠道 saleChannel：对接平台/站点唯一标识（每个对接系统分配一个值，如 vshop/qrshop），
 *   商品按渠道归属落库（product.sale_channel），前台列表与下单断言只认本渠道——
 *   多平台共用同一交易中台，渠道值互不干扰。
 * 二级渠道 scene：同一平台内的业务场景（如主商城/团购），本期预留不落库，
 *   需要时以 channel:scene 组合值或新增列扩展。
 * deliveryTypes：本平台允许售卖的交付类型白名单（DeliveryTypeEnumVO.code），
 *   空 = 不限制全部可卖；用于商品列表过滤与下单断言（本平台只卖电子书等场景）。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SaleScopeEntity {

    /** 一级渠道值（当前部署所属平台，如 vshop） */
    private String saleChannel;

    /** 二级场景值（预留） */
    private String scene;

    /** 允许售卖的交付类型白名单（空列表 = 不限制） */
    private List<String> deliveryTypes;

    /**
     * 交付类型是否在售卖白名单内（空白名单视为全部允许）
     */
    public boolean allowsDeliveryType(String deliveryType) {
        return deliveryTypes == null || deliveryTypes.isEmpty() || deliveryTypes.contains(deliveryType);
    }

}
