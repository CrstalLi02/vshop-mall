package com.crystal.vshop.controller;

import com.crystal.vshop.integration.auth.IWechatPortalAdapter;
import com.crystal.vshop.service.auth.IAuthService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 微信公众号门户回调入站适配器（测试号/正式号「接口配置信息」URL 指向此处）
 * <p>
 * GET /receive：服务器有效性确认（echostr 验签，微信要求原样返回 echostr）；
 * POST /receive：事件推送（XML），扫码登录确认腿——解析 subscribe/SCAN 事件的
 * openId 与 scene（= 扫码登录票据）→ 业务 confirmQrScan 写票据状态机，
 * PC 端凭票据轮询 loginType=qrcode 完成登录。统一回 "success" 应答。
 * <p>
 * 部署要求：本接口必须经外网可达（本地联调用内网穿透，如 natapp → 127.0.0.1:8091）。
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/weixin/portal")
public class WeixinPortalController {

    /** XML 字段提取（兼容 CDATA 与纯文本两种报文形态） */
    private static final Pattern FROM_USER_PATTERN = Pattern.compile("<FromUserName><!\\[CDATA\\[(.+?)\\]\\]></FromUserName>|<FromUserName>(.+?)</FromUserName>");
    private static final Pattern EVENT_PATTERN = Pattern.compile("<Event><!\\[CDATA\\[(.+?)\\]\\]></Event>|<Event>(.+?)</Event>");
    private static final Pattern EVENT_KEY_PATTERN = Pattern.compile("<EventKey><!\\[CDATA\\[(.+?)\\]\\]></EventKey>|<EventKey>(.+?)</EventKey>");

    private final IAuthService authService;
    private final IWechatPortalAdapter portalAdapter;

    public WeixinPortalController(IAuthService authService, IWechatPortalAdapter portalAdapter) {
        this.authService = authService;
        this.portalAdapter = portalAdapter;
    }

    /**
     * 服务器有效性确认（接入配置时微信发起 GET 验证）
     */
    @GetMapping("/receive")
    public String receiveVerify(@RequestParam("signature") String signature,
                                @RequestParam("timestamp") String timestamp,
                                @RequestParam("nonce") String nonce,
                                @RequestParam("echostr") String echostr) {
        boolean verified = portalAdapter.verifySignature(signature, timestamp, nonce);
        log.info("[公众号门户] 服务器验证. verified={}", verified);
        return verified ? echostr : "fail";
    }

    /**
     * 事件推送（XML）：扫码/关注事件 → 扫码登录确认（票据状态机流转 userId）
     * <p>
     * 无论处理成功与否统一回 "success"（微信按 200 + success 判定送达，
     * 失败会按 15s/15s/30s/3m/10m... 重试 24h）。
     */
    @PostMapping(value = "/receive", produces = "text/plain;charset=UTF-8")
    public String receiveEvent(@RequestBody String body) {
        try {
            String openId = extractXmlField(body, FROM_USER_PATTERN);
            String event = extractXmlField(body, EVENT_PATTERN);
            String eventKey = extractXmlField(body, EVENT_KEY_PATTERN);
            log.info("[公众号门户] 事件推送. event={} openId={} eventKey={}", event, openId, eventKey);

            // 关注推事件 EventKey 为 qrscene_{ticket} 前缀；已关注扫码为 SCAN 事件（无前缀）
            String ticket = null;
            if ("subscribe".equalsIgnoreCase(event) && eventKey != null && eventKey.toLowerCase().startsWith("qrscene_")) {
                ticket = eventKey.substring("qrscene_".length());
            } else if ("SCAN".equalsIgnoreCase(event)) {
                ticket = eventKey;
            }
            if (StringUtils.isNotBlank(ticket) && StringUtils.isNotBlank(openId)) {
                authService.confirmQrScan(ticket, openId);
            }
            return "success";
        } catch (Exception e) {
            log.error("[公众号门户] 事件处理异常，按送达失败回执", e);
            // 仍回 success 防止微信 24h 无意义重试；票据轮询端会按过期处理
            return "success";
        }
    }

    private String extractXmlField(String xml, Pattern pattern) {
        if (xml == null) {
            return null;
        }
        Matcher matcher = pattern.matcher(xml);
        if (!matcher.find()) {
            return null;
        }
        return matcher.group(1) != null ? matcher.group(1) : matcher.group(2);
    }

}
