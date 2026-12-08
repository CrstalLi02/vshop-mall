package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 收货地址 PO（trade_address 表）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TradeAddressPO {

    /** 自增主键 */
    private Long id;

    /** 地址编号（幂等键） */
    private String addressNo;

    /** 归属用户 */
    private String userId;

    /** 收件人 */
    private String receiver;

    /** 联系电话 */
    private String phone;

    /** 省 */
    private String province;

    /** 市 */
    private String city;

    /** 区/县 */
    private String region;

    /** 详细地址 */
    private String detailAddress;

    /** 收件邮箱（新增/变更需邮箱验证码校验） */
    private String email;

    /** 是否默认地址 1/0 */
    private Integer isDefault;

    /** 创建时间 */
    private Date createTime;

    /** 更新时间 */
    private Date updateTime;

}
