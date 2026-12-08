package com.crystal.vshop.repository.auth;

import com.crystal.vshop.model.auth.LoginLogEntity;

/**
 * 认证日志repository 接口（domain 定义、infrastructure 实现）
 */
public interface IAuthLogRepository {

    /**
     * 记录一条登录日志（成功/失败）
     */
    void saveLoginLog(LoginLogEntity log);

}
