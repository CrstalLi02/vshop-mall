package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 收货地址响应 DTO
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AddressResponseDTO {

    /** 地址编号 */
    private String addressNo;

    /** 归属用户 ID（管理端列表展示用；用户侧接口冗余为本人，可不回填） */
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

    /** 收件邮箱 */
    private String email;

    /** 是否默认地址 1/0 */
    private Integer isDefault;

    /** 创建时间 */
    private Date createTime;

}
