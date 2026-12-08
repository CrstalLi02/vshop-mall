package com.crystal.vshop.service.mail.template;

import com.crystal.vshop.model.mail.vo.MailSceneEnumVO;
import com.crystal.vshop.model.mail.MailMessageEntity;
import com.crystal.vshop.service.mail.IMailTemplateService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * 标准邮件模板渲染实现
 * <p>
 * 邮件客户端兼容优先：表格布局 + 全内联样式（主流客户端会剥离 style 标签），
 * 中文场景字号偏大（正文 14px），主色与商城品牌一致（#4353ff 渐变头）。
 * 品牌名/客服邮箱经配置注入：trade.mail.brand-name / trade.mail.service-email。
 */
@Slf4j
@Service
public class MailTemplateService implements IMailTemplateService {

    /** 品牌名（页眉与页脚版权展示） */
    @Value("${trade.mail.brand-name:VShop 商城}")
    private String brandName;

    /** 客服邮箱（页脚展示；空则页脚仅展示免责声明） */
    @Value("${trade.mail.service-email:}")
    private String serviceEmail;

    private static final String PRIMARY = "#4353ff";
    private static final String PRIMARY_DEEP = "#2f3ce0";

    @Override
    public MailMessageEntity render(MailSceneEnumVO scene, String subject, String title,
                                    String bodyText, Map<String, String> infoRows,
                                    String actionUrl, String actionLabel) {
        MailSceneEnumVO safeScene = scene == null ? MailSceneEnumVO.DELIVERY : scene;
        String safeTitle = StringUtils.isBlank(title) ? safeScene.getSceneLabel() : title;
        StringBuilder html = new StringBuilder(2048);
        html.append("<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"UTF-8\">")
            .append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
            .append("</head><body style=\"margin:0;padding:0;background:#f5f6fa;\">")
            .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:#f5f6fa;\">")
            .append("<tr><td align=\"center\" style=\"padding:28px 12px;\">")
            .append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" ")
            .append("style=\"max-width:560px;width:100%;background:#ffffff;border-radius:14px;overflow:hidden;\">");

        /* 品牌头：主色渐变 + 品牌名 + 场景标语/徽标 */
        html.append("<tr><td style=\"background:linear-gradient(135deg,").append(PRIMARY).append(",").append(PRIMARY_DEEP)
            .append(");padding:22px 30px;\">")
            .append("<div style=\"color:#ffffff;font-size:18px;font-weight:700;letter-spacing:1px;\">")
            .append(esc(brandName)).append("</div>")
            .append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"><tr>")
            .append("<td style=\"color:rgba(255,255,255,.72);font-size:12px;padding-top:5px;\">")
            .append(esc(safeScene.getSceneSlogan())).append("</td>")
            .append("<td align=\"right\"><span style=\"display:inline-block;background:rgba(255,255,255,.16);")
            .append("color:#ffffff;font-size:12px;padding:3px 12px;border-radius:12px;\">")
            .append(esc(safeScene.getSceneLabel())).append("</span></td></tr></table></td></tr>");

        /* 正文区：标题 + 文本 + 操作按钮 */
        html.append("<tr><td style=\"padding:28px 30px 10px;\">")
            .append("<h2 style=\"margin:0 0 14px;font-size:19px;color:#1a1d26;\">").append(esc(safeTitle)).append("</h2>")
            .append("<div style=\"font-size:14px;line-height:1.9;color:#3d4354;\">").append(renderBody(bodyText)).append("</div>");
        if (StringUtils.isNotBlank(actionUrl)) {
            String label = StringUtils.isBlank(actionLabel) ? "查看详情" : actionLabel;
            html.append("<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" width=\"100%\"><tr>")
                .append("<td style=\"padding:18px 0 6px;\">")
                .append("<a href=\"").append(esc(actionUrl)).append("\" ")
                .append("style=\"display:inline-block;background:").append(PRIMARY).append(";color:#ffffff;")
                .append("text-decoration:none;font-size:14px;font-weight:600;padding:11px 34px;")
                .append("border-radius:10px;\">").append(esc(label)).append("</a>")
                .append("<div style=\"font-size:12px;color:#9aa1b0;padding-top:10px;word-break:break-all;\">")
                .append("若按钮无法点击，也可复制链接访问：").append(esc(actionUrl)).append("</div></td></tr></table>");
        }
        html.append("</td></tr>");

        /* 信息栏：订单号/商品/有效期等键值行 */
        if (infoRows != null && !infoRows.isEmpty()) {
            StringBuilder rows = new StringBuilder();
            for (Map.Entry<String, String> e : infoRows.entrySet()) {
                if (e.getValue() == null) continue;
                rows.append("<tr><td style=\"padding:8px 0;color:#9aa1b0;font-size:13px;width:88px;\">")
                    .append(esc(e.getKey())).append("</td>")
                    .append("<td style=\"padding:8px 0;color:#1a1d26;font-size:13px;font-weight:600;word-break:break-all;\">")
                    .append(esc(e.getValue())).append("</td></tr>");
            }
            html.append("<tr><td style=\"padding:6px 30px 10px;\"><table role=\"presentation\" width=\"100%\" ")
                .append("cellpadding=\"0\" cellspacing=\"0\" style=\"background:#f8f9fc;border-radius:10px;padding:6px 16px;\">")
                .append(rows).append("</table></td></tr>");
        }

        /* 页脚：免责声明 + 客服邮箱 + 版权 */
        html.append("<tr><td style=\"padding:8px 30px 26px;font-size:12px;color:#9aa1b0;line-height:1.7;\">")
            .append("此邮件由系统自动发送，请勿直接回复。")
            .append(StringUtils.isNotBlank(serviceEmail)
                    ? "如有疑问请联系客服：" + esc(serviceEmail) + "。"
                    : "如有疑问请通过官方网站联系客服。")
            .append("<div style=\"padding-top:10px;border-top:1px solid #eef0f4;margin-top:8px;\">© ")
            .append(esc(brandName)).append("</div></td></tr>");

        html.append("</table></td></tr></table></body></html>");

        String safeSubject = StringUtils.isBlank(subject) ? safeTitle : subject;
        return new MailMessageEntity(safeSubject, html.toString());
    }

    /** 正文渲染：转义防注入，\n 转 <br>，空文案兜底占位 */
    private String renderBody(String bodyText) {
        if (StringUtils.isBlank(bodyText)) {
            return "感谢您的关注，详情请登录平台查看。";
        }
        return esc(bodyText.trim()).replace("\n", "<br>");
    }

    /** HTML 转义（业务文案含特殊字符不影响布局与安全） */
    private String esc(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

}
