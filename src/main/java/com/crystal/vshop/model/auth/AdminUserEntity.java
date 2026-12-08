package com.crystal.vshop.model.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 管理后台账号对象（admin_user，管理端独立账号体系）
 * <p>
 * 与商城用户（user 表）隔离：仅账号密码登录，数据库配置维护。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserEntity {

    /** 自增主键 */
    private Long id;

    /** 登录名（唯一） */
    private String username;

    /** BCrypt 密文 */
    private String password;

    /** 显示昵称 */
    private String nickname;

    /** 状态：ENABLE/DISABLE */
    private String status;

    /** 创建时间（账号列表展示用，不参与登录） */
    private LocalDateTime createTime;

    /** 登录成功后签发的会话令牌（不落库，Redis 会话承载） */
    private String token;

    /** 密码是否仍为出厂默认（admin123，登录后提示改密用，不落库） */
    private boolean defaultPassword;

}
