package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 刷新令牌请求 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthRefreshTokenRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 刷新令牌 */
    private String refreshToken;

}
