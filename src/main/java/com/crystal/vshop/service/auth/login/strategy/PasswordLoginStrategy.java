package com.crystal.vshop.service.auth.login.strategy;

import com.crystal.vshop.model.auth.UserModel;
import com.crystal.vshop.model.auth.LoginCommandEntity;
import com.crystal.vshop.model.auth.vo.LoginTypeEnumVO;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 账号密码登录策略
 */
@Slf4j
@Component
public class PasswordLoginStrategy extends AbstractLoginStrategy {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    protected UserModel doVerify(LoginCommandEntity command) {
        // 1. 参数完备性
        if (StringUtils.isBlank(command.getUsername()) || StringUtils.isBlank(command.getPassword())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "登录名或密码为空");
        }

        // 2. 装载用户
        UserModel user = userRepository.queryByUsername(command.getUsername());

        // 3. 密文比对：用户不存在与密码错误统一文案，不泄露账号存在性
        if (user == null || StringUtils.isBlank(user.getPassword())
                || !passwordEncoder.matches(command.getPassword(), user.getPassword())) {
            recordFail(command, user == null ? null : user.getUserId(), "密码校验失败");
            throw new AppException(ResponseCode.AUTH_PASSWORD_ERROR.getCode(), ResponseCode.AUTH_PASSWORD_ERROR.getInfo());
        }

        recordSuccess(command, user);
        return user;
    }

    @Override
    public LoginTypeEnumVO loginType() {
        return LoginTypeEnumVO.PASSWORD;
    }

    @Override
    protected String attemptKey(LoginCommandEntity command) {
        return StringUtils.defaultString(command.getUsername());
    }

}
