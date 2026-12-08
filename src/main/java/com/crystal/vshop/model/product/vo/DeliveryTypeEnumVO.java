package com.crystal.vshop.model.product.vo;

/**
 * 发货类型VO（发货策略路由核心）
 * <p>
 * SKU 维度决定发货方式：trade 域 DeliveryHandler 按 matches() 路由，
 * 商品域只负责承载定义，路由逻辑在交易域执行（域间零依赖）。
 */
public enum DeliveryTypeEnumVO {

    VIRTUAL_CODE("virtual_code", "虚拟兑换码（自动出码）"),
    VIRTUAL_RIGHTS("virtual_rights", "虚拟权益（自动开通）"),
    CHANNEL_API("channel_api", "API 渠道交付（外部系统开通/出码）"),
    EMAIL("email", "邮件交付（电子书/下载链接发送至买家邮箱）"),
    EXPRESS("express", "实物物流（预留）");

    private final String code;
    private final String desc;

    DeliveryTypeEnumVO(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 静态路由：code → 枚举；未匹配返回 null（由调用方转为非法参数异常）
     */
    public static DeliveryTypeEnumVO matches(String code) {
        for (DeliveryTypeEnumVO deliveryType : values()) {
            if (deliveryType.code.equals(code)) {
                return deliveryType;
            }
        }
        return null;
    }

}
