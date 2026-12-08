package com.crystal.vshop.integration.gateway.mail;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * SMTP 真实邮件网关（trade.mail.client=smtp 条件装配）
 * <p>
 * Jakarta Mail HTML 邮件发送（标准模板渲染产物，内联样式布局）；
 * 凭据经 MAIL_* 环境键注入（config/framework.yml 占位符），
 * from 必须与 SMTP 账号一致（多数服务商强制校验），发送失败抛异常由策略方转 2118。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.mail.client", havingValue = "smtp")
public class SmtpMailGateway {

    private final JavaMailSender mailSender;

    /** 发件人（须与 SMTP 账号一致） */
    @Value("${trade.mail.smtp.from}")
    private String from;

    public SmtpMailGateway(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void send(String to, String subject, String content) {
        try {
            MimeMessageHelper helper = new MimeMessageHelper(mailSender.createMimeMessage(), false, "UTF-8");
            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);
            /* 模板产物为完整 HTML（品牌头/正文/页脚内联样式），按 html 发送保证排版 */
            helper.setText(content, true);
            mailSender.send(helper.getMimeMessage());
            log.info("[SMTP邮件] 发送成功. to={} subject={} html={}字节", to, subject,
                    content == null ? 0 : content.length());
        } catch (Exception e) {
            throw new IllegalStateException("SMTP 邮件发送失败: " + e.getMessage(), e);
        }
    }

}
