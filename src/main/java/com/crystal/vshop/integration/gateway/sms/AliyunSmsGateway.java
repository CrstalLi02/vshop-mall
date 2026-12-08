package com.crystal.vshop.integration.gateway.sms;

import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import com.aliyun.dysmsapi20170525.Client;
import com.aliyun.dysmsapi20170525.models.SendSmsRequest;
import com.aliyun.dysmsapi20170525.models.SendSmsResponse;
import com.aliyun.teaopenapi.models.Config;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 阿里云短信网关（外部服务 SDK 能力封装）
 * <p>
 * 职责边界：只封装阿里云短信 SDK 的技术细节（Client/Endpoint/模板参数拼装），
 * 不感知service 层 port 接口；业务适配由 {@code adapter.port.sms.AliyunSmsSendAdapter}
 * 委托本网关完成（同 repository 适配 dao 的分层方式）。
 * <p>
 * 激活条件：auth.sms.provider=aliyun（缺省回落 MockSmsSendAdapter）。
 * 凭据通过环境变量注入：ALIYUN_SMS_ACCESS_KEY_ID / ALIYUN_SMS_ACCESS_KEY_SECRET /
 * ALIYUN_SMS_SIGN_NAME / ALIYUN_SMS_TEMPLATE_CODE，详见 application-{profile}.yml。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "auth.sms.provider", havingValue = "aliyun")
public class AliyunSmsGateway {

    private static final String ENDPOINT = "dysmsapi.aliyuncs.com";
    private static final String BIZ_SUCCESS_CODE = "OK";

    private final Client client;
    private final String signName;
    private final String templateCode;

    public AliyunSmsGateway(@Value("${auth.sms.aliyun.access-key-id}") String accessKeyId,
                            @Value("${auth.sms.aliyun.access-key-secret}") String accessKeySecret,
                            @Value("${auth.sms.aliyun.sign-name}") String signName,
                            @Value("${auth.sms.aliyun.template-code}") String templateCode) throws Exception {
        Config config = new Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret)
                .setEndpoint(ENDPOINT);
        this.client = new Client(config);
        this.signName = signName;
        this.templateCode = templateCode;
        log.info("[阿里云短信] Gateway 已激活. endpoint={} signName={}", ENDPOINT, signName);
    }

    /**
     * 调用阿里云短信 API 发送验证码（技术动作，非业务契约）
     */
    public void sendSmsCode(String phone, String code) {
        SendSmsRequest request = new SendSmsRequest()
                .setPhoneNumbers(phone)
                .setSignName(signName)
                .setTemplateCode(templateCode)
                .setTemplateParam(String.format("{\"code\":\"%s\"}", code));
        try {
            SendSmsResponse response = client.sendSms(request);
            String bizCode = response.getBody().getCode();
            if (!BIZ_SUCCESS_CODE.equals(bizCode)) {
                log.error("[阿里云短信] 发送失败. phone={} bizCode={} message={}", phone, bizCode, response.getBody().getMessage());
                throw new AppException(ResponseCode.UN_ERROR.getCode(), "短信发送失败：" + bizCode);
            }
            log.info("[阿里云短信] 发送成功. phone={} bizId={}", phone, response.getBody().getBizId());
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("[阿里云短信] 调用异常. phone={}", phone, e);
            throw new AppException(ResponseCode.UN_ERROR.getCode(), "短信发送异常", e);
        }
    }

}
