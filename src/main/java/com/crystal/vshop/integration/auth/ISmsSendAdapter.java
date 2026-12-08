package com.crystal.vshop.integration.auth;

/**
 * 短信发送适配层（domain 定义、infrastructure 实现）
 * <p>
 * 隔离短信渠道技术细节（阿里云/腾讯云/Mock），业务只关心"发送验证码"这一动作。
 */
public interface ISmsSendAdapter {

    /**
     * 发送短信验证码
     *
     * @param phone 手机号
     * @param code  验证码
     */
    void sendSmsCode(String phone, String code);

}
