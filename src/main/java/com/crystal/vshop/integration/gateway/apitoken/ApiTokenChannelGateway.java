package com.crystal.vshop.integration.gateway.apitoken;

import com.crystal.vshop.model.product.ProductCommandEntity;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * API Token 渠道网关（One API / new-api 风格售卖服务外部能力封装）
 * <p>
 * 对接卖 API 的服务（探测确认：One API v0.6.0，响应包络 {success, message, data}，
 * quota_per_unit=500000）：渠道预检（GET 携凭据）与售卖 Key 创建
 * （POST /api/token/，session Cookie 鉴权，body {name, remain_quota, expired_time, unlimited_quota}）。
 * 渠道坐标来自商品对接落库的 product_channel（apiUrl/appId/appToken/extJson），
 * 额度/有效期取商品对接落库的扩展信息（product.ext_json / product_sku.ext_json）。
 * 失败统一抛 IllegalStateException（含原因），由端口适配层转译为业务异常。
 */
@Slf4j
@Component
public class ApiTokenChannelGateway {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    /** Key 不限期时间戳（One API / new-api 约定 -1 为永不过期） */
    private static final long UNLIMITED_EXPIRED_TIME = -1L;

    /**
     * 渠道预检：GET 渠道地址携凭据，验证可达性与凭据有效性
     * <p>
     * 2xx 与 405（地址可达、方法受限）视为通过；401/403 判定凭据无效；
     * 其余状态码与网络异常判定渠道不可达。
     *
     * @throws IllegalStateException 凭据无效或渠道不可达
     */
    public void verifyChannel(ProductCommandEntity.ChannelInfo channel) {
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(channel.getApiUrl()))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json, text/plain, */*")
                .GET();
        applyAuth(requestBuilder, channel);

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(requestBuilder.build(),
                    HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            log.info("API Token 渠道预检. apiUrl={} status={}", channel.getApiUrl(), status);

            if (status >= 200 && status < 300 || status == 405) {
                return;
            }
            if (status == 401 || status == 403) {
                throw new IllegalStateException("渠道凭据无效（HTTP " + status + "）");
            }
            throw new IllegalStateException("渠道预检失败（HTTP " + status + "）");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("渠道预检调用中断", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("渠道不可达: " + e.getMessage(), e);
        }
    }

    /**
     * 创建售卖 Key：POST {apiUrl}（如 One API 的 /api/token/）
     * <p>
     * name=orderNo（幂等可追溯）；售卖额度取 skuExt.remainQuota/unlimitedQuota，
     * 有效期取 productExt.expiredTime（秒级时间戳，空则 -1 不限期）；
     * 响应 {success:true, data:{key:"sk-..."}} 取 data.key，兼容 {code:"0000", data} 通用包络。
     *
     * @return 交付产物（售卖 Key 内容）
     * @throws IllegalStateException 调用失败/响应非法/未返回交付产物
     */
    public String createSaleKey(ProductCommandEntity.ChannelInfo channel, String orderNo,
                                String skuExtJson, String productExtJson) {
        JSONObject skuExt = parseExt(skuExtJson);
        JSONObject productExt = parseExt(productExtJson);

        Map<String, Object> body = new HashMap<>();
        body.put("name", orderNo);
        boolean unlimitedQuota = Boolean.TRUE.equals(skuExt.getBoolean("unlimitedQuota"));
        body.put("unlimited_quota", unlimitedQuota);
        if (unlimitedQuota) {
            body.put("remain_quota", 0L);
        } else {
            Long remainQuota = skuExt.getLong("remainQuota");
            if (remainQuota == null) {
                throw new IllegalStateException("SKU 扩展信息缺少 remainQuota（售卖额度）");
            }
            body.put("remain_quota", remainQuota);
        }
        Long expiredTime = productExt.getLong("expiredTime");
        body.put("expired_time", expiredTime == null ? UNLIMITED_EXPIRED_TIME : expiredTime);

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(channel.getApiUrl()))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/plain, */*")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.toJSONString(body), StandardCharsets.UTF_8));
        applyAuth(requestBuilder, channel);

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(requestBuilder.build(),
                    HttpResponse.BodyHandlers.ofString());
            log.info("API Token 创建售卖 Key. apiUrl={} orderNo={} status={} bodyLen={}",
                    channel.getApiUrl(), orderNo, response.statusCode(),
                    response.body() == null ? 0 : response.body().length());

            if (response.statusCode() != 200) {
                throw new IllegalStateException("渠道 API HTTP " + response.statusCode());
            }
            JSONObject result = JSON.parseObject(response.body());
            if (result == null) {
                throw new IllegalStateException("渠道 API 返回空");
            }
            String key = extractKey(result);
            if (StringUtils.isBlank(key)) {
                throw new IllegalStateException("渠道 API 未返回交付产物: "
                        + StringUtils.defaultIfBlank(result.getString("message"), result.getString("info")));
            }
            return key;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("渠道 API 调用中断", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("渠道 API 调用异常: " + e.getMessage(), e);
        }
    }

    // ---------------- 内部支撑 ----------------

    /**
     * 凭据装配：token 协议走 session Cookie，通用协议走 X-App-Id/X-App-Token
     */
    private void applyAuth(HttpRequest.Builder requestBuilder, ProductCommandEntity.ChannelInfo channel) {
        if ("token".equals(parseExt(channel.getExtJson()).getString("protocol"))) {
            requestBuilder.header("Cookie", "session=" + channel.getAppToken());
            return;
        }
        if (StringUtils.isNotBlank(channel.getAppId())) {
            requestBuilder.header("X-App-Id", channel.getAppId());
        }
        if (StringUtils.isNotBlank(channel.getAppToken())) {
            requestBuilder.header("X-App-Token", channel.getAppToken());
        }
    }

    /**
     * 交付产物提取：{success:true, data:{key}} / {success:true, data:"..."} / {code:"0000", data}
     */
    private String extractKey(JSONObject result) {
        if ("0000".equals(result.getString("code"))) {
            Object data = result.get("data");
            return data == null ? null : String.valueOf(data);
        }
        if (Boolean.TRUE.equals(result.getBoolean("success"))) {
            JSONObject data = result.getJSONObject("data");
            if (data == null) {
                Object raw = result.get("data");
                return raw == null ? null : String.valueOf(raw);
            }
            String key = data.getString("key");
            return StringUtils.isBlank(key) ? data.toJSONString() : key;
        }
        return null;
    }

    private JSONObject parseExt(String extJson) {
        if (StringUtils.isBlank(extJson)) {
            return new JSONObject();
        }
        try {
            JSONObject ext = JSON.parseObject(extJson);
            return ext == null ? new JSONObject() : ext;
        } catch (Exception e) {
            log.warn("扩展信息解析失败，按空处理. extJson={}", extJson);
            return new JSONObject();
        }
    }

}
