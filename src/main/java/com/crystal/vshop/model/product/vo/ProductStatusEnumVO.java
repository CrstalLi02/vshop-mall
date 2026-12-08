package com.crystal.vshop.model.product.vo;

/**
 * 商品状态VO
 */
public enum ProductStatusEnumVO {

    ON_SHELF("ON_SHELF", "上架可售"),
    OFF_SHELF("OFF_SHELF", "下架");

    private final String code;
    private final String desc;

    ProductStatusEnumVO(String code, String desc) {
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
    public static ProductStatusEnumVO valueOfCode(String code) {
        for (ProductStatusEnumVO status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }

}
