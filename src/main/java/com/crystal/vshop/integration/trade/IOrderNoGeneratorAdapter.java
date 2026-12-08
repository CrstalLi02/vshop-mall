package com.crystal.vshop.integration.trade;

/**
 * 订单号生成端口（domain 定义，infrastructure 实现——同 repository 适配 dao）
 * <p>
 * 全局唯一单号出口（幂等键，订单表唯一索引兜底）；
 * 由 infrastructure/integration 基于 Redis 号段实现，多实例共享递增序列防撞号。
 */
public interface IOrderNoGeneratorAdapter {

    /**
     * 生成下一订单号（格式 T + yyyyMMdd + 6 位当日递增序号）
     */
    String nextOrderNo();

    /**
     * 按业务前缀生成下一单号（格式 prefix + yyyyMMdd + 6 位当日递增序号；
     * 同一序列池共享（按天递增），售后单等幂等键复用，前缀区分业务）
     */
    String nextNo(String prefix);

}
