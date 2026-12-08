package com.crystal.vshop.service.auth.login.strategy;

import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.model.auth.vo.LoginTypeEnumVO;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 短信验证码登录策略
 * <p>
 * 依赖 Redis 验证码（AuthService.sendSmsCode 写入），手机号需已注册。
 */
@Slf4j
@Component
public class SmsLoginStrategy extends AbstractLoginStrategy {

    @Override
    protected UserModel doVerify(LoginCommandEntity command) {
        // 1. 参数完备性
        if (StringUtils.isBlank(command.getPhone()) || StringUtils.isBlank(command.getSmsCode())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "手机号或验证码为空");
        }

        // 2. 验证码比对（一次性：校验后删除，防重放）
        String cachedCode = authTokenRepository.querySmsCode(command.getPhone());
        if (StringUtils.isBlank(cachedCode) || !cachedCode.equals(command.getSmsCode())) {
            recordFail(command, null, "短信验证码错误");
            throw new AppException(ResponseCode.AUTH_SMS_CODE_ERROR.getCode(), ResponseCode.AUTH_SMS_CODE_ERROR.getInfo());
        }

        // 3. 手机号需已注册
        UserModel user = userRepository.queryByPhone(command.getPhone());
        if (user == null) {
            throw new AppException(ResponseCode.AUTH_USER_NOT_EXIST.getCode(), "手机号未注册，请先注册");
        }

        recordSuccess(command, user);
        return user;
    }

    @Override
    public LoginTypeEnumVO loginType() {
        return LoginTypeEnumVO.SMS;
    }

    @Override
    protected String attemptKey(LoginCommandEntity command) {
        return StringUtils.defaultString(command.getPhone());
    }

}
