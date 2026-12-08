package com.crystal.vshop.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品对接请求（管理侧，通用入口）
 * <p>
 * 按 sourceType 路由对接策略：local 本地库配置 / api_token API 售卖服务（外部 Token/Key 商品）。
 * <p>
 * 调试（api_token，包装 new-api 风格售卖服务）：
 * {"sourceType":"api_token","outNo":"newapi-plan-2026","productName":"AI 助手 API 调用包",
 *  "description":"购买后自动创建售卖 Key","extJson":"{\"expiredTime\":1798640098}",
 *  "skus":[{"skuName":"基础包·50万 quota","price":1990,"marketPrice":2990,"stock":100,
 *           "extJson":"{\"remainQuota\":500000,\"unlimitedQuota\":false}"}],
 *  "channel":{"apiUrl":"http://180.76.188.127:3000/api/token/","appToken":"session 凭据"}}
 * <p>
 * 调试（local，本地直建）：
 * {"sourceType":"local","productName":"星球年度会员","deliveryType":"virtual_code",
 *  "skus":[{"skuName":"标准版","price":9900,"marketPrice":19900,"stock":100}]}
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductIntegrateRequestDTO {

    /** 对接来源：local/api_token（空按 local 处理） */
    private String sourceType;

    /** 外部商品唯一标识（幂等键，api_token 必填；重复对接复用既有商品） */
    private String outNo;

    /** 商品名称 */
    private String productName;

    /** 商品描述 */
    private String description;

    /** 默认发货类型（api_token 来源由策略强制 channel_api，可空） */
    private String deliveryType;

    /** 商品级扩展信息 JSON（api_token 约定：{"expiredTime":秒级时间戳}，空=Key 不限期） */
    private String extJson;

    /** SKU 列表（定价库存 + 规格级扩展） */
    private List<SkuItemDTO> skus;

    /** 渠道坐标（api_token 必填：外部系统地址与凭据） */
    private ChannelDTO channel;

    /**
     * SKU 明细（标准信息 + 规格级扩展）
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SkuItemDTO {

        /** 规格名称 */
        private String skuName;

        /** 售价（单位：分） */
        private Integer price;

        /** 市场价（单位：分，可空） */
        private Integer marketPrice;

        /** 初始库存 */
        private Integer stock;

        /** SKU 级扩展信息 JSON（api_token 约定：{"remainQuota":500000,"unlimitedQuota":false}） */
        private String extJson;

    }

    /**
     * 渠道坐标（随 SKU 落库 product_channel，支付成功后发货按此调外部接口创建交付物）
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChannelDTO {

        /** 渠道名称（缺省补商品名） */
        private String channelName;

        /** 渠道 API 地址（如 http://host:3000/api/token/） */
        private String apiUrl;

        /** 渠道应用 ID（通用协议请求头 X-App-Id，可空） */
        private String appId;

        /** 渠道凭据（token 协议作为 session Cookie） */
        private String appToken;

    }

}
