package com.crystal.vshop.integration.impl.sms;

import com.crystal.vshop.integration.auth.ISmsSendAdapter;
import com.crystal.vshop.integration.gateway.sms.AliyunSmsGateway;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 阿里云短信发送业务适配器（ISmsSendAdapter 真实渠道实现）
 * <p>
 * 激活条件：auth.sms.provider=aliyun（缺省回落 {@link MockSmsSendAdapter}），二者互斥、二选一生效。
 * 分层方式与 repository 适配 dao 一致：本类只做业务 port → gateway 能力的委托适配，
 * 阿里云 SDK 技术细节全部收口在 {@link AliyunSmsGateway}。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "auth.sms.provider", havingValue = "aliyun")
public class AliyunSmsSendAdapter implements ISmsSendAdapter {

    private final AliyunSmsGateway aliyunSmsGateway;

    public AliyunSmsSendAdapter(AliyunSmsGateway aliyunSmsGateway) {
        this.aliyunSmsGateway = aliyunSmsGateway;
    }

    @Override
    public void sendSmsCode(String phone, String code) {
        aliyunSmsGateway.sendSmsCode(phone, code);
    }

}
