package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 登录/刷新令牌响应 DTO（双令牌）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthLoginResponseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 访问令牌（JWT） */
    private String accessToken;

    /** 刷新令牌（不透明随机串，旋转续期） */
    private String refreshToken;

    /** 访问令牌有效期（分钟） */
    private Integer expiresInMinutes;

    /** 用户ID */
    private String userId;

    /** 登录名 */
    private String username;

    /** 昵称 */
    private String nickname;

}
