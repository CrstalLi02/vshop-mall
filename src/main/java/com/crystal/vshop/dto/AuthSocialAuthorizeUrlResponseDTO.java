package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 社交授权跳转地址响应 DTO
 * <p>
 * 开放平台扫码 / 公众号网页授权场景：前端先取授权 URL 引导用户，
 * 授权完成后微信回调携带授权码，再走统一登录接口。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthSocialAuthorizeUrlResponseDTO {

    /** 授权跳转地址；平台未配置返回 null */
    private String authorizeUrl;

}
