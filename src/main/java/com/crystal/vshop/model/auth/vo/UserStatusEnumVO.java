package com.crystal.vshop.model.auth.vo;

/**
 * 用户状态VO
 */
public enum UserStatusEnumVO {

    NORMAL("NORMAL", "正常"),
    DISABLED("DISABLED", "禁用"),
    LOCKED("LOCKED", "锁定");

    private final String code;
    private final String desc;

    UserStatusEnumVO(String code, String desc) {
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
     * 静态路由：code → 枚举；未匹配返回 null
     */
    public static UserStatusEnumVO valueOfCode(String code) {
        for (UserStatusEnumVO status : values()) {
            if (status.code.equals(code)) {
                return status;
            }
        }
        return null;
    }

}
