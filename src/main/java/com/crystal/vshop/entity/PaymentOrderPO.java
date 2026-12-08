package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 统一支付单持久化对象（payment_order）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentOrderPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 商户单号（唯一，= 订单号） */
    private String merchantOrderId;

    /** 业务侧用户 */
    private String userId;

    /** 支付金额（分） */
    private Integer amount;

    /** 渠道编码：mock/wechat/alipay */
    private String channelCode;

    /** 状态：0 待支付 / 10 支付成功 / 20 已退款 / 30 已关闭 */
    private Integer status;

    /** 渠道交易号 */
    private String channelTradeNo;

    /** 渠道预支付参数 */
    private String prepayInfo;

    /** 支付过期时间 */
    private Date expireTime;

    /** 支付时间 */
    private Date payTime;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
