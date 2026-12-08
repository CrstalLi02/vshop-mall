package com.crystal.vshop.integration.impl.product;

import com.crystal.vshop.integration.product.IFileDownloadTokenAdapter;
import com.crystal.vshop.model.product.FileTokenEntity;
import com.crystal.vshop.integration.redis.IRedisService;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 下载令牌端口适配（infrastructure 实现 domain port，Redis 承载，§23）
 * <p>
 * 交付时生成随机令牌（file:download:{token} → {fileNo, orderNo}，7 天 TTL）并按
 * trade.file.download-base-url 组装完整下载 URL；令牌即邮件链接的下载凭证（免登录），
 * resolveToken 供下载链路校验（无效/过期返回 null → 2119）。
 */
@Slf4j
@Component
public class FileDownloadTokenAdapter implements IFileDownloadTokenAdapter {

    /** 令牌 Redis Key 前缀 */
    private static final String TOKEN_KEY = "file:download:";

    /** 令牌有效期（秒，7 天，与邮件正文"7 天内有效"文案一致） */
    private static final long TOKEN_TTL_SECONDS = 7L * 24 * 3600;

    @Resource
    private IRedisService redisService;

    /** 下载链接基底地址（外网可达域名，空则本地 8091 兜底联调） */
    @Value("${trade.file.download-base-url:http://localhost:8091}")
    private String downloadBaseUrl;

    @Override
    public String generateDownloadUrl(String fileNo, String orderNo) {
        String token = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        FileTokenEntity payload = FileTokenEntity.builder()
                .fileNo(fileNo)
                .orderNo(orderNo)
                .build();
        redisService.setValue(TOKEN_KEY + token, JSON.toJSONString(payload), TOKEN_TTL_SECONDS);
        String url = stripTrailingSlash(downloadBaseUrl) + "/api/v1/trade/download/" + token;
        log.info("下载令牌生成完成. fileNo={} orderNo={} ttl={}s", fileNo, orderNo, TOKEN_TTL_SECONDS);
        return url;
    }

    @Override
    public FileTokenEntity resolveToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        Object value = redisService.getValue(TOKEN_KEY + token);
        if (value == null) {
            return null;
        }
        try {
            return JSON.parseObject(value.toString(), FileTokenEntity.class);
        } catch (Exception e) {
            log.error("下载令牌载荷解析失败. token={}", token, e);
            return null;
        }
    }

    private String stripTrailingSlash(String url) {
        return url != null && url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

}
