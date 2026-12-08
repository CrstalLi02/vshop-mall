package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 社交账号绑定 PO（user_social_binding 表）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSocialBindingPO {

    /** 自增主键 */
    private Long id;
    /** 业务用户ID（user.user_id） */
    private String userId;
    /** 平台标识（social_wechat 等） */
    private String platform;
    /** 平台内唯一标识（openId） */
    private String openId;
    /** 开放平台统一标识（可空） */
    private String unionId;
    /** 创建时间 */
    private Date createTime;

}
