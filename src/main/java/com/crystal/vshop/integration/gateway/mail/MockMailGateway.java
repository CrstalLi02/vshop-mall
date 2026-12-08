package com.crystal.vshop.integration.gateway.mail;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 模拟邮件网关（trade.mail.client=mock，默认兜底）
 * <p>
 * 不真实发送：完整留痕收件人/主题/正文到日志（交付演示与联调可用），
 * 激活 SMTP 后由 SmtpMailGateway 接管（同 port 换实现，对齐 express 网关模式）。
 */
@Slf4j
@Component
public class MockMailGateway {

    public void send(String to, String subject, String content) {
        log.info("[模拟邮件] 发送成功. to={} subject={} content={}字节",
                to, subject, content == null ? 0 : content.length());
        log.info("[模拟邮件] 正文预览. to={} \n{}", to, content);
    }

}
