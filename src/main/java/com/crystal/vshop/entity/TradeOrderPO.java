package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 交易订单持久化对象（trade_order）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeOrderPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 业务订单号（唯一） */
    private String orderNo;

    /** 下单用户 */
    private String userId;

    /** 状态：10 待支付 / 20 已支付 / 30 已发货 / 40 已完成 / 50 已取消 / 60 超时关闭 */
    private Integer status;

    /** 商品总件数 */
    private Integer productCount;

    /** 商品总价（分） */
    private Integer totalPrice;

    /** 优惠总额（分） */
    private Integer discountPrice;

    /** 优惠券 ID（优惠快照） */
    private Long couponId;

    /** 券抵扣金额（分） */
    private Integer couponAmount;

    /** 应付总额（分） */
    private Integer payPrice;

    /** 支付渠道编码 */
    private String payChannelCode;

    /** 关联支付商户单号 */
    private String payMerchantOrderId;

    /** 支付时间 */
    private Date payTime;

    /** 发货类型 */
    private String deliveryType;

    /** 收件人快照（EXPRESS 商品） */
    private String receiverName;

    /** 收件电话快照 */
    private String receiverPhone;

    /** 收货地址快照 */
    private String receiverAddress;

    /** 收件邮箱快照（EMAIL 商品交付邮件送达地址） */
    private String receiverEmail;

    /** 发货时间 */
    private Date deliveryTime;

    /** 取消/关闭时间 */
    private Date closeTime;

    /** 备注 */
    private String remark;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
