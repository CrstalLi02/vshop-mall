package com.crystal.vshop.integration.trade;

/**
 * 邮件发送适配层端口（domain 定义，infrastructure 实现）
 * <p>
 * 发送通道（SMTP 真实发送 / mock 模拟留痕）对业务透明，
 * 由 infrastructure 按 trade.mail.client 路由网关。
 * 发送失败抛异常由策略方转为 MAIL_SEND_FAIL（2118），
 * 无 SUCCESS 发货记录时由发货补偿任务自动重试（§22 定版）。
 */
public interface IEmailDeliveryAdapter {

    /**
     * 发送交付邮件
     *
     * @param to      收件邮箱（下单快照 receiver_email）
     * @param subject 邮件主题（SKU ext_json 邮件模板）
     * @param content 邮件正文（含交付物下载链接，支持 {orderNo}/{skuName} 占位符替换）
     */
    void send(String to, String subject, String content);

}
