package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.auth.IAuthLogRepository;
import com.crystal.vshop.model.auth.LoginLogEntity;
import com.crystal.vshop.model.auth.vo.LoginResultEnumVO;
import com.crystal.vshop.mapper.AuthLoginLogMapper;
import com.crystal.vshop.entity.AuthLoginLogPO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Repository;

/**
 * 认证日志repository 实现
 */
@Repository
public class AuthLogRepository implements IAuthLogRepository {

    @Resource
    private AuthLoginLogMapper authLoginLogMapper;

    @Override
    public void saveLoginLog(LoginLogEntity log) {
        authLoginLogMapper.insert(AuthLoginLogPO.builder()
                .userId(log.getUserId())
                .username(log.getUsername())
                .loginType(log.getLoginType())
                .ip(log.getIp())
                .result(log.getResult() == null ? null : log.getResult().getCode())
                .failReason(log.getFailReason())
                .build());
    }

}
