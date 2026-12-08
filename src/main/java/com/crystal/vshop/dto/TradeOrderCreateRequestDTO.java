package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 下单请求（P1 单 SKU）
 * <p>
 * 调试：{"skuId":1,"count":1}
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TradeOrderCreateRequestDTO {

    /** SKU ID */
    private Long skuId;

    /** 购买数量 */
    private Integer count;

    /** 备注（可空） */
    private String remark;

    /** 用户券 ID（可选，下单用券） */
    private Long userCouponId;

    /** 支付渠道（可选，用户选择支付方式：mock/wechat/alipay；为空走部署收银渠道） */
    private String payChannel;

    /** 收货地址编号（EXPRESS 实物商品必填；订单快照收件信息） */
    private String addressNo;

    /** 收件邮箱（EMAIL 邮件商品必填；订单快照 receiver_email，交付邮件送达地址） */
    private String email;

}
