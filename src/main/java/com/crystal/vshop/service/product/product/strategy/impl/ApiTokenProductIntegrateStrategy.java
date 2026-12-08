package com.crystal.vshop.service.product.product.strategy.impl;

import com.crystal.vshop.integration.product.IApiTokenChannelAdapter;
import com.crystal.vshop.model.product.ProductCommandEntity;
import com.crystal.vshop.model.product.vo.DeliveryTypeEnumVO;
import com.crystal.vshop.model.product.vo.ProductSourceEnumVO;
import com.crystal.vshop.service.product.product.strategy.AbstractProductIntegrateStrategy;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

/**
 * 举例；API Token 商品对接策略（卖 API 的服务包装为标准商品）
 * <p>
 * 场景：外部 API 售卖服务（如 new-api 风格的 Token 系统）按额度售卖 Key，
 * 本策略把其「售卖规格」包装为标准商品——标准信息走通用售卖契约（定价/库存/上下架），
 * 扩展信息承载 Key 规格（商品级有效期 + SKU 级售卖额度），随商品与 SKU 落库；
 * 渠道坐标（apiUrl + 凭据）随 SKU 持久化为 product_channel（token 协议），
 * 支付成功后交易域 channel_api 发货按此调外部接口创建 API Key 作为交付物。
 * <p>
 * 对接幂等：outNo（外部商品唯一标识）必填，重复对接复用既有商品（模板收口）；
 * 渠道预检经 IApiTokenChannelAdapter（infrastructure 实现外部 HTTP 调用），
 * 凭据无效直接阻断对接，避免带病商品上架后发货必失败。
 */
@Slf4j
@Component
public class ApiTokenProductIntegrateStrategy extends AbstractProductIntegrateStrategy {

    /** 渠道协议标识：发货侧按 token 协议构建 Key 创建请求（new-api 风格） */
    private static final String CHANNEL_EXT_TOKEN_PROTOCOL = "{\"protocol\":\"token\"}";

    @Resource
    private IApiTokenChannelAdapter apiTokenChannelAdapter;

    @Override
    public ProductSourceEnumVO source() {
        return ProductSourceEnumVO.API_TOKEN;
    }

    @Override
    protected ProductCommandEntity wrap(ProductCommandEntity command) {
        // 幂等键：API 型商品必须有外部唯一标识，否则无法防重复创建
        if (StringUtils.isBlank(command.getOutNo())) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "API 型商品必须提供外部商品唯一标识 outNo");
        }
        assertStandardInfo(command);

        // 扩展信息（商品级）：有效期，可空 = Key 不限期
        ExtInfo extInfo = parseExt(command.getExtJson(), ExtInfo.class, "商品");
        if (extInfo != null && extInfo.getExpiredTime() != null && extInfo.getExpiredTime() <= 0) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), "商品扩展信息 expiredTime 非法（秒级时间戳）");
        }

        // 扩展信息（SKU 级）：售卖额度，非无限额度必须携带
        for (ProductCommandEntity.SkuItem sku : command.getSkus()) {
            SkuExtInfo skuExt = parseExt(sku.getExtJson(), SkuExtInfo.class, "SKU[" + sku.getSkuName() + "]");
            if (skuExt == null || (!Boolean.TRUE.equals(skuExt.getUnlimitedQuota())
                    && (skuExt.getRemainQuota() == null || skuExt.getRemainQuota() <= 0))) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(),
                        "SKU[" + sku.getSkuName() + "] 扩展信息缺少 remainQuota（售卖额度）");
            }
        }

        // 渠道坐标：外部系统凭据，随 SKU 落库供发货路由
        ProductCommandEntity.ChannelInfo channel = command.getChannel();
        if (channel == null || StringUtils.isBlank(channel.getApiUrl())
                || StringUtils.isBlank(channel.getAppToken())) {
            throw new AppException(ResponseCode.PRODUCT_CHANNEL_INVALID.getCode(), "API 型商品必须提供渠道 apiUrl 与 appToken");
        }
        if (!channel.getApiUrl().startsWith("http://") && !channel.getApiUrl().startsWith("https://")) {
            throw new AppException(ResponseCode.PRODUCT_CHANNEL_INVALID.getCode(), "渠道 apiUrl 必须以 http(s):// 开头");
        }
        if (StringUtils.isBlank(channel.getChannelName())) {
            channel.setChannelName(command.getProductName());
        }
        // token 协议由策略声明：发货侧据此以 session Cookie 鉴权创建 Key
        channel.setExtJson(CHANNEL_EXT_TOKEN_PROTOCOL);

        // 交付语义收口：API Token 商品一律走 channel_api 发货（下单支付后外部创建 Key）
        command.setDeliveryType(DeliveryTypeEnumVO.CHANNEL_API.getCode());
        command.setSourceType(ProductSourceEnumVO.API_TOKEN.getCode());

        // 渠道预检：地址可达 + 凭据有效（失效抛 2005，阻断带病对接）
        apiTokenChannelAdapter.verifyChannel(channel);

        log.info("API Token 商品包装完成. outNo={} productName={} skuCount={} apiUrl={} expiredTime={}",
                command.getOutNo(), command.getProductName(), command.getSkus().size(),
                channel.getApiUrl(), extInfo == null ? null : extInfo.getExpiredTime());
        return command;
    }

    /**
     * 扩展信息解析：空串返回 null（可选项），非法 JSON 拒绝对接
     */
    private <T> T parseExt(String extJson, Class<T> clazz, String target) {
        if (StringUtils.isBlank(extJson)) {
            return null;
        }
        try {
            return JSON.parseObject(extJson, clazz);
        } catch (Exception e) {
            throw new AppException(ResponseCode.ILLEGAL_PARAMETER.getCode(), target + " 扩展信息非法: " + e.getMessage());
        }
    }

    /**
     * 商品级扩展信息（JSON schema 约定，发货侧按 token 协议消费）
     * <p>
     * 示例：{"expiredTime": 1798640098}
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ExtInfo {

        /** Key 有效期（秒级时间戳；空 = 不限期） */
        private Long expiredTime;

    }

    /**
     * SKU 级扩展信息（售卖额度规格，发货创建 Key 时写入外部系统）
     * <p>
     * 示例：{"remainQuota": 500000, "unlimitedQuota": false}
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SkuExtInfo {

        /** 售卖额度（外部系统配额单位；unlimitedQuota=true 时可省） */
        private Long remainQuota;

        /** 无限额度（true 时忽略 remainQuota） */
        private Boolean unlimitedQuota;

    }

}
