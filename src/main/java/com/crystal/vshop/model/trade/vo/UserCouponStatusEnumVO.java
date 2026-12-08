package com.crystal.vshop.model.trade.vo;

/**
 * 用户券状态VO
 */
public enum UserCouponStatusEnumVO {

    UNUSED(0, "未使用"),
    USED(1, "已使用"),
    EXPIRED(2, "已过期");

    private final int code;
    private final String desc;

    UserCouponStatusEnumVO(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    public static UserCouponStatusEnumVO valueOfCode(int code) {
        for (UserCouponStatusEnumVO status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }

}
