package com.crystal.vshop.service.auth.login.strategy;

import com.crystal.vshop.repository.auth.IAuthLogRepository;
import com.crystal.vshop.repository.auth.IAuthTokenRepository;
import com.crystal.vshop.repository.auth.IUserRepository;
import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.model.auth.LoginLogEntity;
import com.crystal.vshop.model.auth.vo.LoginResultEnumVO;
import com.crystal.vshop.model.auth.vo.LoginTypeEnumVO;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;

/**
 * 登录策略抽象基类（模板方法）
 * <p>
 * 统一收口各登录方式的公共逻辑：防爆破锁定检查、失败计数与日志、
 * 成功后清零计数；子类只需实现 {@link #doVerify} 完成凭据核验。
 * 新增登录方式 = 新增一个本类子类（Spring @Component），工厂自动收集，零清单改动。
 */
@Slf4j
public abstract class AbstractLoginStrategy {

    @Resource
    protected IUserRepository userRepository;

    @Resource
    protected IAuthTokenRepository authTokenRepository;

    @Resource
    protected IAuthLogRepository authLogRepository;

    /** 登录失败锁定阈值 */
    protected static final long MAX_FAIL_COUNT = 5;

    /**
     * 凭据校验（模板方法）
     * <p>
     * 1. 锁定检查（失败次数超阈值直接拒绝）→ 2. 子类凭据核验 → 3. 成功清零失败计数
     *
     * @return 用户模型
     */
    public final UserModel verify(LoginCommandEntity command) {
        // 1. 防爆破锁定检查
        long failCount = authTokenRepository.queryLoginFailCount(attemptKey(command));
        if (failCount >= MAX_FAIL_COUNT) {
            log.warn("登录锁定中. type={} attempt={} failCount={}", loginType().getCode(), attemptKey(command), failCount);
            throw new AppException(ResponseCode.AUTH_LOGIN_LOCKED.getCode(), ResponseCode.AUTH_LOGIN_LOCKED.getInfo());
        }

        // 2. 子类凭据核验（失败由 doVerify 内抛出并记录）
        UserModel user = doVerify(command);

        // 3. 成功清零失败计数
        authTokenRepository.clearLoginFailCount(attemptKey(command));
        return user;
    }

    /**
     * 凭据核验（子类实现）：校验通过返回用户模型，失败抛 AppException 并调用 recordFail 记录
     */
    protected abstract UserModel doVerify(LoginCommandEntity command);

    /**
     * 本策略对应的登录方式（工厂路由依据）
     */
    public abstract LoginTypeEnumVO loginType();

    /**
     * 记录登录失败：失败计数 +1 + 登录日志
     */
    protected void recordFail(LoginCommandEntity command, String userId, String failReason) {
        authTokenRepository.incrLoginFailCount(attemptKey(command), 10);
        authLogRepository.saveLoginLog(LoginLogEntity.builder()
                .userId(userId)
                .username(attemptKey(command))
                .loginType(loginType().getCode())
                .ip(command.getIp())
                .result(LoginResultEnumVO.FAIL)
                .failReason(failReason)
                .build());
        log.info("登录失败. type={} attempt={} reason={}", loginType().getCode(), attemptKey(command), failReason);
    }

    /**
     * 记录登录成功日志
     */
    protected void recordSuccess(LoginCommandEntity command, UserModel user) {
        authLogRepository.saveLoginLog(LoginLogEntity.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .loginType(loginType().getCode())
                .ip(command.getIp())
                .result(LoginResultEnumVO.SUCCESS)
                .build());
    }

    /**
     * 防爆破计数维度：password/社交 → username；sms/qrcode → phone/ticket
     */
    protected abstract String attemptKey(LoginCommandEntity command);

}
