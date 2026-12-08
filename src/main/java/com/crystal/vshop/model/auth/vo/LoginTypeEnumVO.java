package com.crystal.vshop.model.auth.vo;

/**
 * 登录方式VO（EnumVO 策略路由核心）
 * <p>
 * 携带静态路由逻辑：code → 枚举，供 LoginStrategyFactory 定位登录策略。
 */
public enum LoginTypeEnumVO {

    PASSWORD("password", "账号密码登录"),
    SMS("sms", "短信验证码登录"),
    SOCIAL_WECHAT("social_wechat", "微信小程序登录（code2Session）"),
    SOCIAL_WECHAT_OPEN("social_wechat_open", "微信开放平台扫码登录（PC 网站应用）"),
    SOCIAL_WECHAT_MP("social_wechat_mp", "微信公众号网页授权登录（H5）"),
    SOCIAL_GITHUB("social_github", "GitHub OAuth 登录"),
    QRCODE("qrcode", "扫码登录");

    private final String code;
    private final String desc;

    LoginTypeEnumVO(String code, String desc) {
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
    public static LoginTypeEnumVO matches(String code) {
        for (LoginTypeEnumVO loginType : values()) {
            if (loginType.code.equals(code)) {
                return loginType;
            }
        }
        return null;
    }

}
