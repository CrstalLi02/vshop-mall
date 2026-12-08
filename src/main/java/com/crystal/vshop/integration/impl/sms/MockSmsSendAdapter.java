package com.crystal.vshop.integration.impl.sms;

import com.crystal.vshop.integration.auth.ISmsSendAdapter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 短信发送 Mock 实现（dev 联调用）
 * <p>
 * 验证码落日志即视为发送成功。激活条件：auth.sms.provider=mock（缺省值），
 * 配置为 aliyun 时自动让位给 AliyunSmsGateway，二者互斥、二选一生效。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "auth.sms.provider", havingValue = "mock", matchIfMissing = true)
public class MockSmsSendAdapter implements ISmsSendAdapter {

    @Override
    public void sendSmsCode(String phone, String code) {
        log.info("[Mock 短信] 发送验证码. phone={} code={}", phone, code);
    }

}
