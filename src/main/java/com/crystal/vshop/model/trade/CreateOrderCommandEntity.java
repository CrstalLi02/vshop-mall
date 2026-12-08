package com.crystal.vshop.model.trade;

import com.crystal.vshop.model.trade.vo.OrderAmountVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 下单命令对象（flow 层组装：跨域 SKU 快照由编排层搬运，trade 域不感知 product 域）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CreateOrderCommandEntity {

    /** 下单用户（登录域透传） */
    private String userId;

    /** SKU ID */
    private Long skuId;

    /** SKU 名称快照（CheckProductNode 装载） */
    private String skuName;

    /** 购买数量 */
    private Integer count;

    /** SKU 单价快照（单位：分，CheckProductNode 装载） */
    private Integer unitPrice;

    /** SKU 扩展信息快照（CheckProductNode 装载；EMAIL 商品承载邮件模板，随子单落库） */
    private String skuExtJson;

    /** 发货类型快照（DeliveryTypeEnumVO.code，CheckProductNode 装载） */
    private String deliveryType;

    /** 金额三元组（CalculatePriceNode 价格链产出） */
    private OrderAmountVO amount;

    /** 用户券 ID（可选，下单用券并核销） */
    private Long userCouponId;

    /** 备注（可空） */
    private String remark;

    /** 支付渠道（可选，用户选择支付方式：mock/wechat/alipay；为空走部署收银渠道） */
    private String payChannel;

    /** 收货地址编号（EXPRESS 商品必填；订单快照收件信息） */
    private String addressNo;

    /** 收件邮箱（EMAIL 商品必填；订单快照 receiver_email，发货邮件送达地址） */
    private String email;

}
