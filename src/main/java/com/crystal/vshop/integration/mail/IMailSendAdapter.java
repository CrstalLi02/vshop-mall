package com.crystal.vshop.integration.mail;

/**
 * 邮件发送端口（domain 定义，infrastructure 适配网关）
 * <p>
 * 调用方先经 {@code IMailTemplateService} 渲染标准模板产物
 * （subject + html），再经本端口投递；网关选择（mock/smtp）由外部集成按配置路由。
 */
public interface IMailSendAdapter {

    /**
     * 发送 HTML 邮件
     *
     * @param to      收件邮箱
     * @param subject 主题
     * @param content HTML 正文（模板渲染产物）
     */
    void send(String to, String subject, String content);

}
