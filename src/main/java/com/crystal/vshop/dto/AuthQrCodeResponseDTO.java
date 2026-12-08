package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 扫码登录二维码响应 DTO
 * <p>
 PC 端取二维码：ticket 用于登录轮询（loginType=qrcode），qrUrl 为微信带参
 二维码的跳转链接，前端渲染成二维码图片供手机微信扫码确认。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthQrCodeResponseDTO {

    /** 扫码登录票据（PC 轮询登录凭据，5 分钟有效） */
    private String ticket;

    /** 微信二维码跳转链接（weixin.qq.com/q/...，前端渲染二维码图片） */
    private String qrUrl;

}
