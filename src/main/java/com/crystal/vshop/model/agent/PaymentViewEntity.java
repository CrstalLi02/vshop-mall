package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 支付单视图对象（agent 域客服查询专用，跨域 port 出参）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentViewEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 商户单号 */
    private String merchantOrderId;

    /** 支付状态描述（待支付/支付成功/已退款/已关闭） */
    private String statusDesc;

    /** 支付渠道编码 */
    private String channelCode;

    /** 支付金额（单位：分） */
    private Integer amount;

    /** 支付时间（未支付为 null） */
    private Date payTime;

}
