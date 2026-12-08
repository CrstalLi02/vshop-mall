package com.crystal.vshop.model.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 注册命令对象
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RegisterCommandEntity {

    /** 登录名 */
    private String username;

    /** 登录密码（明文，由业务服务负责 BCrypt 加密） */
    private String password;

    /** 昵称（可空，默认取登录名） */
    private String nickname;

    /** 手机号（可空，注册即绑定，支持后续短信登录） */
    private String phone;

    /** 客户端 IP */
    private String ip;

}
