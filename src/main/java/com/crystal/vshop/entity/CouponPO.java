package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 优惠券 PO（coupon 表）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CouponPO {

    /** 券 ID（9 位数字：yyMMddHH + 1 位随机，创建时repository 层生成，不暴露发券量） */
    private Long id;

    /** 券名称 */
    private String couponName;

    /** 抵扣金额（分） */
    private Integer deductAmount;

    /** 使用门槛（分，0=无门槛） */
    private Integer minSpend;

    /** 发放总量 */
    private Integer totalCount;

    /** 已发放数量 */
    private Integer issuedCount;

    /** 生效时间 */
    private Date validStart;

    /** 失效时间 */
    private Date validEnd;

    /** ENABLE 发放中 / DISABLE 停发 */
    private String status;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

    /** 已核销数量（管理端统计列，SELECT 子查询填充，非 coupon 表字段） */
    private Integer usedCount;

}
