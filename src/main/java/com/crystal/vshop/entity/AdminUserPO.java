package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 管理后台账号（admin_user）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserPO {

    private Long id;

    /** 登录名（唯一） */
    private String username;

    /** BCrypt 密文 */
    private String password;

    /** 显示昵称 */
    private String nickname;

    /** 状态：ENABLE/DISABLE */
    private String status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
