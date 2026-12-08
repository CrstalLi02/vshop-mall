package com.crystal.vshop.model.trade.vo;

/**
 * 订单状态VO（状态机核心）
 * <p>
 * 流转断言收口在枚举 + 业务模型方法，回调/手动操作并发冲突由幂等断言挡住（对齐 ruoyi）。
 */
public enum OrderStatusEnumVO {

    CREATED(10, "待支付"),
    PAID(20, "已支付"),
    DELIVERED(30, "已发货"),
    COMPLETED(40, "已完成"),
    CANCELED(50, "已取消"),
    CLOSED(60, "超时关闭"),
    REFUNDED(70, "已退款");

    private final int code;
    private final String desc;

    OrderStatusEnumVO(int code, String desc) {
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
    public static OrderStatusEnumVO valueOfCode(int code) {
        for (OrderStatusEnumVO status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }

}
