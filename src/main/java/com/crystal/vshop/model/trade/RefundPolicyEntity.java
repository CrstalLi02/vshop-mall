package com.crystal.vshop.model.trade;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 商品退款策略对象（交易域视角的商品配置快照）
 * <p>
 * 售后申请时按订单 SKU 关联商品读取，决定：能否退款 / 时限 / 自动或审批。
 * 策略随商品管理侧变更实时生效（不做下单快照，简化教学实现）。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RefundPolicyEntity {

    /** 是否支持退款（false = 虚拟商品售出即消耗，禁止退款） */
    private boolean refundable;

    /** 退款时限（支付成功后 N 天内可申请，0 = 不限时） */
    private int refundDays;

    /** 退款方式：auto 自动退款（申请即走渠道退款）/ audit 管理员审批（申请挂起待审核） */
    private String refundMode;

    public boolean isAuditMode() {
        return "audit".equalsIgnoreCase(refundMode);
    }

}
