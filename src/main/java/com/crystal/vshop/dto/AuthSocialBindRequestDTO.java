package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 社交账号绑定请求（登录态）
 *

 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthSocialBindRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 社交平台标识（social_wechat_open / social_wechat_mp 等，与 LoginTypeEnumVO.code 同源） */
    private String platform;

    /** 社交授权码（mock 环境约定 mock:{openId}） */
    private String socialCode;

}
