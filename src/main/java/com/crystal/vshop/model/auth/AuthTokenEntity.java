package com.crystal.vshop.model.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * 认证令牌对象（双令牌）
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthTokenEntity {

    /** 业务用户ID */
    private String userId;

    /** 登录名（登录响应展示用，refresh 场景可空） */
    private String username;

    /** 昵称（登录响应展示用，refresh 场景可空） */
    private String nickname;

    /** 访问令牌（JWT） */
    private String accessToken;

    /** 访问令牌过期时间 */
    private Date accessTokenExpire;

    /** 刷新令牌（不透明随机串） */
    private String refreshToken;

    /** 刷新令牌过期时间 */
    private Date refreshTokenExpire;

}
