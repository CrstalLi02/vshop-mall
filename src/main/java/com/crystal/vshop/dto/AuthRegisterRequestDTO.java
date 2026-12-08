package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 注册请求 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthRegisterRequestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 登录名（唯一） */
    private String username;

    /** 登录密码（明文传输，服务端 BCrypt 存储） */
    private String password;

    /** 昵称（可选，默认取登录名） */
    private String nickname;

    /** 手机号（可选，注册即绑定，支持后续短信登录） */
    private String phone;

}
