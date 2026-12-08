package com.crystal.vshop.model.agent;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 可领优惠券视图对象（agent 域客服查询专用，跨域 port 出参）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CouponViewEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 优惠券 ID（前端导购卡片"立即领取"按钮所需） */
    private Long couponId;

    /** 券名称 */
    private String couponName;

    /** 抵扣金额（单位：分） */
    private Integer deductAmount;

    /** 使用门槛（单位：分） */
    private Integer minSpend;

    /** 有效期开始 */
    private Date validStart;

    /** 有效期结束 */
    private Date validEnd;

    /** 剩余可领数量（总量 - 已发放） */
    private Integer remainingCount;

}
