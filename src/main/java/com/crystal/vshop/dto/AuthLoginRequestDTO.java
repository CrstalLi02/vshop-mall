package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 统一登录请求 DTO
 * <p>
 * loginType 路由不同凭据组合：
 * password → username + password
 * sms      → phone + smsCode
 * social_wechat → socialCode
 * qrcode   → qrTicket
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthLoginRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录方式：password / sms / social_wechat / qrcode */
    private String loginType;

    /** 登录名（password 方式） */
    private String username;

    /** 登录密码（password 方式） */
    private String password;

    /** 手机号（sms 方式） */
    private String phone;

    /** 短信验证码（sms 方式） */
    private String smsCode;

    /** 收件邮箱（邮箱验证码发送） */
    private String email;

    /** 社交平台授权码（social_wechat 方式） */
    private String socialCode;

    /** 扫码登录票据（qrcode 方式） */
    private String qrTicket;

}
