package com.crystal.vshop.integration.product;

/**
 * 库存扣减适配层端口（domain 定义，infrastructure 实现）
 * <p>
 * Redis 原子预扣快速拒绝超量请求（挡在事务前，缓存未预热自动回源）；
 * DB 权威扣减在订单repository落单事务内兜底防超卖（见 IOrderRepository.saveOrder）。
 */
public interface IStockDeductAdapter {

    /**
     * Redis 预扣库存（Lua 原子）：true 扣减成功，false 库存不足
     */
    boolean preDeduct(Long skuId, int count);

    /**
     * 回补库存（取消订单/关单补偿，Redis 与 DB 同时回补）
     */
    void restore(Long skuId, int count);

    /**
     * 仅回补 Redis 预扣额（落单失败补偿：DB 库存未扣，避免重复回补）
     */
    void restoreRedisOnly(Long skuId, int count);

}
