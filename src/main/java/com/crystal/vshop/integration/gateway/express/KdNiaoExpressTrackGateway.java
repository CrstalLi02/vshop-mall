package com.crystal.vshop.integration.gateway.express;

import com.crystal.vshop.model.trade.ExpressTrackEntity;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;

/**
 * 快递鸟轨迹查询网关（trade.express.client=kd_niao 激活）
 * <p>
 * 对接快递鸟「即时查询 API」（免费额度）：RequestData(JSON) + DataSign（MD5+Base64+URL 编码）
 * 表单提交 https://api.kdniao.com/api/dist，响应 Traces 转轨迹对象。
 * 凭据经环境变量注入（TRADE_KDNIAO_EBUSINESS_ID / TRADE_KDNIAO_API_KEY）。
 *
 * @see <a href="https://www.kdniao.com/api-track">快递鸟即时查询接口文档</a>
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "trade.express.client", havingValue = "kd_niao")
public class KdNiaoExpressTrackGateway {

    private static final String QUERY_URL = "https://api.kdniao.com/api/dist";

    @Value("${trade.express.kd-niao.e-business-id}")
    private String eBusinessId;

    @Value("${trade.express.kd-niao.api-key}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<ExpressTrackEntity> queryTracks(String expressCompanyCode, String waybillNo) {
        try {
            // 1. 组装 RequestData + 签名（URLBase64(MD5(RequestData + ApiKey))）
            String requestData = objectMapper.createObjectNode()
                    .put("ShipperCode", expressCompanyCode)
                    .put("LogisticCode", waybillNo)
                    .toString();
            String dataSign = sign(requestData);

            MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
            form.add("RequestData", requestData);
            form.add("EBusinessID", eBusinessId);
            form.add("RequestType", "1002");
            form.add("DataSign", dataSign);
            form.add("DataType", "2");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8");

            ResponseEntity<String> response = restTemplate.postForEntity(
                    QUERY_URL, new HttpEntity<>(form, headers), String.class);

            // 2. 解析 Traces
            JsonNode root = objectMapper.readTree(response.getBody());
            boolean success = root.path("Success").asBoolean(false);
            if (!success) {
                log.warn("[快递鸟] 轨迹查询未成功. waybillNo={} code={} reason={}",
                        waybillNo, root.path("Code").asText(), root.path("Reason").asText());
                return List.of();
            }
            List<ExpressTrackEntity> tracks = new ArrayList<>();
            for (JsonNode trace : root.path("Traces")) {
                tracks.add(ExpressTrackEntity.builder()
                        .acceptTime(parseTime(trace.path("AcceptTime").asText()))
                        .acceptStation(trace.path("AcceptStation").asText())
                        .state(root.path("State").asText())
                        .build());
            }
            log.info("[快递鸟] 轨迹查询完成. waybillNo={} trackCount={}", waybillNo, tracks.size());
            return tracks;
        } catch (Exception e) {
            log.error("[快递鸟] 轨迹查询异常. waybillNo={}", waybillNo, e);
            throw new IllegalStateException("快递鸟轨迹查询异常: " + e.getMessage(), e);
        }
    }

    /**
     * 快递鸟签名：MD5(RequestData + ApiKey) → Base64 → URL 编码（UTF-8）
     */
    private String sign(String requestData) throws Exception {
        String raw = requestData + apiKey;
        byte[] md5 = MessageDigest.getInstance("MD5").digest(raw.getBytes(StandardCharsets.UTF_8));
        return java.net.URLEncoder.encode(Base64.getEncoder().encodeToString(md5), StandardCharsets.UTF_8);
    }

    private Date parseTime(String acceptTime) {
        try {
            return com.fasterxml.jackson.databind.util.StdDateFormat.instance.parse(acceptTime);
        } catch (Exception e) {
            return new Date();
        }
    }

}
