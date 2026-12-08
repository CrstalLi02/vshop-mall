package com.crystal.vshop.integration.impl.mail;

import com.crystal.vshop.integration.mail.IMailSendAdapter;
import com.crystal.vshop.integration.gateway.mail.MockMailGateway;
import com.crystal.vshop.integration.gateway.mail.SmtpMailGateway;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 邮件发送端口适配（infrastructure 实现 domain port，委托 mail 网关）
 * <p>
 * 按 trade.mail.client 选择网关：mock（默认模拟留痕）/ smtp（真实发送）。
 * 与 EmailDeliveryAdapter 同构：业务侧只依赖 IMailSendAdapter，不感知网关细节。
 */
@Slf4j
@Component
public class MailSendAdapter implements IMailSendAdapter {

    @Value("${trade.mail.client:mock}")
    private String mailClient;

    @Resource
    private MockMailGateway mockMailGateway;

    @Autowired(required = false)
    private SmtpMailGateway smtpMailGateway;

    @Override
    public void send(String to, String subject, String content) {
        if ("smtp".equals(mailClient) && smtpMailGateway != null) {
            smtpMailGateway.send(to, subject, content);
            return;
        }
        mockMailGateway.send(to, subject, content);
    }

}
