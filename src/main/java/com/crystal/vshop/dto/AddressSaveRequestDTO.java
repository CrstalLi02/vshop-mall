package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 收货地址保存请求 DTO
 * <p>
 * addressNo 为空 = 新增；非空 = 更新对应地址（归属校验）。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AddressSaveRequestDTO {

    /** 地址编号（新增留空；更新必填） */
    private String addressNo;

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

    /** 收件邮箱（新增/变更需先经邮箱验证码校验） */
    private String email;

    /** 邮箱验证码（email 首次填写或变更时必传） */
    private String emailCode;

    /** 是否设为默认地址 1/0（可空） */
    private Integer isDefault;

}
