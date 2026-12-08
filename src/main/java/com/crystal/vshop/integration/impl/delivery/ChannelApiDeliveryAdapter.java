package com.crystal.vshop.integration.impl.delivery;

import com.crystal.vshop.integration.trade.IChannelApiDeliveryAdapter;
import com.crystal.vshop.mapper.ProductChannelMapper;
import com.crystal.vshop.mapper.ProductMapper;
import com.crystal.vshop.mapper.ProductSkuMapper;
import com.crystal.vshop.entity.ProductChannelPO;
import com.crystal.vshop.entity.ProductPO;
import com.crystal.vshop.entity.ProductSkuPO;
import com.crystal.vshop.integration.gateway.apitoken.ApiTokenChannelGateway;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import jakarta.annotation.Resource;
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
 * API 渠道交付端口实现（端口适配 + 外部调用委托，不含业务逻辑）
 * <p>
 * 按 skuId 查 product_channel 渠道配置（url/app_id/app_token），装配商品对接落库的
 * 扩展信息（product.ext_json 商品级 + product_sku.ext_json 规格级），依渠道协议分两路：
 * <ul>
 *   <li>token 协议（api_token 商品对接时由策略声明）：委托 ApiTokenChannelGateway
 *       （One API / new-api 风格售卖服务网关）创建售卖 Key，返回 Key 作为交付产物</li>
 *   <li>通用协议（缺省）：本端口直调渠道交付 API——POST {orderNo,userId,skuId,productExt,skuExt}
 *       （X-App-* 头鉴权），约定响应 {code:"0000", data:"交付产物内容"}</li>
 * </ul>
 */
@Slf4j
@Component
public class ChannelApiDeliveryAdapter implements IChannelApiDeliveryAdapter {

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    @Resource
    private ProductChannelMapper productChannelMapper;

    @Resource
    private ProductMapper productMapper;

    @Resource
    private ProductSkuMapper productSkuMapper;

    @Resource
    private ApiTokenChannelGateway apiTokenChannelGateway;

    @Override
    public String deliver(Long skuId, String orderNo, String userId) {
        ProductChannelPO channel = productChannelMapper.queryBySkuId(skuId);
        if (channel == null) {
            log.error("API 渠道配置不存在或已停用. skuId={}", skuId);
            throw new IllegalStateException("SKU 未配置 API 交付渠道: " + skuId);
        }

        // 商品对接落库的扩展信息（防腐：解析失败按无扩展处理，不阻断发货）
        ProductSkuPO skuPO = productSkuMapper.queryById(skuId);
        ProductPO productPO = skuPO == null ? null : productMapper.queryById(skuPO.getProductId());
        String skuExtJson = skuPO == null ? null : skuPO.getExtJson();
        String productExtJson = productPO == null ? null : productPO.getExtJson();

        // token 协议：api-token 售卖服务（One API / new-api 风格），外部能力在网关
        if ("token".equals(protocol(channel.getExtJson()))) {
            log.info("API 渠道 token 协议交付，委托网关. skuId={} orderNo={}", skuId, orderNo);
            return apiTokenChannelGateway.createSaleKey(
                    toChannelInfo(channel), orderNo, skuExtJson, productExtJson);
        }

        // 通用协议：渠道交付 API 直调（向后兼容既有契约，扩展信息随单透传）
        return deliverGeneric(channel, skuExtJson, productExtJson, orderNo, userId, skuId);
    }

    // ---------------- 通用协议 ----------------

    /**
     * 通用协议交付：POST {orderNo,userId,skuId} + 商品扩展信息（旧渠道忽略新增字段）
     */
    private String deliverGeneric(ProductChannelPO channel, String skuExtJson, String productExtJson,
                                  String orderNo, String userId, Long skuId) {
        Map<String, Object> body = new HashMap<>();
        body.put("orderNo", orderNo);
        body.put("userId", userId);
        body.put("skuId", String.valueOf(skuId));
        JSONObject productExt = parseExt(productExtJson);
        JSONObject skuExt = parseExt(skuExtJson);
        if (!productExt.isEmpty()) {
            body.put("productExt", productExt);
        }
        if (!skuExt.isEmpty()) {
            body.put("skuExt", skuExt);
        }

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(channel.getApiUrl()))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JSON.toJSONString(body), StandardCharsets.UTF_8));
        if (StringUtils.isNotBlank(channel.getAppId())) {
            requestBuilder.header("X-App-Id", channel.getAppId());
        }
        if (StringUtils.isNotBlank(channel.getAppToken())) {
            requestBuilder.header("X-App-Token", channel.getAppToken());
        }

        try {
            HttpResponse<String> response = HTTP_CLIENT.send(requestBuilder.build(),
                    HttpResponse.BodyHandlers.ofString());
            log.info("API 渠道响应. skuId={} orderNo={} channel={} protocol=generic status={} bodyLen={}",
                    skuId, orderNo, channel.getChannelName(), response.statusCode(),
                    response.body() == null ? 0 : response.body().length());

            if (response.statusCode() != 200) {
                throw new IllegalStateException("渠道 API HTTP " + response.statusCode());
            }
            JSONObject result = JSON.parseObject(response.body());
            if (result == null || !"0000".equals(result.getString("code"))) {
                throw new IllegalStateException("渠道 API 返回失败: "
                        + (result == null ? "空" : result.getString("info")));
            }
            Object data = result.get("data");
            if (data == null || StringUtils.isBlank(String.valueOf(data))) {
                throw new IllegalStateException("渠道 API 未返回交付产物");
            }
            return String.valueOf(data);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("渠道 API 调用中断", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("渠道 API 调用异常: " + e.getMessage(), e);
        }
    }

    // ---------------- 内部支撑 ----------------

    /**
     * 渠道配置 PO → 业务渠道坐标（网关以业务模型为入参，适配收口在端口）
     */
    private com.crystal.vshop.model.product.ProductCommandEntity.ChannelInfo toChannelInfo(ProductChannelPO channel) {
        return com.crystal.vshop.model.product.ProductCommandEntity.ChannelInfo.builder()
                .channelName(channel.getChannelName())
                .apiUrl(channel.getApiUrl())
                .appId(channel.getAppId())
                .appToken(channel.getAppToken())
                .extJson(channel.getExtJson())
                .build();
    }

    private String protocol(String extJson) {
        JSONObject ext = parseExt(extJson);
        return ext.isEmpty() ? null : ext.getString("protocol");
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
