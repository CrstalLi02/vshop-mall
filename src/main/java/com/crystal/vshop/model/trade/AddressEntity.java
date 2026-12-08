package com.crystal.vshop.model.trade;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 收货地址对象（实物发货）
 * <p>
 * addressNo 幂等键（ADR 前缀号段）；每用户地址数量有上限（防滥用）；
 * isDefault 每用户至多一个默认地址（设置时互斥清他项）。
 * 下单（EXPRESS 商品）时快照收件人/电话/地址到订单。
 */
@Data
@Builder(toBuilder = true)
@AllArgsConstructor
@NoArgsConstructor
public class AddressEntity {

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

    /** 收件邮箱（新增/变更需邮箱验证码校验；虚拟商品电子交付可引用） */
    private String email;

    /** 是否默认地址（1/0） */
    private Integer isDefault;

    /** 创建时间 */
    private java.util.Date createTime;

    /** 更新时间 */
    private java.util.Date updateTime;

}
