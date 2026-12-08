package com.crystal.vshop.model.trade;

import com.crystal.vshop.model.trade.vo.AftersaleStatusEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 售后单对象（仅退款）
 * <p>
 * afterSaleNo 幂等键（售后表唯一索引兜底）；refundAmount 默认整单应付额。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AftersaleEntity {

    /** 自增主键 */
    private Long id;

    /** 售后单号（幂等键） */
    private String afterSaleNo;

    /** 关联订单号 */
    private String orderNo;

    /** 申请用户 */
    private String userId;

    /** 退款金额（分） */
    private Integer refundAmount;

    /** 退款原因 */
    private String reason;

    /** 售后状态 */
    private AftersaleStatusEnumVO status;

    /** 渠道退款单号 */
    private String refundNo;

    /** 失败原因 */
    private String failReason;

    /** 退款完成时间 */
    private Date refundTime;

}
