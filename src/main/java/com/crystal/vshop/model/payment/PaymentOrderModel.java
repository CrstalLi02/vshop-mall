package com.crystal.vshop.model.payment;

import com.crystal.vshop.model.payment.vo.PaymentStatusEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 统一支付单业务模型（对齐 ruoyi PayOrderDO）
 * <p>
 * merchantOrderId 为幂等键（本期 = 订单号，一单一支付）；
 * 与订单解耦：payment 域不感知 trade 域，仅以商户单号关联。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PaymentOrderModel {

    /** 自增主键 */
    private Long id;

    /** 商户单号（幂等键，关联业务侧订单号） */
    private String merchantOrderId;

    /** 业务侧用户 */
    private String userId;

    /** 支付金额（单位：分） */
    private Integer amount;

    /** 渠道编码（PaymentChannelEnumVO.code） */
    private String channelCode;

    /** 支付单状态 */
    private PaymentStatusEnumVO status;

    /** 渠道交易号（渠道回调回写） */
    private String channelTradeNo;

    /** 渠道预支付参数（prepay_id / mockPayNo） */
    private String prepayInfo;

    /** 渠道跳转支付链接（alipay.trade.wap.pay 收银台 URL，非持久化，下单响应透传） */
    private String payUrl;

    /** 支付过期时间（可空） */
    private Date expireTime;

    /** 支付时间 */
    private Date payTime;

    /**
     * 支付成功流转：WAITING → SUCCESS（幂等：已成功返回 false）
     *
     * @return true 本次流转生效；false 幂等跳过（重复回调）
     */
    public boolean success(String channelTradeNo) {
        if (status == PaymentStatusEnumVO.SUCCESS || status == PaymentStatusEnumVO.REFUND) {
            return false;
        }
        if (status != PaymentStatusEnumVO.WAITING) {
            return false;
        }
        this.status = PaymentStatusEnumVO.SUCCESS;
        this.channelTradeNo = channelTradeNo;
        this.payTime = new Date();
        return true;
    }

}
