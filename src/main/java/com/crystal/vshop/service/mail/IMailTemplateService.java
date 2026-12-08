package com.crystal.vshop.service.mail;

import com.crystal.vshop.model.mail.vo.MailSceneEnumVO;
import com.crystal.vshop.model.mail.MailMessageEntity;

import java.util.Map;

/**
 * 标准邮件模板服务（domain 定义，内聚模板渲染逻辑）
 * <p>
 * 统一品牌布局：渐变品牌头（场景标语 + 徽标）→ 标题 + 正文区 → 可选操作按钮
 * → 可选信息栏（订单号/有效期等键值行）→ 页脚（免责声明 + 客服邮箱 + 版权）。
 * 场景经 MailSceneEnumVO 区分（DELIVERY 发货 / REGISTER 注册 / AGREEMENT 协议），
 * 同一布局、不同场景文案，保证各场景邮件视觉统一、信息标准。
 */
public interface IMailTemplateService {

    /**
     * 按场景渲染标准邮件
     *
     * @param scene       邮件场景（决定页眉标语与徽标文案）
     * @param subject     邮件主题（调用方业务语义，如「您的商品已发货（订单 T…）」）
     * @param title       正文区大标题（如「您的商品已发货」）
     * @param bodyText    正文文本（纯文本，\n 换行；渲染时转义，支持任意业务文案）
     * @param infoRows    信息栏键值行（可空；如 订单号/商品/有效期，null 值跳过）
     * @param actionUrl   操作按钮链接（可空；如交付物下载链接）
     * @param actionLabel 操作按钮文案（可空；actionUrl 非空时展示）
     * @return 渲染产物（subject + html）
     */
    MailMessageEntity render(MailSceneEnumVO scene, String subject, String title,
                             String bodyText, Map<String, String> infoRows,
                             String actionUrl, String actionLabel);

}
