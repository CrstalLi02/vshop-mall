package com.crystal.vshop.service.trade.delivery.handler;

import com.crystal.vshop.model.mail.vo.MailSceneEnumVO;
import com.crystal.vshop.model.mail.MailMessageEntity;
import com.crystal.vshop.service.mail.IMailTemplateService;
import com.crystal.vshop.integration.product.IFileDownloadTokenAdapter;
import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.integration.trade.IEmailDeliveryAdapter;
import com.crystal.vshop.model.trade.OrderModel;
import com.crystal.vshop.model.trade.OrderItemEntity;
import com.crystal.vshop.service.trade.delivery.DeliveryHandler;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 邮件交付发货策略（电子书/下载链接发送至买家邮箱，设计文档 §22）
 * <p>
 * delivery_type=email 的 SKU 由此策略交付：读子单 ext_json 邮件模板快照
 * （mailSubject/mailContent，content 含交付物下载链接，支持 {orderNo}/{skuName}/{downloadUrl} 占位符），
 * 经标准邮件模板服务（DELIVERY 场景）渲染为品牌化 HTML 后由 IEmailDeliveryAdapter 发送至订单快照 receiver_email；
 * ext_json 缺失模板时回退标准发货文案（建品即用，无强制配置）；
 * 发送失败抛 2118 由编排层感知（发货补偿任务自动重试）。
 */
@Slf4j
@Component
public class EmailDeliveryHandler implements DeliveryHandler {

    /** 订单号占位符 */
    private static final String PLACEHOLDER_ORDER_NO = "{orderNo}";
    /** SKU 名称占位符 */
    private static final String PLACEHOLDER_SKU_NAME = "{skuName}";
    /** 下载链接占位符（交付时经下载令牌端口生成随机令牌 URL，文件商品 §23） */
    private static final String PLACEHOLDER_DOWNLOAD_URL = "{downloadUrl}";

    /** 标准发货主题（ext_json 未配置 mailSubject 时兜底） */
    private static final String DEFAULT_SUBJECT = "您的商品已发货（订单 " + PLACEHOLDER_ORDER_NO + "）";
    /** 标准发货正文（ext_json 未配置 mailContent 时兜底） */
    private static final String DEFAULT_CONTENT = "感谢购买「" + PLACEHOLDER_SKU_NAME + "」，您购买的数字商品已完成交付。\n"
            + "请点击下方按钮下载商品文件，下载链接 " + PLACEHOLDER_DOWNLOAD_URL + "（7 天内有效）。\n"
            + "如链接失效，请登录商城在「我的订单」中重新获取。";

    @Resource
    private IEmailDeliveryAdapter emailDeliveryAdapter;

    /** 下载令牌端口（product 域交付物文件，trade→product 同枚举引用先例） */
    @Resource
    private IFileDownloadTokenAdapter fileDownloadTokenAdapter;

    /** 标准邮件模板服务（场景化品牌布局渲染） */
    @Resource
    private IMailTemplateService mailTemplateService;

    /**
     * 邮件模板（SKU ext_json 约定 schema，EMAIL 文件商品由建品策略组装）
     */
    @lombok.Data
    public static class MailTemplate {
        /** 交付物文件业务号（文件商品必填；纯文本邮件商品可空） */
        private String fileNo;
        /** 交付物原始文件名 */
        private String fileName;
        /** 邮件主题（空回退标准发货主题） */
        private String mailSubject;
        /** 邮件正文（空回退标准发货正文；含 {downloadUrl}/{orderNo}/{skuName} 占位符） */
        private String mailContent;
    }

    @Override
    public boolean match(DeliveryTypeEnumVO deliveryType) {
        return deliveryType == DeliveryTypeEnumVO.EMAIL;
    }

    @Override
    public String deliver(OrderModel order) {
        String receiverEmail = order.getReceiverEmail();
        if (StringUtils.isBlank(receiverEmail)) {
            log.error("邮件交付缺收件邮箱. orderNo={}", order.getOrderNo());
            throw new AppException(ResponseCode.MAIL_SEND_FAIL.getCode(),
                    ResponseCode.MAIL_SEND_FAIL.getInfo() + "（订单快照缺收件邮箱）");
        }

        OrderItemEntity item = order.getItems().get(0);
        MailTemplate template = parseTemplate(item.getExtJson());
        String downloadUrl = resolveDownloadUrl(template, order);

        String subject = render(template.getMailSubject(), order, downloadUrl);
        if (StringUtils.isBlank(subject)) subject = render(DEFAULT_SUBJECT, order, downloadUrl);
        String body = render(template.getMailContent(), order, downloadUrl);
        if (StringUtils.isBlank(body)) body = render(DEFAULT_CONTENT, order, downloadUrl);

        /* 标准模板渲染：DELIVERY 场景品牌布局 + 信息栏（订单号/商品/有效期）+ 下载按钮 */
        Map<String, String> infoRows = new LinkedHashMap<>();
        infoRows.put("订单号", order.getOrderNo());
        infoRows.put("商品", item.getSkuName());
        infoRows.put("有效期", downloadUrl != null ? "下载链接 7 天内有效" : null);
        MailMessageEntity message = mailTemplateService.render(MailSceneEnumVO.DELIVERY, subject,
                "您的商品已发货", body, infoRows, downloadUrl, "下载商品文件");

        try {
            emailDeliveryAdapter.send(receiverEmail, message.getSubject(), message.getHtml());
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("邮件发送失败. orderNo={} to={}", order.getOrderNo(), receiverEmail, e);
            throw new AppException(ResponseCode.MAIL_SEND_FAIL.getCode(),
                    ResponseCode.MAIL_SEND_FAIL.getInfo());
        }

        log.info("邮件交付发送成功. orderNo={} to={} skuId={}", order.getOrderNo(), receiverEmail, item.getSkuId());
        return "邮件已发送至 " + receiverEmail + "（主题：" + message.getSubject() + "）";
    }

    /**
     * 解析子单 ext_json 邮件模板快照（缺失/解析失败回退标准模板，不再阻断交付；
     * 邮箱不可达仍抛 2118 由补偿任务重试）
     */
    private MailTemplate parseTemplate(String extJson) {
        if (StringUtils.isBlank(extJson)) {
            return new MailTemplate();
        }
        try {
            MailTemplate template = JSON.parseObject(extJson, MailTemplate.class);
            return template == null ? new MailTemplate() : template;
        } catch (Exception e) {
            log.warn("邮件模板解析失败，回退标准发货模板. extJson={}", extJson, e);
            return new MailTemplate();
        }
    }

    /** 交付物下载令牌 URL（文件商品按 fileNo 生成，随邮件送达即下载凭证） */
    private String resolveDownloadUrl(MailTemplate template, OrderModel order) {
        if (StringUtils.isBlank(template.getFileNo())) return null;
        try {
            return fileDownloadTokenAdapter.generateDownloadUrl(template.getFileNo(), order.getOrderNo());
        } catch (Exception e) {
            log.error("下载令牌生成失败. orderNo={} fileNo={}", order.getOrderNo(), template.getFileNo(), e);
            return null;
        }
    }

    /**
     * 占位符渲染：{orderNo} / {skuName} / {downloadUrl}
     * （downloadUrl：文件商品按 fileNo 生成随机令牌 URL，随邮件送达即下载凭证）
     */
    private String render(String text, OrderModel order, String downloadUrl) {
        if (StringUtils.isBlank(text)) return null;
        String text1 = text.replace(PLACEHOLDER_ORDER_NO, order.getOrderNo())
                .replace(PLACEHOLDER_SKU_NAME, order.getItems().get(0).getSkuName());
        if (downloadUrl != null) {
            text1 = text1.replace(PLACEHOLDER_DOWNLOAD_URL, downloadUrl);
        }
        return text1;
    }

}
