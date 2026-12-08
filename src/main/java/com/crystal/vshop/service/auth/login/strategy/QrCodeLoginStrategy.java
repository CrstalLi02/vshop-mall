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
 * 扫码登录策略
 * <p>
 * 手机端确认扫码后票据状态变为 userId（IAuthTokenRepository.confirmQrTicket 写入），
 * 电脑端凭票据轮询登录；票据不存在/过期统一按二维码过期处理。
 */
@Slf4j
@Component
public class QrCodeLoginStrategy extends AbstractLoginStrategy {

    @Override
    protected UserModel doVerify(LoginCommandEntity command) {
        // 1. 参数完备性
        if (StringUtils.isBlank(command.getQrTicket())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "扫码票据为空");
        }

        // 2. 票据状态查询：WAITING = 待确认；userId = 已确认可登录；null = 过期
        String ticketValue = authTokenRepository.queryQrTicket(command.getQrTicket());
        if (StringUtils.isBlank(ticketValue)) {
            throw new AppException(ResponseCode.AUTH_QRCODE_EXPIRED.getCode(), ResponseCode.AUTH_QRCODE_EXPIRED.getInfo());
        }
        if ("WAITING".equals(ticketValue)) {
            throw new AppException(ResponseCode.AUTH_TOKEN_INVALID.getCode(), "二维码待确认");
        }

        // 3. 装载确认用户
        UserModel user = userRepository.queryByUserId(ticketValue);
        if (user == null) {
            throw new AppException(ResponseCode.AUTH_USER_NOT_EXIST.getCode(), ResponseCode.AUTH_USER_NOT_EXIST.getInfo());
        }

        recordSuccess(command, user);
        return user;
    }

    @Override
    public LoginTypeEnumVO loginType() {
        return LoginTypeEnumVO.QRCODE;
    }

    @Override
    protected String attemptKey(LoginCommandEntity command) {
        return StringUtils.defaultString(command.getQrTicket());
    }

}
