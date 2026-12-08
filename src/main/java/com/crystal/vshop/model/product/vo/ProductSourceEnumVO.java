package com.crystal.vshop.model.product.vo;

/**
 * 商品来源VO（商品对接策略路由核心）
 * <p>
 * 商品库对接三类场景：管理侧直建（本地库配置）、外部系统包装（API 售卖服务等）。
 * 一个来源一个对接策略（IProductIntegrateStrategy 实现），业务服务按 matches() 路由，
 * 新增来源 = 新增一个策略实现 Bean，零改动流程代码。
 */
public enum ProductSourceEnumVO {

    LOCAL("local", "本地库配置（管理侧直建）"),
    API_TOKEN("api_token", "API 售卖服务（外部 Token/Key 商品）");

    private final String code;
    private final String desc;

    ProductSourceEnumVO(String code, String desc) {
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
    public static ProductSourceEnumVO matches(String code) {
        for (ProductSourceEnumVO source : values()) {
            if (source.code.equals(code)) {
                return source;
            }
        }
        return null;
    }

}
