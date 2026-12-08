package com.crystal.vshop.integration.gateway.wechat;

import com.crystal.vshop.integration.redis.IRedisService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 微信公众号门户网关（带参二维码扫码登录 + 回调验签）
 * <p>
 * 公众号开放能力封装：access_token 获取与 Redis 缓存（client_credential，7200s 有效）、
 * 带参临时二维码创建（qrcode/create，QR_STR_SCENE，scene 即扫码登录票据）、
 * 回调请求验签（sha1(sort(token, timestamp, nonce))，portal echostr 确认用）。
 * 常驻装配（AuthService 硬依赖端口）；凭据未配置（provider=mock）时调用方
 * 才会收到明确错误，不影响应用启动与其他登录方式。
 */
@Slf4j
@Component
public class WechatMpPortalGateway {

    private static final String TOKEN_API = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid=%s&secret=%s";
    private static final String QRCODE_API = "https://api.weixin.qq.com/cgi-bin/qrcode/create?access_token=%s";

    /** access_token 缓存键（官方 7200s 有效，提前 200s 过期防边界失效） */
    private static final String KEY_ACCESS_TOKEN = "wechat:mp:access_token:%s";
    private static final long ACCESS_TOKEN_CACHE_MS = TimeUnit.SECONDS.toMillis(7000);

    @Value("${auth.wechat.mp.app-id}")
    private String appId;

    @Value("${auth.wechat.mp.app-secret}")
    private String appSecret;

    /** 公众号回调验签 Token（测试号「接口配置信息」中设置的 Token） */
    @Value("${auth.wechat.mp.token:}")
    private String token;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    private final IRedisService redisService;

    public WechatMpPortalGateway(IRedisService redisService) {
        this.redisService = redisService;
        if (appId == null || appId.isBlank()) {
            log.warn("[公众号] 凭据未配置（WECHAT_MP_APP_ID 为空），扫码登录不可用；联调请配置测试号凭据并激活 auth.wechat.mp.provider=wx");
        }
    }

    /**
     * 创建带参临时二维码：POST /cgi-bin/qrcode/create（QR_STR_SCENE）
     *
     * @return 二维码跳转链接（url 字段，前端渲染二维码图片）
     */
    public String createTempQrCode(String sceneStr, int expireSeconds) {
        try {
            String requestBody = "{" +
                    "\"expire_seconds\":" + expireSeconds + "," +
                    "\"action_name\":\"QR_STR_SCENE\"," +
                    "\"action_info\":{\"scene\":{\"scene_str\":\"" + sceneStr + "\"}}" +
                    "}";
            String responseBody = restTemplate.postForObject(
                    String.format(QRCODE_API, accessToken()), requestBody, String.class);
            JsonNode node = objectMapper.readTree(responseBody);
            if (node == null || !node.hasNonNull("url")) {
                log.error("[公众号] 二维码创建失败. scene={} resp={}", sceneStr, responseBody);
                throw new IllegalStateException("公众号二维码创建失败: " + responseBody);
            }
            String url = node.get("url").asText();
            log.info("[公众号] 二维码创建成功. scene={} url={}", sceneStr, url);
            return url;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("[公众号] 二维码创建异常. scene={}", sceneStr, e);
            throw new IllegalStateException("公众号二维码创建异常: " + e.getMessage(), e);
        }
    }

    /**
     * 公众号回调验签：sha1(字典序拼接 token/timestamp/nonce) 与 signature 比对
     */
    public boolean verifySignature(String signature, String timestamp, String nonce) {
        if (signature == null || timestamp == null || nonce == null || token == null || token.isBlank()) {
            return false;
        }
        List<String> params = new ArrayList<>(List.of(token, timestamp, nonce));
        Collections.sort(params);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(String.join("", params).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString().equalsIgnoreCase(signature);
        } catch (Exception e) {
            log.error("[公众号] 回调验签异常", e);
            return false;
        }
    }

    /**
     * access_token 获取（Redis 缓存 7000s，失效重取）
     */
    private String accessToken() {
        String key = String.format(KEY_ACCESS_TOKEN, appId);
        String cached = redisService.getValue(key);
        if (cached != null && !cached.isBlank()) {
            return cached;
        }
        try {
            String responseBody = restTemplate.getForObject(
                    String.format(TOKEN_API, appId, appSecret), String.class);
            JsonNode node = objectMapper.readTree(responseBody);
            if (node == null || !node.hasNonNull("access_token")) {
                log.error("[公众号] access_token 获取失败. resp={}", responseBody);
                throw new IllegalStateException("公众号 access_token 获取失败: " + responseBody);
            }
            String accessToken = node.get("access_token").asText();
            redisService.setValue(key, accessToken, ACCESS_TOKEN_CACHE_MS);
            log.info("[公众号] access_token 获取成功. appId={}", appId);
            return accessToken;
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            log.error("[公众号] access_token 获取异常", e);
            throw new IllegalStateException("公众号 access_token 获取异常: " + e.getMessage(), e);
        }
    }

}
