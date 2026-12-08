package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 兑换码码池持久化对象（trade_code_pool）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeCodePoolPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 兑换码 */
    private String code;

    /** 状态：UNUSED/USED */
    private String status;

    /** 占用订单 ID */
    private Long orderId;

    /** 出码时间 */
    private Date takeTime;

    /** 创建时间 */
    private Date createTime;

}
