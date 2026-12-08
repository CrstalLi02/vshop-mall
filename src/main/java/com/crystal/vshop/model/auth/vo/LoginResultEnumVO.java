package com.crystal.vshop.model.auth.vo;

/**
 * 登录结果VO（登录日志记录用）
 */
public enum LoginResultEnumVO {

    SUCCESS("SUCCESS", "登录成功"),
    FAIL("FAIL", "登录失败");

    private final String code;
    private final String desc;

    LoginResultEnumVO(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public String getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

}
