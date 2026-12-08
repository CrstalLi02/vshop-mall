package com.crystal.vshop.model.payment.vo;

/**
 * 支付单状态VO（对齐 ruoyi PayOrderStatusEnum）
 * <p>
 * 回调幂等：仅 WAITING → SUCCESS 生效，重复回调由业务模型断言放行。
 */
public enum PaymentStatusEnumVO {

    WAITING(0, "待支付"),
    SUCCESS(10, "支付成功"),
    REFUND(20, "已退款"),
    CLOSED(30, "已关闭");

    private final int code;
    private final String desc;

    PaymentStatusEnumVO(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public int getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }

    /**
     * 静态路由：code → 枚举；未匹配返回 null（由调用方转为非法参数异常）
     */
    public static PaymentStatusEnumVO valueOfCode(int code) {
        for (PaymentStatusEnumVO status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }

}
