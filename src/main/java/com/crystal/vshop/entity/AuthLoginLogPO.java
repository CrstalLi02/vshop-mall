package com.crystal.vshop.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 登录日志持久化对象（auth_login_log）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthLoginLogPO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 自增主键 */
    private Long id;

    /** 业务用户ID（登录失败时可能为空） */
    private String userId;

    /** 登录名 / 手机号（尝试标识） */
    private String username;

    /** 登录方式 code */
    private String loginType;

    /** 客户端 IP */
    private String ip;

    /** 登录结果：SUCCESS/FAIL */
    private String result;

    /** 失败原因 */
    private String failReason;

    /** 创建时间 */
    private Date createTime;

}
