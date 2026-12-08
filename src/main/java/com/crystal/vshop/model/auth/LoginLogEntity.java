package com.crystal.vshop.model.auth;

import com.crystal.vshop.model.auth.vo.LoginResultEnumVO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录日志对象
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class LoginLogEntity {

    /** 业务用户ID（登录失败时可能为空） */
    private String userId;

    /** 登录名 / 手机号（尝试标识） */
    private String username;

    /** 登录方式 code */
    private String loginType;

    /** 客户端 IP */
    private String ip;

    /** 登录结果 */
    private LoginResultEnumVO result;

    /** 失败原因（成功时为空） */
    private String failReason;

}
