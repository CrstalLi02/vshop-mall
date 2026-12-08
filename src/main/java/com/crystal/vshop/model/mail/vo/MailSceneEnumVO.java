package com.crystal.vshop.model.mail.vo;

/**
 * 邮件场景枚举（标准邮件模板体系）
 * <p>
 * 不同业务场景使用不同的标准模板（统一品牌头/正文区/信息栏/页脚，仅场景文案与布局细节差异）：
 * DELIVERY 商品发货交付（trade 域 EmailDeliveryHandler 触发）；
 * REGISTER 注册欢迎（auth 域接入点，模板已就绪）；
 * AGREEMENT 协议/条款通知（auth 域接入点，模板已就绪）。
 */
public enum MailSceneEnumVO {

    /** 商品发货/交付通知（下载链接、兑换码等交付内容） */
    DELIVERY("delivery", "数字商品交付通知", "商品交付"),

    /** 邮箱验证码（地址邮箱绑定/变更等安全校验场景） */
    EMAIL_CODE("email_code", "安全验证", "邮箱验证码"),

    /** 注册成功欢迎通知（auth 域接入点：注册成功后触发） */
    REGISTER("register", "账号注册通知", "注册通知"),

    /** 协议/条款类通知（auth 域接入点：协议签署/更新通知） */
    AGREEMENT("agreement", "协议与条款通知", "协议通知");

    private final String code;
    /** 页眉场景标语（品牌头下方灰字） */
    private final String sceneSlogan;
    /** 场景徽标文案 */
    private final String sceneLabel;

    MailSceneEnumVO(String code, String sceneSlogan, String sceneLabel) {
        this.code = code;
        this.sceneSlogan = sceneSlogan;
        this.sceneLabel = sceneLabel;
    }

    public String getCode() { return code; }
    public String getSceneSlogan() { return sceneSlogan; }
    public String getSceneLabel() { return sceneLabel; }

}
