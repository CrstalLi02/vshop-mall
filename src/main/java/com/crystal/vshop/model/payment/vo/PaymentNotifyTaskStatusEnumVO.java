package com.crystal.vshop.model.payment.vo;

/**
 * 支付通知任务状态VO（留痕与重试任务表 pay_notify_task.status）
 */
public enum PaymentNotifyTaskStatusEnumVO {

    WAITING(0, "待处理/重试"),
    SUCCESS(1, "成功"),
    FAILED(2, "失败放弃");

    private final int code;
    private final String desc;

    PaymentNotifyTaskStatusEnumVO(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

}
