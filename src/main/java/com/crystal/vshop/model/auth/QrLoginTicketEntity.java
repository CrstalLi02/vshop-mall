package com.crystal.vshop.model.auth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 扫码登录票据对象（PC 取码出参）
 * <p>
 * ticket 已写入 Redis 票据状态机（WAITING 待确认，5 分钟有效）；
 * qrUrl 为微信带参二维码链接（scene 即 ticket），扫码确认后票据状态流转为 userId。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QrLoginTicketEntity {

    /** 扫码登录票据 */
    private String ticket;

    /** 微信二维码跳转链接（前端渲染二维码图片） */
    private String qrUrl;

}
