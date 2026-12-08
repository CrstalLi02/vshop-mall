package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 优惠券创建请求 DTO（管理端）
 * <p>
 * 金额单位：分；minSpend 传 0 或缺省 = 无门槛券。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CouponCreateRequestDTO {

    /** 券名称（≤64 字） */
    private String couponName;

    /** 抵扣金额（分，>0） */
    private Integer deductAmount;

    /** 使用门槛（分，0=无门槛） */
    private Integer minSpend;

    /** 发放总量（>0） */
    private Integer totalCount;

    /** 生效时间（yyyy-MM-dd HH:mm:ss） */
    private String validStart;

    /** 失效时间（yyyy-MM-dd HH:mm:ss） */
    private String validEnd;

}
