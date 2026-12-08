package com.crystal.vshop.model.product;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 商品创建/对接命令对象（管理侧）
 * <p>
 * 标准信息（商品名/描述/发货类型/SKU 定价库存）承载通用售卖契约；
 * 对接信息（来源/外部单号/扩展信息/渠道坐标）由各来源策略（IProductIntegrateStrategy）
 * 按商品所需校验与包装——本地库配置只填标准信息，API 型商品补充扩展信息与渠道坐标。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ProductCommandEntity {

    /** 商品名称 */
    private String productName;

    /** 商品描述 */
    private String description;

    /** 默认发货类型（DeliveryTypeEnumVO.code） */
    private String deliveryType;

    /** SKU 列表（定价与库存） */
    private List<SkuItem> skus;

    /** 对接来源（ProductSourceEnumVO.code；空按 local 处理） */
    private String sourceType;

    /** 销售平台渠道（一级渠道值；空由业务服务按当前部署渠道补齐） */
    private String saleChannel;

    /** 外部商品唯一标识（幂等键：同源同号重复对接复用既有商品；本地直建可空） */
    private String outNo;

    /** 商品级扩展信息 JSON（策略自解释：API 型商品约定 quota/有效期等 schema） */
    private String extJson;

    /** 是否支持退款（null 落库默认支持） */
    private Boolean refundable;

    /** 退款时限（支付后 N 天内可退，0=不限；null 落库默认 7 天） */
    private Integer refundDays;

    /** 退款方式：auto 自动退款 / audit 管理员审批（null 落库默认 auto） */
    private String refundMode;

    /** API 型商品对接渠道坐标（随 SKU 持久化为 product_channel，发货侧按 skuId 路由） */
    private ChannelInfo channel;

    /**
     * SKU 明细（标准信息 + 策略扩展）
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SkuItem {

        /** 规格名称 */
        private String skuName;

        /** 售价（单位：分） */
        private Integer price;

        /** 市场价（单位：分，可空） */
        private Integer marketPrice;

        /** 初始库存 */
        private Integer stock;

        /** SKU 级扩展信息 JSON（策略自解释：API 型商品约定售卖额度等 schema） */
        private String extJson;

        /** 交付物文件业务号（EMAIL 文件商品必填：管理侧上传 product_file 后引用，策略组装 ext_json 邮件模板） */
        private String fileNo;

    }

    /**
     * API 型商品对接渠道坐标（外部系统调用凭据）
     * <p>
     * 由对应来源策略校验后随商品落库（product_channel，按 skuId 关联），
     * 交易域发货（channel_api 类型）经 IChannelApiDeliveryAdapter 按本配置调外部 API 完成交付。
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ChannelInfo {

        /** 渠道名称（缺省补商品名） */
        private String channelName;

        /** 渠道 API 地址（如 new-api 风格：http://host:3000/api/token/） */
        private String apiUrl;

        /** 渠道应用 ID（通用协议请求头 X-App-Id） */
        private String appId;

        /** 渠道凭据（通用协议请求头 X-App-Token；token 协议作为 session Cookie） */
        private String appToken;

        /** 渠道协议扩展 JSON（策略按来源填充，如 {"protocol":"token"}；发货侧按协议构建请求） */
        private String extJson;

    }

}
