package com.crystal.vshop.model.trade.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 下单结果VO（trade 域产出，flow 层跨域编排后回传controller 层）
 * <p>
 * 承载 trade 订单落库结果 + payment 收银台预支付参数，
 * 由下单流程树终点组装，controller 层据此返回收银信息。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderCreatedVO {

    /** 自增订单 ID */
    private Long orderId;

    /** 业务订单号 */
    private String orderNo;

    /** 应付金额（分） */
    private Integer payPrice;

    /** 支付商户单号（= 订单号） */
    private String merchantOrderId;

    /** 支付渠道编码 */
    private String channelCode;

    /** 渠道预支付参数（mock 渠道即 mockPayNo） */
    private String prepayInfo;

    /** 渠道跳转支付链接（alipay wap.pay 收银台 URL，可空） */
    private String payUrl;

}
