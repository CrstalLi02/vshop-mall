package com.crystal.vshop.model.mail;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 标准模板渲染产物（邮件主题 + 完整 HTML 正文）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MailMessageEntity {

    /** 邮件主题 */
    private String subject;

    /** 邮件 HTML 正文（品牌头/正文区/信息栏/页脚完整布局） */
    private String html;

}
