package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 当前登录用户信息响应 DTO（安全视图，不含任何凭据）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthUserInfoResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户ID */
    private String userId;

    /** 登录名 */
    private String username;

    /** 昵称 */
    private String nickname;

    /** 手机号（脱敏） */
    private String phone;

    /** 账号状态 */
    private String status;

}
